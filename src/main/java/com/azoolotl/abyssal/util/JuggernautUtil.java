package com.azoolotl.abyssal.util;

import com.azoolotl.abyssal.item.HeartOfTheAbyssItem;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;

/** Shared, side-safe checks for the Heart holder and their equipment. */
public final class JuggernautUtil {
    private JuggernautUtil() {}

    /**
     * True only for the canonical Heart on the logical server. On the client,
     * the item identity is sufficient for immediate visual/input feedback;
     * the server revalidates every gameplay action.
     */
    public static boolean hasHeart(PlayerEntity player) {
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            if (isAuthorizedHeart(player, player.getInventory().getStack(slot))) {
                return true;
            }
        }

        ItemStack cursor = player.currentScreenHandler.getCursorStack();
        return isAuthorizedHeart(player, cursor);
    }

    private static boolean isAuthorizedHeart(PlayerEntity player, ItemStack stack) {
        if (!HeartOfTheAbyssItem.isHeart(stack)) {
            return false;
        }

        if (player.getWorld() instanceof ServerWorld serverWorld) {
            return HeartOfTheAbyssItem.isCanonical(stack, HeartState.get(serverWorld.getServer()));
        }

        return true;
    }

    public static boolean hasFullArmorSet(PlayerEntity player) {
        return isArmor(player.getEquippedStack(EquipmentSlot.HEAD))
                && isArmor(player.getEquippedStack(EquipmentSlot.CHEST))
                && isArmor(player.getEquippedStack(EquipmentSlot.LEGS))
                && isArmor(player.getEquippedStack(EquipmentSlot.FEET));
    }

    private static boolean isArmor(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ArmorItem;
    }
}
