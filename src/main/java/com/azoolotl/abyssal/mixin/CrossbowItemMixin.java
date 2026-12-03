package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.combat.JuggernautWeaponEffects;
import com.azoolotl.abyssal.util.JuggernautUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.CrossbowItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {
    @Inject(
            method = "shoot(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/projectile/ProjectileEntity;IFFFLnet/minecraft/entity/LivingEntity;)V",
            at = @At("TAIL")
    )
    private void abyssal$empowerCrossbow(LivingEntity shooter, ProjectileEntity projectile,
                                         int index, float speed, float divergence, float yaw,
                                         LivingEntity target, CallbackInfo ci) {
        if (!(shooter instanceof ServerPlayerEntity serverPlayer)
                || !(shooter.getWorld() instanceof ServerWorld world)
                || !JuggernautUtil.hasHeart(serverPlayer)) {
            return;
        }

        // Only crossbow projectiles receive the impact explosion tag.
        projectile.addCommandTag(JuggernautWeaponEffects.explosiveCrossbowTag());

        // Multishot already makes its own three-shot fan. Add one extra pair
        // once per crossbow discharge, not once for each vanilla multishot lane.
        if (index != 0) {
            return;
        }

        Vec3d forward = shooter.getRotationVec(1.0F);
        for (float angle : new float[]{-10.0F, 10.0F}) {
            ProjectileEntity extra;
            if (projectile instanceof PersistentProjectileEntity arrow) {
                extra = new ArrowEntity(world, shooter, arrow.getItemStack().copy(),
                        arrow.getWeaponStack() == null ? null : arrow.getWeaponStack().copy());
                if (arrow.isCritical()) {
                    ((PersistentProjectileEntity) extra).setCritical(true);
                }
            } else if (projectile instanceof FireworkRocketEntity firework) {
                extra = new FireworkRocketEntity(world, firework.getStack().copy(), shooter);
            } else {
                continue;
            }

            Vec3d spread = forward.rotateY((float) Math.toRadians(angle));
            extra.setVelocity(spread.x, spread.y, spread.z, speed, divergence);
            extra.addCommandTag(JuggernautWeaponEffects.explosiveCrossbowTag());
            world.spawnEntity(extra);
        }
    }
}
