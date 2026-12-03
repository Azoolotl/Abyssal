package com.azoolotl.abyssal.mixin;

import com.azoolotl.abyssal.item.HeartOfTheAbyssItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenHandler.class)
public abstract class ScreenHandlerMixin {
    @Shadow @Final public DefaultedList<Slot> slots;
    @Shadow public abstract ItemStack getCursorStack();
    @Shadow public abstract Slot getSlot(int index);

    @Inject(method = "onSlotClick", at = @At("HEAD"), cancellable = true)
    private void abyssal$protectHeartFromMenuClicks(int slotIndex, int button,
                                                    SlotActionType actionType, PlayerEntity player,
                                                    CallbackInfo ci) {
        ItemStack cursor = getCursorStack();

        // Do not allow throwing a Heart from the cursor or by pressing Q over its slot.
        if (slotIndex == ScreenHandler.EMPTY_SPACE_SLOT_INDEX && HeartOfTheAbyssItem.isHeart(cursor)) {
            ci.cancel();
            return;
        }

        if (slotIndex < 0 || slotIndex >= slots.size()) {
            return;
        }

        Slot slot = getSlot(slotIndex);
        if ((actionType == SlotActionType.THROW || actionType == SlotActionType.CLONE)
                && HeartOfTheAbyssItem.isHeart(slot.getStack())) {
            ci.cancel();
            return;
        }

        if (HeartOfTheAbyssItem.isHeart(cursor) && !(slot.inventory instanceof PlayerInventory)) {
            ci.cancel();
        }
    }
}
