package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.combat.JuggernautWeaponEffects;
import com.azoolotl.abyssal.util.JuggernautUtil;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ProjectileEntity.class)
public abstract class ProjectileEntityMixin {
    @Unique
    private boolean abyssal$impactDetonated;

    @Inject(method = "onCollision(Lnet/minecraft/util/hit/HitResult;)V", at = @At("HEAD"))
    private void abyssal$detonateJuggernautCrossbow(HitResult hitResult, CallbackInfo ci) {
        ProjectileEntity projectile = (ProjectileEntity) (Object) this;
        if (abyssal$impactDetonated
                || !(projectile instanceof ArrowEntity || projectile instanceof FireworkRocketEntity)
                || !projectile.getCommandTags().contains(JuggernautWeaponEffects.explosiveCrossbowTag())
                || !(projectile.getOwner() instanceof ServerPlayerEntity shooter)
                || !(projectile.getEntityWorld() instanceof ServerWorld)
                || !JuggernautUtil.hasHeart(shooter)) {
            return;
        }

        abyssal$impactDetonated = true;
        JuggernautWeaponEffects.crossbowImpact(shooter, projectile, hitResult.getPos());
    }
}
