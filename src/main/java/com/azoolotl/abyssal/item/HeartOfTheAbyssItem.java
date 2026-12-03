package com.azoolotl.abyssal.item;

import com.azoolotl.abyssal.util.HeartState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;

public final class HeartOfTheAbyssItem extends Item {
    public static final String TOKEN_KEY = "abyssal_juggernaut_token";

    public HeartOfTheAbyssItem(Settings settings) {
        super(settings);
    }

    public static boolean isHeart(ItemStack stack) {
        return !stack.isEmpty() && stack.isOf(ModItems.HEART_OF_THE_ABYSS);
    }

    /** Creates the only stack accepted by the server's artifact-integrity checks. */
    public static ItemStack createCanonicalStack(MinecraftServer server) {
        ItemStack stack = new ItemStack(ModItems.HEART_OF_THE_ABYSS);
        HeartState state = HeartState.get(server);
        NbtCompound tag = new NbtCompound();
        tag.putString(TOKEN_KEY, state.getToken());
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(tag));
        return stack;
    }

    public static boolean isCanonical(ItemStack stack, HeartState state) {
        if (!isHeart(stack)) {
            return false;
        }

        NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (customData == null) {
            return false;
        }

        return state.getToken().equals(customData.copyNbt().getString(TOKEN_KEY, ""));
    }
}
