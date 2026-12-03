package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.effect.JuggernautEffects;
import com.azoolotl.abyssal.item.HeartOfTheAbyssItem;
import com.azoolotl.abyssal.util.JuggernautUtil;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "dropItem(Lnet/minecraft/item/ItemStack;Z)Lnet/minecraft/entity/ItemEntity;",
            at = @At("HEAD"), cancellable = true)
    private void abyssal$blockManualHeartDrop(ItemStack stack, boolean retainOwnership,
                                              CallbackInfoReturnable<ItemEntity> cir) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        // Keep death processing free to emit the Heart; normal live-player drops are blocked.
        if (player.isAlive() && HeartOfTheAbyssItem.isHeart(stack)) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "dropCreativeStack(Lnet/minecraft/item/ItemStack;)V",
            at = @At("HEAD"), cancellable = true)
    private void abyssal$blockCreativeHeartDrop(ItemStack stack, CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (player.isAlive() && HeartOfTheAbyssItem.isHeart(stack)) {
            ci.cancel();
        }
    }

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void abyssal$tickJuggernautEffects(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayerEntity serverPlayer) {
            JuggernautEffects.tick(serverPlayer);
        }
    }

    @Inject(method = "checkGliding()Z", at = @At("HEAD"), cancellable = true)
    private void abyssal$preventStartingElytraFlight(CallbackInfoReturnable<Boolean> cir) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (JuggernautUtil.hasHeart(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "startGliding()V", at = @At("HEAD"), cancellable = true)
    private void abyssal$denyElytraStart(CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (JuggernautUtil.hasHeart(player)) {
            ci.cancel();
        }
    }
}
