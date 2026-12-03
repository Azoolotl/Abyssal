package com.azoolotl.abyssal;

import com.azoolotl.abyssal.ability.AbilityManager;
import com.azoolotl.abyssal.command.JuggernautCommands;
import com.azoolotl.abyssal.event.DeathTransferManager;
import com.azoolotl.abyssal.item.ModItems;
import com.azoolotl.abyssal.network.AbilityNetworking;
import com.azoolotl.abyssal.util.HeartIntegrity;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AbyssalJuggernaut implements ModInitializer {
    public static final String MOD_ID = "abyssal_juggernaut";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModItems.initialize();
        HeartIntegrity.initialize();
        DeathTransferManager.initialize();
        JuggernautCommands.initialize();
        AbilityNetworking.initialize();
        AbilityManager.initialize();
        LOGGER.info("The Heart of the Abyss has awakened. Abilities are online.");
    }
}
