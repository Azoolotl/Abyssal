package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.util.JuggernautUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(
            method = "damage(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/damage/DamageSource;F)Z",
            at = @At("HEAD"), cancellable = true
    )
    private void abyssal$siegePlatingSuffocationImmunity(ServerWorld world, DamageSource source,
                                                         float amount,
                                                         CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof PlayerEntity player
                && source.isOf(DamageTypes.IN_WALL)
                && JuggernautUtil.hasHeart(player)
                && JuggernautUtil.hasFullArmorSet(player)) {
            cir.setReturnValue(false);
        }
    }
}
