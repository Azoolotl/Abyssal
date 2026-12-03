package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.event.DeathTransferManager;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Captures the artifact before ServerPlayerEntity delegates into vanilla death/drop processing. */
@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {
    @Inject(method = "onDeath(Lnet/minecraft/entity/damage/DamageSource;)V", at = @At("HEAD"))
    private void abyssal$captureHeartBeforeDeath(DamageSource damageSource, CallbackInfo ci) {
        DeathTransferManager.captureBeforeDeath((ServerPlayerEntity) (Object) this);
    }
}
