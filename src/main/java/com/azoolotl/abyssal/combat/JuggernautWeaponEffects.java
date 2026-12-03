package com.azoolotl.abyssal.combat;

import com.azoolotl.abyssal.util.JuggernautUtil;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.registry.tag.BlockTags;

/** Server-authoritative weapon passives granted by the canonical Heart. */
public final class JuggernautWeaponEffects {
    private static final double CROSSBOW_BLAST_RADIUS = 7.5;
    private static final double MACE_SHOCKWAVE_RADIUS = 9.0;
    private static final double MACE_GROUND_RADIUS = 10.5;
    private static final String EXPLOSIVE_CROSSBOW_TAG = "abyssal_juggernaut_crossbow";

    private JuggernautWeaponEffects() {}

    public static String explosiveCrossbowTag() {
        return EXPLOSIVE_CROSSBOW_TAG;
    }

    /** A strong radial blast without vanilla explosion grief bypassing claim checks. */
    public static void crossbowImpact(ServerPlayerEntity attacker, ProjectileEntity projectile, Vec3d center) {
        if (!(attacker.getEntityWorld() instanceof ServerWorld world) || !JuggernautUtil.hasHeart(attacker)) {
            return;
        }

        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
        world.spawnParticles(ParticleTypes.FLAME,
                center.x, center.y, center.z, 90, 1.15, 0.7, 1.15, 0.16);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK,
                center.x, center.y, center.z, 130, 1.6, 1.15, 1.6, 0.28);
        world.spawnParticles(ParticleTypes.CLOUD,
                center.x, center.y, center.z, 70, 1.35, 0.6, 1.35, 0.22);
        spawnShockwaveRing(world, center, CROSSBOW_BLAST_RADIUS, ParticleTypes.FLAME, 56);
        spawnShockwaveRing(world, center, CROSSBOW_BLAST_RADIUS * 0.65, ParticleTypes.ELECTRIC_SPARK, 42);
        world.playSound(null, center.x, center.y, center.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 2.8F, 0.62F);

        Box area = new Box(center.x - CROSSBOW_BLAST_RADIUS, center.y - CROSSBOW_BLAST_RADIUS,
                center.z - CROSSBOW_BLAST_RADIUS, center.x + CROSSBOW_BLAST_RADIUS,
                center.y + CROSSBOW_BLAST_RADIUS, center.z + CROSSBOW_BLAST_RADIUS);
        for (LivingEntity victim : world.getEntitiesByClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (victim == attacker) {
                continue;
            }

            Vec3d offset = victim.getEntityPos().add(0.0, victim.getHeight() * 0.35, 0.0).subtract(center);
            double distance = offset.length();
            if (distance > CROSSBOW_BLAST_RADIUS) {
                continue;
            }

            double falloff = 1.0 - (distance / CROSSBOW_BLAST_RADIUS);
            float damage = (float) (9.0 + 19.0 * falloff);
            victim.damage(world, world.getDamageSources().explosion(projectile, attacker), damage);

            Vec3d horizontal = new Vec3d(offset.x, 0.0, offset.z);
            if (horizontal.lengthSquared() < 1.0E-5) {
                horizontal = new Vec3d(0.0, 0.0, 1.0);
            }
            horizontal = horizontal.normalize();
            double push = 1.55 + 0.95 * falloff;
            victim.addVelocity(horizontal.x * push, 0.62 + 0.62 * falloff, horizontal.z * push);
        }

        // Controlled block list: no block entities, protected blocks or drops.
        breakBlastBlocks(attacker, world, center, 4.25, 96);
    }

    /** Large shockwave emitted when the Juggernaut lands a mace hit. */
    public static void maceHit(ServerPlayerEntity attacker, LivingEntity directTarget) {
        if (!(attacker.getEntityWorld() instanceof ServerWorld world) || !JuggernautUtil.hasHeart(attacker)) {
            return;
        }

        Vec3d center = directTarget.getEntityPos().add(0.0, directTarget.getHeight() * 0.35, 0.0);
        applyMaceWave(attacker, world, center, MACE_SHOCKWAVE_RADIUS, 17.0F, 2.25, 1.25);
        breakShockwaveBlocks(attacker, world, center, 4, 60);
    }

    /** Strong ground impact when a Heart carrier lands while wielding a mace. */
    public static void maceGroundImpact(ServerPlayerEntity attacker, double fallDistance) {
        if (!(attacker.getEntityWorld() instanceof ServerWorld world) || !JuggernautUtil.hasHeart(attacker)) {
            return;
        }

        Vec3d center = new Vec3d(attacker.getX(), attacker.getY() + 0.15, attacker.getZ());
        float damage = (float) Math.min(22.0, 14.0 + Math.max(0.0, fallDistance - 4.0) * 0.85);
        applyMaceWave(attacker, world, center, MACE_GROUND_RADIUS, damage, 2.65, 1.45);
        breakShockwaveBlocks(attacker, world, center, 5, 84);
    }

    private static void applyMaceWave(ServerPlayerEntity attacker, ServerWorld world, Vec3d center,
                                      double radius, float maxDamage, double horizontalPush, double verticalPush) {
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
        world.spawnParticles(ParticleTypes.SWEEP_ATTACK,
                center.x, center.y + 0.15, center.z, 30, radius * 0.5, 0.2, radius * 0.5, 0.0);
        world.spawnParticles(ParticleTypes.CRIT,
                center.x, center.y + 0.3, center.z, 150, radius * 0.5, 0.55, radius * 0.5, 0.28);
        world.spawnParticles(ParticleTypes.CLOUD,
                center.x, center.y, center.z, 90, radius * 0.58, 0.3, radius * 0.58, 0.22);
        spawnShockwaveRing(world, center, radius, ParticleTypes.ELECTRIC_SPARK, 64);
        spawnShockwaveRing(world, center, radius * 0.62, ParticleTypes.SOUL_FIRE_FLAME, 48);
        world.playSound(null, center.x, center.y, center.z,
                SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, SoundCategory.PLAYERS, 2.7F, 0.68F);

        Box area = new Box(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        for (LivingEntity victim : world.getEntitiesByClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (victim == attacker) {
                continue;
            }

            Vec3d offset = victim.getEntityPos().add(0.0, victim.getHeight() * 0.35, 0.0).subtract(center);
            double distance = offset.length();
            if (distance > radius) {
                continue;
            }

            double falloff = 1.0 - distance / radius;
            float damage = (float) (maxDamage * (0.55 + 0.45 * falloff));
            victim.damage(world, world.getDamageSources().playerAttack(attacker), damage);

            Vec3d horizontal = new Vec3d(offset.x, 0.0, offset.z);
            if (horizontal.lengthSquared() < 1.0E-5) {
                horizontal = new Vec3d(0.0, 0.0, 1.0);
            }
            horizontal = horizontal.normalize();
            double push = horizontalPush * (0.85 + 0.55 * falloff);
            victim.addVelocity(horizontal.x * push, verticalPush * (0.8 + 0.5 * falloff), horizontal.z * push);
        }
    }

    /** Axe passive: doubles shield wear, breaks the block stance, then blasts nearby foes away. */
    public static void axeShieldbreaker(ServerPlayerEntity attacker, PlayerEntity defender) {
        if (!(attacker.getEntityWorld() instanceof ServerWorld world)
                || !JuggernautUtil.hasHeart(attacker)
                || !defender.isBlocking()) {
            return;
        }

        ItemStack shield = defender.getBlockingItem();
        if (shield == null || shield.isEmpty() || !shield.isOf(Items.SHIELD)) {
            return;
        }

        Hand blockingHand = defender.getActiveHand();
        EquipmentSlot equipmentSlot = blockingHand == Hand.OFF_HAND
                ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;

        // Vanilla has already charged the normal shield-block durability cost.
        // Add a second heavy charge, then forcibly break the guard for 5 seconds.
        int extraDurability = 12;
        shield.damage(extraDurability, defender, equipmentSlot);
        defender.stopUsingItem();
        defender.getItemCooldownManager().set(Items.SHIELD.getDefaultStack(), 100);
        defender.damage(world, world.getDamageSources().playerAttack(attacker), 6.0F);

        Vec3d center = defender.getEntityPos().add(0.0, defender.getHeight() * 0.45, 0.0);
        world.spawnParticles(ParticleTypes.EXPLOSION,
                center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
        world.spawnParticles(ParticleTypes.CRIT,
                center.x, center.y, center.z, 30, 0.45, 0.45, 0.45, 0.2);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK,
                center.x, center.y, center.z, 32, 0.8, 0.55, 0.8, 0.14);
        world.playSound(null, center.x, center.y, center.z,
                SoundEvents.ITEM_SHIELD_BREAK, SoundCategory.PLAYERS, 2.2F, 0.72F);

        Box area = new Box(center.x - 5.5, center.y - 3.5, center.z - 5.5,
                center.x + 5.5, center.y + 3.5, center.z + 5.5);
        for (LivingEntity victim : world.getEntitiesByClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (victim == attacker) {
                continue;
            }
            Vec3d away = victim.getEntityPos().subtract(center);
            double distance = away.length();
            if (distance > 5.5) {
                continue;
            }
            Vec3d horizontal = new Vec3d(away.x, 0.0, away.z);
            if (horizontal.lengthSquared() < 1.0E-5) {
                horizontal = new Vec3d(0.0, 0.0, 1.0);
            }
            horizontal = horizontal.normalize();
            double strength = 1.45 + 0.9 * (1.0 - distance / 5.5);
            victim.addVelocity(horizontal.x * strength, 0.58 + 0.32 * (1.0 - distance / 5.5), horizontal.z * strength);
        }
        spawnShockwaveRing(world, center, 5.5, ParticleTypes.ELECTRIC_SPARK, 36);
    }

    private static void spawnShockwaveRing(ServerWorld world, Vec3d center, double radius,
                                           net.minecraft.particle.ParticleEffect particle, int points) {
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0 * i) / points;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            world.spawnParticles(particle, x, center.y + 0.12, z, 1, 0.025, 0.025, 0.025, 0.01);
        }
    }

    private static void breakBlastBlocks(ServerPlayerEntity attacker, ServerWorld world,
                                         Vec3d center, double radius, int maximum) {
        int broken = 0;
        int r = (int) Math.ceil(radius);
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int x = -r; x <= r && broken < maximum; x++) {
            for (int y = -r; y <= r && broken < maximum; y++) {
                for (int z = -r; z <= r && broken < maximum; z++) {
                    if ((x * x + y * y + z * z) > radius * radius) {
                        continue;
                    }
                    mutable.set((int) Math.floor(center.x) + x,
                            (int) Math.floor(center.y) + y,
                            (int) Math.floor(center.z) + z);
                    BlockPos pos = mutable.toImmutable();
                    BlockState state = world.getBlockState(pos);
                    if (!isBlastable(state) || world.getBlockEntity(pos) != null
                            || state.getHardness(world, pos) < 0.0F || !attacker.canModifyAt(world, pos)) {
                        continue;
                    }
                    if (world.breakBlock(pos, false, attacker)) {
                        broken++;
                    }
                }
            }
        }
    }

    private static boolean isBlastable(BlockState state) {
        return state.isIn(BlockTags.LEAVES)
                || state.isIn(BlockTags.PLANKS)
                || state.isOf(Blocks.GLASS)
                || state.isOf(Blocks.COBBLESTONE)
                || state.isOf(Blocks.DIRT)
                || state.isOf(Blocks.COARSE_DIRT)
                || state.isOf(Blocks.ROOTED_DIRT)
                || state.isOf(Blocks.GRAVEL)
                || state.isOf(Blocks.SAND)
                || state.getBlock() instanceof TransparentBlock
                || state.getBlock() instanceof PaneBlock;
    }

    private static void breakShockwaveBlocks(ServerPlayerEntity attacker, ServerWorld world,
                                             Vec3d center, int radius, int maximum) {
        int broken = 0;
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        int baseX = BlockPos.ofFloored(center.x, center.y, center.z).getX();
        int baseY = BlockPos.ofFloored(center.x, center.y, center.z).getY();
        int baseZ = BlockPos.ofFloored(center.x, center.y, center.z).getZ();

        for (int x = -radius; x <= radius && broken < maximum; x++) {
            for (int z = -radius; z <= radius && broken < maximum; z++) {
                if ((x * x) + (z * z) > radius * radius) {
                    continue;
                }
                for (int y = -1; y <= 1 && broken < maximum; y++) {
                    mutable.set(baseX + x, baseY + y, baseZ + z);
                    BlockPos pos = mutable.toImmutable();
                    BlockState state = world.getBlockState(pos);
                    if (!isShockwaveBreakable(state) || world.getBlockEntity(pos) != null
                            || state.getHardness(world, pos) < 0.0F || !attacker.canModifyAt(world, pos)) {
                        continue;
                    }
                    if (world.breakBlock(pos, false, attacker)) {
                        broken++;
                    }
                }
            }
        }
    }

    private static boolean isShockwaveBreakable(BlockState state) {
        return state.isOf(Blocks.COBBLESTONE)
                || state.isOf(Blocks.MOSSY_COBBLESTONE)
                || state.isOf(Blocks.STONE_BRICKS)
                || state.isOf(Blocks.CRACKED_STONE_BRICKS)
                || state.isOf(Blocks.MOSSY_STONE_BRICKS)
                || state.isOf(Blocks.DEEPSLATE_BRICKS)
                || state.isOf(Blocks.CRACKED_DEEPSLATE_BRICKS)
                || state.isOf(Blocks.BRICKS);
    }
}
