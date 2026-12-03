package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.util.JuggernautUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.EnderPearlItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnderPearlItem.class)
public abstract class EnderPearlItemMixin {
    @Inject(
            method = "use(Lnet/minecraft/world/World;Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/Hand;)Lnet/minecraft/util/ActionResult;",
            at = @At("HEAD"), cancellable = true
    )
    private void abyssal$sealEnderPearls(World world, PlayerEntity user, Hand hand,
                                         CallbackInfoReturnable<ActionResult> cir) {
        if (!JuggernautUtil.hasHeart(user)) {
            return;
        }

        if (!world.isClient() && user instanceof ServerPlayerEntity serverPlayer && serverPlayer.age % 20 == 0) {
            serverPlayer.sendMessage(Text.literal("The Heart seals away your Ender Pearls."), true);
        }
        cir.setReturnValue(ActionResult.FAIL);
    }
}
