package com.azoolotl.abyssal.item;

import com.azoolotl.abyssal.AbyssalJuggernaut;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.Rarity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ModItems {
    public static final RegistryKey<Item> HEART_OF_THE_ABYSS_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(AbyssalJuggernaut.MOD_ID, "heart_of_the_abyss")
    );

    public static final HeartOfTheAbyssItem HEART_OF_THE_ABYSS = Registry.register(
            Registries.ITEM,
            HEART_OF_THE_ABYSS_KEY.getValue(),
            new HeartOfTheAbyssItem(
                    new Item.Settings()
                            .registryKey(HEART_OF_THE_ABYSS_KEY)
                            .maxCount(1)
                            .fireproof()
                            .rarity(Rarity.EPIC)
                            .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
            )
    );

    private ModItems() {}

    public static void initialize() {
        AbyssalJuggernaut.LOGGER.info("Registered Heart of the Abyss.");
    }
}
