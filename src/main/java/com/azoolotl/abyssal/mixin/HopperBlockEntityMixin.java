package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.item.HeartOfTheAbyssItem;
import net.minecraft.block.entity.Hopper;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HopperBlockEntity.class)
public abstract class HopperBlockEntityMixin {
    @Inject(
            method = "canInsert(Lnet/minecraft/inventory/Inventory;Lnet/minecraft/item/ItemStack;ILnet/minecraft/util/math/Direction;)Z",
            at = @At("HEAD"), cancellable = true
    )
    private static void abyssal$rejectHeartHopperInsertion(Inventory inventory, ItemStack stack,
                                                           int slot, Direction side,
                                                           CallbackInfoReturnable<Boolean> cir) {
        if (HeartOfTheAbyssItem.isHeart(stack)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "extract(Lnet/minecraft/inventory/Inventory;Lnet/minecraft/entity/ItemEntity;)Z",
            at = @At("HEAD"), cancellable = true
    )
    private static void abyssal$rejectHeartItemPickup(Inventory inventory, ItemEntity itemEntity,
                                                      CallbackInfoReturnable<Boolean> cir) {
        if (HeartOfTheAbyssItem.isHeart(itemEntity.getStack())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "extract(Lnet/minecraft/block/entity/Hopper;Lnet/minecraft/inventory/Inventory;ILnet/minecraft/util/math/Direction;)Z",
            at = @At("HEAD"), cancellable = true
    )
    private static void abyssal$rejectHeartInventoryExtraction(Hopper hopper, Inventory inventory,
                                                               int slot, Direction side,
                                                               CallbackInfoReturnable<Boolean> cir) {
        if (slot >= 0 && slot < inventory.size()
                && HeartOfTheAbyssItem.isHeart(inventory.getStack(slot))) {
            cir.setReturnValue(false);
        }
    }
}
