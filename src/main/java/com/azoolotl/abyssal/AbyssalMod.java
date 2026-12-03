package com.azoolotl.abyssal;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AbyssalMod implements ModInitializer {
    public static final String MOD_ID = "abyssal";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Abyssal is initializing...");
    }
}
