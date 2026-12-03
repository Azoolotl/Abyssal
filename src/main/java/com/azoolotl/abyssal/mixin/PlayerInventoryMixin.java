package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.item.HeartOfTheAbyssItem;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerInventory.class)
public abstract class PlayerInventoryMixin {
    @Inject(method = "dropSelectedItem(Z)Lnet/minecraft/item/ItemStack;",
            at = @At("HEAD"), cancellable = true)
    private void abyssal$preventSelectedHeartDrop(boolean entireStack,
                                                   CallbackInfoReturnable<ItemStack> cir) {
        PlayerInventory inventory = (PlayerInventory) (Object) this;
        if (HeartOfTheAbyssItem.isHeart(inventory.getSelectedStack())) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
