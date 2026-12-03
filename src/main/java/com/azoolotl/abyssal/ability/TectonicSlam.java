package com.azoolotl.abyssal.ability;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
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
import java.util.Map;
import java.util.UUID;

/** Cataclysmic Fissure (TectonicSlam): 15-tick telegraph followed by a 25 x 5 x 4 trench. */
public final class TectonicSlam {
    private static final int TELEGRAPH_TICKS = 15;
    private static final Map<UUID, Cast> ACTIVE = new HashMap<>();

    private TectonicSlam() {}

    public static boolean isCasting(UUID playerId) {
        return ACTIVE.containsKey(playerId);
    }

    public static void begin(ServerPlayerEntity player) {
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        Vec3d look = player.getRotationVec(1.0F);
        Vec3d direction = new Vec3d(look.x, 0.0D, look.z);
        if (direction.lengthSquared() < 1.0E-5D) {
            direction = new Vec3d(0.0D, 0.0D, 1.0D);
        }
        direction = direction.normalize();

        ACTIVE.put(player.getUuid(), new Cast(world.getRegistryKey(), player.getEntityPos(), direction));
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.7F, 0.62F);
        player.sendMessage(Text.literal("§5§lCATACLYSMIC FISSURE §7— §f0.75s"), true);
    }

    public static void tick(ServerPlayerEntity caster) {
        Cast cast = ACTIVE.get(caster.getUuid());
        if (cast == null) return;

        if (!caster.getEntityWorld().getRegistryKey().equals(cast.dimension)) {
            ACTIVE.remove(caster.getUuid());
            return;
        }

        ServerWorld world = (ServerWorld) caster.getEntityWorld();
        cast.ticks++;
        spawnTelegraph(world, cast);
        if (cast.ticks >= TELEGRAPH_TICKS) {
            detonate(caster, cast);
            ACTIVE.remove(caster.getUuid());
        }
    }

    public static void cancel(ServerPlayerEntity player) {
        ACTIVE.remove(player.getUuid());
    }

    private static void spawnTelegraph(ServerWorld world, Cast cast) {
        Vec3d side = new Vec3d(-cast.direction.z, 0.0D, cast.direction.x);
        // Five-wide lane, with a slightly reduced particle density to keep multiplayer costs predictable.
        for (int distance = 1; distance <= 25; distance++) {
            Vec3d center = cast.origin.add(cast.direction.multiply(distance));
            for (int width = -2; width <= 2; width++) {
                if (distance % 2 != 0 && width % 2 != 0) continue;
                Vec3d point = center.add(side.multiply(width));
                world.spawnParticles(ParticleTypes.SCULK_SOUL,
                        point.x, cast.origin.y - 0.15D, point.z, 1,
                        0.0D, 0.025D, 0.0D, 0.0D);
                if ((distance + width) % 3 == 0) {
                    world.spawnParticles(ParticleTypes.PORTAL,
                            point.x, cast.origin.y - 0.1D, point.z, 2,
                            0.0D, 0.08D, 0.0D, 0.04D);
                }
            }
        }
    }

    private static void detonate(ServerPlayerEntity caster, Cast cast) {
        ServerWorld world = (ServerWorld) caster.getEntityWorld();
        Vec3d side = new Vec3d(-cast.direction.z, 0.0D, cast.direction.x);
        int baseY = MathHelper.floor(cast.origin.y) - 1;
        int debrisCount = 0;
        int fireCount = 0;

        for (int distance = 1; distance <= 25; distance++) {
            Vec3d center = cast.origin.add(cast.direction.multiply(distance));
            for (int width = -2; width <= 2; width++) {
                Vec3d column = center.add(side.multiply(width));
                int x = MathHelper.floor(column.x);
                int z = MathHelper.floor(column.z);

                for (int depth = 0; depth < 4; depth++) {
                    BlockPos pos = new BlockPos(x, baseY - depth, z);
                    BlockState state = world.getBlockState(pos);
                    if (!canBreak(caster, world, pos, state)) continue;

                    if (debrisCount < 12 && depth == 0 && world.getRandom().nextFloat() < 0.035F) {
                        FallingBlockEntity debris = FallingBlockEntity.spawnFromBlock(world, pos, state);
                        debris.setVelocity(
                                cast.direction.x * 0.13D + (world.getRandom().nextDouble() - 0.5D) * 0.16D,
                                0.48D + world.getRandom().nextDouble() * 0.24D,
                                cast.direction.z * 0.13D + (world.getRandom().nextDouble() - 0.5D) * 0.16D
                        );
                        debrisCount++;
                    } else {
                        breakWithoutDrops(world, pos, state);
                    }
                }

                BlockPos firePos = new BlockPos(x, baseY - 3, z);
                if (fireCount < 10 && world.getRandom().nextFloat() < 0.035F
                        && world.getBlockState(firePos).isAir()
                        && caster.canModifyAt(world, firePos)
                        && Blocks.FIRE.getDefaultState().canPlaceAt(world, firePos)) {
                    world.setBlockState(firePos, Blocks.FIRE.getDefaultState(), Block.NOTIFY_ALL);
                    fireCount++;
                }
            }
        }

        damageTargets(caster, cast);
        double midX = cast.origin.x + cast.direction.x * 12.5D;
        double midZ = cast.origin.z + cast.direction.z * 12.5D;
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                midX, cast.origin.y, midZ, 3, 10.0D, 0.2D, 10.0D, 0.0D);
        world.spawnParticles(ParticleTypes.SCULK_SOUL,
                midX, cast.origin.y, midZ, 90, 11.0D, 0.6D, 11.0D, 0.16D);
        world.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 3.0F, 0.72F);
    }

    private static void damageTargets(ServerPlayerEntity caster, Cast cast) {
        ServerWorld world = (ServerWorld) caster.getEntityWorld();
        Vec3d side = new Vec3d(-cast.direction.z, 0.0D, cast.direction.x);
        Vec3d end = cast.origin.add(cast.direction.multiply(25.0D));
        Box bounds = new Box(
                Math.min(cast.origin.x, end.x) - 4.0D,
                cast.origin.y - 5.0D,
                Math.min(cast.origin.z, end.z) - 4.0D,
                Math.max(cast.origin.x, end.x) + 4.0D,
                cast.origin.y + 5.0D,
                Math.max(cast.origin.z, end.z) + 4.0D
        );

        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, bounds,
                entity -> entity != caster && entity.isAlive())) {
            Vec3d offset = target.getEntityPos().subtract(cast.origin);
            double along = offset.dotProduct(cast.direction);
            double across = Math.abs(offset.dotProduct(side));
            if (along < 0.0D || along > 25.0D || across > 2.5D
                    || Math.abs(target.getY() - cast.origin.y) > 4.0D) continue;

            // Sonic-boom damage bypasses ordinary armor mitigation.
            target.damage(world, world.getDamageSources().sonicBoom(caster), 12.0F);
            Vec3d velocity = target.getVelocity();
            target.setVelocity(velocity.x, 1.1D, velocity.z);
            if (target instanceof PlayerEntity player) {
                player.getItemCooldownManager().set(Items.SHIELD.getDefaultStack(), 100);
            }
        }
    }

    private static boolean canBreak(ServerPlayerEntity player, ServerWorld world,
                                    BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (world.isOutOfHeightLimit(pos)) return false;
        if (state.isOf(Blocks.BEDROCK) || state.isOf(Blocks.OBSIDIAN)) return false;
        // This also protects chests, barrels, spawners, shulkers, and other block entities.
        if (state.hasBlockEntity() || state.getHardness(world, pos) < 0.0F) return false;
        return player.canModifyAt(world, pos);
    }

    private static void breakWithoutDrops(ServerWorld world, BlockPos pos, BlockState state) {
        world.syncWorldEvent(null, WorldEvents.BLOCK_BROKEN, pos, Block.getRawIdFromState(state));
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
    }

    private static final class Cast {
        private final net.minecraft.registry.RegistryKey<World> dimension;
        private final Vec3d origin;
        private final Vec3d direction;
        private int ticks;

        private Cast(net.minecraft.registry.RegistryKey<World> dimension, Vec3d origin, Vec3d direction) {
            this.dimension = dimension;
            this.origin = origin;
            this.direction = direction;
        }
    }
}
