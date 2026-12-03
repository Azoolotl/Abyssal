package com.azoolotl.abyssal.effect;

import com.azoolotl.abyssal.AbyssalJuggernaut;
import com.azoolotl.abyssal.util.JuggernautUtil;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.PaneBlock;

/** Server-authoritative passive effects granted by the canonical Heart. */
public final class JuggernautEffects {
    private static final Identifier SIEGE_PLATING_MODIFIER_ID =
            Identifier.of(AbyssalJuggernaut.MOD_ID, "siege_plating_knockback");
    private static final EntityAttributeModifier SIEGE_PLATING_MODIFIER =
            new EntityAttributeModifier(
                    SIEGE_PLATING_MODIFIER_ID,
                    0.60,
                    EntityAttributeModifier.Operation.ADD_VALUE
            );

    private JuggernautEffects() {}

    public static void tick(ServerPlayerEntity player) {
        boolean holder = JuggernautUtil.hasHeart(player);
        boolean fullArmor = holder && JuggernautUtil.hasFullArmorSet(player);

        updateKnockbackResistance(player, fullArmor);

        if (!holder) {
            return;
        }

        // A Heart carrier cannot maintain Elytra flight, including when the
        // artifact is acquired while already gliding.
        if (player.isGliding()) {
            player.stopGliding();
        }

        if (player.age % 5 == 0) {
            spawnAbyssAura(player);
        }

        if (fullArmor && player.isSprinting() && player.age % 2 == 0) {
            breakFragileCollisionBlocks(player);
        }
    }

    private static void updateKnockbackResistance(ServerPlayerEntity player, boolean enabled) {
        EntityAttributeInstance attribute = player.getAttributeInstance(EntityAttributes.KNOCKBACK_RESISTANCE);
        if (attribute == null) {
            return;
        }

        boolean present = attribute.hasModifier(SIEGE_PLATING_MODIFIER_ID);
        if (enabled && !present) {
            attribute.addTemporaryModifier(SIEGE_PLATING_MODIFIER);
        } else if (!enabled && present) {
            attribute.removeModifier(SIEGE_PLATING_MODIFIER_ID);
        }
    }

    private static void spawnAbyssAura(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) {
            return;
        }

        world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME,
                player.getX(), player.getY() + 0.9, player.getZ(),
                3, 0.34, 0.55, 0.34, 0.005);
        world.spawnParticles(ParticleTypes.SCULK_SOUL,
                player.getX(), player.getY() + 0.75, player.getZ(),
                1, 0.28, 0.45, 0.28, 0.003);
    }

    private static void breakFragileCollisionBlocks(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) {
            return;
        }

        Vec3d velocity = player.getVelocity();
        Vec3d forwardSweep = new Vec3d(velocity.x * 0.75, 0.0, velocity.z * 0.75);
        Box scanBox = player.getBoundingBox().expand(0.12, 0.04, 0.12).stretch(forwardSweep);

        BlockPos min = BlockPos.ofFloored(scanBox.minX, scanBox.minY + 0.03, scanBox.minZ);
        BlockPos max = BlockPos.ofFloored(scanBox.maxX, scanBox.maxY, scanBox.maxZ);
        int minX = min.getX();
        int minY = min.getY();
        int minZ = min.getZ();
        int maxX = max.getX();
        int maxY = max.getY();
        int maxZ = max.getZ();

        BlockPos.Mutable mutable = new BlockPos.Mutable();
        int broken = 0;

        for (int x = minX; x <= maxX && broken < 8; x++) {
            for (int y = minY; y <= maxY && broken < 8; y++) {
                for (int z = minZ; z <= maxZ && broken < 8; z++) {
                    mutable.set(x, y, z);
                    BlockPos pos = mutable.toImmutable();
                    BlockState state = world.getBlockState(pos);

                    if (state.isAir() || !isFragile(state) || state.getHardness(world, pos) < 0.0F) {
                        continue;
                    }
                    if (world.getBlockEntity(pos) != null || !player.canModifyAt(world, pos)) {
                        continue;
                    }
                    if (!new Box(pos).intersects(scanBox)) {
                        continue;
                    }

                    // No drops: avoids item spam and keeps sprint momentum smooth.
                    if (world.breakBlock(pos, false, player)) {
                        broken++;
                    }
                }
            }
        }
    }

    private static boolean isFragile(BlockState state) {
        return state.isIn(BlockTags.LEAVES)
                || state.isIn(BlockTags.WOODEN_DOORS)
                || state.isIn(BlockTags.FENCES)
                || state.isIn(BlockTags.FENCE_GATES)
                || state.isOf(Blocks.COBWEB)
                || state.isOf(Blocks.TORCH)
                || state.isOf(Blocks.WALL_TORCH)
                || state.isOf(Blocks.SOUL_TORCH)
                || state.isOf(Blocks.SOUL_WALL_TORCH)
                || state.getBlock() instanceof TransparentBlock
                || state.getBlock() instanceof PaneBlock;
    }
}
