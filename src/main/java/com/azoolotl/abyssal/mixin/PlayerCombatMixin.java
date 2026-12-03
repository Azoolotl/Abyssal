package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.combat.JuggernautWeaponEffects;
import com.azoolotl.abyssal.util.JuggernautUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerCombatMixin {
    @Unique
    private boolean abyssal$chargedMaceAttack;

    @Inject(method = "attack(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"))
    private void abyssal$prepareWeaponPassives(Entity target, CallbackInfo ci) {
        if (!((Object) this instanceof ServerPlayerEntity attacker)
                || !JuggernautUtil.hasHeart(attacker)
                || attacker.getAttackCooldownProgress(0.5F) < 0.90F) {
            abyssal$chargedMaceAttack = false;
            return;
        }

        abyssal$chargedMaceAttack = attacker.getMainHandStack().isOf(Items.MACE);

        // Break an actively raised shield before vanilla resolves this same
        // axe hit, so the Juggernaut's attack lands instead of being absorbed.
        if (attacker.getMainHandStack().getItem() instanceof AxeItem
                && target instanceof PlayerEntity defender
                && defender.isBlocking()) {
            JuggernautWeaponEffects.axeShieldbreaker(attacker, defender);
        }
    }

    @Inject(method = "attack(Lnet/minecraft/entity/Entity;)V", at = @At("TAIL"))
    private void abyssal$applyMaceShockwave(Entity target, CallbackInfo ci) {
        boolean chargedMaceAttack = abyssal$chargedMaceAttack;
        abyssal$chargedMaceAttack = false;

        if (!chargedMaceAttack
                || !((Object) this instanceof ServerPlayerEntity attacker)
                || !JuggernautUtil.hasHeart(attacker)
                || !(target instanceof net.minecraft.entity.LivingEntity livingTarget)
                || !livingTarget.isAlive()) {
            return;
        }

        JuggernautWeaponEffects.maceHit(attacker, livingTarget);
    }

    @Inject(method = "handleFallDamage(DFLnet/minecraft/entity/damage/DamageSource;)Z", at = @At("HEAD"))
    private void abyssal$maceGroundSlam(double fallDistance, float damagePerDistance,
                                        DamageSource damageSource,
                                        CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof ServerPlayerEntity player)
                || fallDistance < 4.0
                || !player.getMainHandStack().isOf(Items.MACE)
                || !JuggernautUtil.hasHeart(player)) {
            return;
        }

        JuggernautWeaponEffects.maceGroundImpact(player, fallDistance);
    }
}
