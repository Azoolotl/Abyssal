package com.azoolotl.abyssal.ability;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldEvents;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Abyssal Nova (OverdriveSurge): 30-tick gravity-warp charge, pull, then an 8-block detonation. */
public final class OverdriveSurge {
    private static final int CHARGE_TICKS = 30;
    private static final Map<UUID, Cast> ACTIVE = new HashMap<>();

    private OverdriveSurge() {}

    public static boolean isCasting(UUID playerId) {
        return ACTIVE.containsKey(playerId);
    }

    public static void begin(ServerPlayerEntity player) {
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        boolean previousNoGravity = player.hasNoGravity();
        player.setNoGravity(true);
        ACTIVE.put(player.getUuid(), new Cast(world.getRegistryKey(), previousNoGravity));
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, SoundCategory.PLAYERS, 1.8F, 0.48F);
        player.sendMessage(Text.literal("§5§lABYSSAL NOVA §7— §fCHARGING"), true);
    }

    public static void tick(ServerPlayerEntity caster) {
        Cast cast = ACTIVE.get(caster.getUuid());
        if (cast == null) return;

        if (!caster.getEntityWorld().getRegistryKey().equals(cast.dimension)) {
            caster.setNoGravity(cast.previousNoGravity);
            ACTIVE.remove(caster.getUuid());
            return;
        }

        ServerWorld world = (ServerWorld) caster.getEntityWorld();
        cast.ticks++;
        Vec3d center = caster.getEntityPos();

        if (cast.ticks <= 10) {
            // Controlled lift: 0.1 blocks per tick for one block of total rise.
            Vec3d velocity = caster.getVelocity();
            caster.setVelocity(velocity.x, 0.1D, velocity.z);
        } else if (cast.ticks == 11) {
            // Hold altitude for the remainder of the charge instead of drifting upward.
            Vec3d velocity = caster.getVelocity();
            caster.setVelocity(velocity.x, 0.0D, velocity.z);
        }

        if (cast.ticks % 5 == 0) {
            float pitch = 0.55F + 0.85F * (cast.ticks / (float) CHARGE_TICKS);
            world.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                    SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, SoundCategory.PLAYERS, 1.25F, pitch);
        }

        world.spawnParticles(ParticleTypes.REVERSE_PORTAL,
                center.x, center.y + 0.8D, center.z, 18, 2.5D, 1.2D, 2.5D, 0.12D);
        world.spawnParticles(ParticleTypes.SCULK_SOUL,
                center.x, center.y + 0.5D, center.z, 5, 1.6D, 0.8D, 1.6D, 0.06D);
        pullNearbyEntities(caster, cast);

        if (cast.ticks >= CHARGE_TICKS) {
            caster.setNoGravity(cast.previousNoGravity);
            ACTIVE.remove(caster.getUuid());
            detonate(caster, cast);
        }
    }

    public static void cancel(ServerPlayerEntity player) {
        Cast cast = ACTIVE.remove(player.getUuid());
        if (cast != null) {
            player.setNoGravity(cast.previousNoGravity);
        }
    }

    private static void pullNearbyEntities(ServerPlayerEntity caster, Cast cast) {
        ServerWorld world = (ServerWorld) caster.getEntityWorld();
        Box bounds = caster.getBoundingBox().expand(14.0D);
        Vec3d center = caster.getEntityPos();
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, bounds,
                entity -> entity != caster && entity.isAlive() && entity.squaredDistanceTo(caster) <= 196.0D)) {
            Vec3d delta = center.subtract(target.getEntityPos());
            if (delta.lengthSquared() < 0.01D) continue;
            Vec3d pull = delta.normalize().multiply(0.22D);
            Vec3d velocity = target.getVelocity();
            target.setVelocity(velocity.x + pull.x, velocity.y + pull.y + 0.025D, velocity.z + pull.z);
            if (target instanceof PlayerEntity player) {
                cast.pulledPlayers.add(player.getUuid());
            }
        }
    }

    private static void detonate(ServerPlayerEntity caster, Cast cast) {
        ServerWorld world = (ServerWorld) caster.getEntityWorld();
        Vec3d center = caster.getEntityPos();
        BlockPos centerPos = BlockPos.ofFloored(center);
        int radius = 8;

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z > radius * radius) continue;
                    BlockPos pos = centerPos.add(x, y, z);
                    BlockState state = world.getBlockState(pos);
                    if (!canBreak(caster, world, pos, state)) continue;
                    breakWithoutDrops(world, pos, state);
                }
            }
        }

        int pulledPlayerCount = cast.pulledPlayers.size();
        float damage = Math.min(24.0F, 8.0F + 2.5F * pulledPlayerCount);
        Box blastBounds = new Box(
                center.x - 8.0D, center.y - 8.0D, center.z - 8.0D,
                center.x + 8.0D, center.y + 8.0D, center.z + 8.0D
        );
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, blastBounds,
                entity -> entity != caster && entity.isAlive() && entity.squaredDistanceTo(caster) <= 64.0D)) {
            Vec3d away = target.getEntityPos().subtract(center);
            if (away.lengthSquared() < 1.0E-4D) {
                away = caster.getRotationVec(1.0F);
            }
            away = new Vec3d(away.x, 0.0D, away.z);
            if (away.lengthSquared() < 1.0E-4D) {
                away = new Vec3d(0.0D, 0.0D, 1.0D);
            }
            away = away.normalize().multiply(2.2D);
            target.damage(world, world.getDamageSources().sonicBoom(caster), damage);
            target.setVelocity(away.x, 0.8D, away.z);
        }

        igniteSurface(caster, centerPos);
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                center.x, center.y + 0.2D, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        world.spawnParticles(ParticleTypes.PORTAL,
                center.x, center.y + 1.0D, center.z, 220, 5.5D, 4.0D, 5.5D, 0.34D);
        world.spawnParticles(ParticleTypes.SCULK_SOUL,
                center.x, center.y + 0.5D, center.z, 110, 5.0D, 3.5D, 5.0D, 0.22D);
        world.playSound(null, center.x, center.y, center.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 4.0F, 0.58F);
        world.playSound(null, center.x, center.y, center.z,
                SoundEvents.ENTITY_WARDEN_ROAR, SoundCategory.PLAYERS, 2.0F, 0.82F);
        caster.sendMessage(Text.literal("§5§lABYSSAL NOVA DETONATED §7— §f" + pulledPlayerCount
                + " players consumed §8(§c" + damage + " damage§8)"), true);
    }

    private static void igniteSurface(ServerPlayerEntity caster, BlockPos center) {
        ServerWorld world = (ServerWorld) caster.getEntityWorld();
        int placed = 0;
        for (int attempt = 0; attempt < 42 && placed < 18; attempt++) {
            double angle = world.getRandom().nextDouble() * Math.PI * 2.0D;
            double distance = Math.sqrt(world.getRandom().nextDouble()) * 7.0D;
            int x = center.getX() + MathHelper.floor(Math.cos(angle) * distance);
            int z = center.getZ() + MathHelper.floor(Math.sin(angle) * distance);
            for (int y = center.getY() + 5; y >= center.getY() - 8; y--) {
                BlockPos firePos = new BlockPos(x, y, z);
                if (!world.getBlockState(firePos).isAir()) continue;
                if (!world.getBlockState(firePos.down()).isSolidBlock(world, firePos.down())) continue;
                if (!caster.canModifyAt(world, firePos)) break;
                if (Blocks.FIRE.getDefaultState().canPlaceAt(world, firePos)) {
                    world.setBlockState(firePos, Blocks.FIRE.getDefaultState(), Block.NOTIFY_ALL);
                    placed++;
                }
                break;
            }
        }
    }

    private static boolean canBreak(ServerPlayerEntity player, ServerWorld world,
                                    BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (world.isOutOfHeightLimit(pos)) return false;
        if (state.isOf(Blocks.BEDROCK) || state.isOf(Blocks.OBSIDIAN)) return false;
        if (state.hasBlockEntity() || state.getHardness(world, pos) < 0.0F) return false;
        return player.canModifyAt(world, pos);
    }

    private static void breakWithoutDrops(ServerWorld world, BlockPos pos, BlockState state) {
        world.syncWorldEvent(null, WorldEvents.BLOCK_BROKEN, pos, Block.getRawIdFromState(state));
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
    }

    private static final class Cast {
        private final net.minecraft.registry.RegistryKey<World> dimension;
        private final boolean previousNoGravity;
        private final Set<UUID> pulledPlayers = new HashSet<>();
        private int ticks;

        private Cast(net.minecraft.registry.RegistryKey<World> dimension, boolean previousNoGravity) {
            this.dimension = dimension;
            this.previousNoGravity = previousNoGravity;
        }
    }
}
