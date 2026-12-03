package com.azoolotl.abyssal.client;

import com.azoolotl.abyssal.AbyssalJuggernaut;
import com.azoolotl.abyssal.network.AbilityRequestPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AbyssalJuggernautClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("abyssal_juggernaut/client");
    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(
            Identifier.of(AbyssalJuggernaut.MOD_ID, "abilities")
    );

    private static KeyBinding fissureKey;
    private static KeyBinding novaKey;

    @Override
    public void onInitializeClient() {
        fissureKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.abyssal_juggernaut.cataclysmic_fissure",
                InputUtil.Type.KEYSYM,
                InputUtil.GLFW_KEY_R,
                CATEGORY
        ));
        novaKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.abyssal_juggernaut.abyssal_nova",
                InputUtil.Type.KEYSYM,
                InputUtil.GLFW_KEY_G,
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) return;
            while (fissureKey.wasPressed()) {
                ClientPlayNetworking.send(new AbilityRequestPayload(AbilityRequestPayload.CATACLYSMIC_FISSURE));
            }
            while (novaKey.wasPressed()) {
                ClientPlayNetworking.send(new AbilityRequestPayload(AbilityRequestPayload.ABYSSAL_NOVA));
            }
        });

        LOGGER.info("Abyssal Juggernaut ability keybindings registered (R / G).");
    }
}
