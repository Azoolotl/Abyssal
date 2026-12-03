package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.item.HeartOfTheAbyssItem;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void abyssal$protectDroppedHeart(CallbackInfo ci) {
        ItemEntity entity = (ItemEntity) (Object) this;
        if (!HeartOfTheAbyssItem.isHeart(entity.getStack())) {
            return;
        }

        entity.setInvulnerable(true);
        entity.setNeverDespawn();

        World world = entity.getEntityWorld();
        if (entity.getY() < world.getBottomY() + 1.0) {
            entity.setPosition(entity.getX(), world.getBottomY() + 2.0, entity.getZ());
            entity.setVelocity(0.0, 0.0, 0.0);
        }

        if (world instanceof ServerWorld serverWorld && entity.age % 10 == 0) {
            serverWorld.spawnParticles(ParticleTypes.PORTAL,
                    entity.getX(), entity.getY() + 0.2, entity.getZ(),
                    5, 0.18, 0.18, 0.18, 0.02);
            serverWorld.spawnParticles(ParticleTypes.SCULK_SOUL,
                    entity.getX(), entity.getY() + 0.25, entity.getZ(),
                    2, 0.10, 0.10, 0.10, 0.01);
        }
    }

    @Inject(method = "damage(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/damage/DamageSource;F)Z",
            at = @At("HEAD"), cancellable = true)
    private void abyssal$cancelHeartItemDamage(ServerWorld world, DamageSource source, float amount,
                                               CallbackInfoReturnable<Boolean> cir) {
        ItemEntity entity = (ItemEntity) (Object) this;
        if (HeartOfTheAbyssItem.isHeart(entity.getStack())) {
            cir.setReturnValue(false);
        }
    }
}
