package com.azoolotl.abyssal.network;

import com.azoolotl.abyssal.ability.AbilityManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class AbilityNetworking {
    private AbilityNetworking() {}

    public static void initialize() {
        PayloadTypeRegistry.playC2S().register(
                AbilityRequestPayload.ID,
                AbilityRequestPayload.CODEC
        );

        // Fabric invokes play payload receivers on the logical server thread.
        // Only the ability ID crosses the network; all state is resolved server-side.
        ServerPlayNetworking.registerGlobalReceiver(AbilityRequestPayload.ID,
                (payload, context) -> AbilityManager.request(context.player(), payload.abilityId()));
    }
}
