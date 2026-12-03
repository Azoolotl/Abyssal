package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.item.HeartOfTheAbyssItem;
import net.minecraft.inventory.Inventory;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public interface InventoryMixin {
    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    private void abyssal$rejectHeartInInventory(int slot, ItemStack stack,
                                                 CallbackInfoReturnable<Boolean> cir) {
        if (HeartOfTheAbyssItem.isHeart(stack) && !((Object) this instanceof PlayerInventory)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canTransferTo", at = @At("HEAD"), cancellable = true)
    private void abyssal$rejectHeartHopperTransfer(Inventory hopperInventory, int slot, ItemStack stack,
                                                   CallbackInfoReturnable<Boolean> cir) {
        if (HeartOfTheAbyssItem.isHeart(stack)) {
            cir.setReturnValue(false);
        }
    }
}
