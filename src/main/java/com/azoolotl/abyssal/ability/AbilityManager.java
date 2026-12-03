package com.azoolotl.abyssal.ability;

import com.azoolotl.abyssal.network.AbilityRequestPayload;
import com.azoolotl.abyssal.util.JuggernautUtil;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Validates ability requests, persists cooldowns, and coordinates the two ability modules. */
public final class AbilityManager {
    private static final String FISSURE = "fissure";
    private static final String NOVA = "nova";
    private static final long FISSURE_COOLDOWN = 18L * 20L;
    private static final long NOVA_COOLDOWN = 25L * 20L;

    private static final Map<UUID, CooldownHudState> HUD_STATES = new HashMap<>();
    private static final Map<UUID, Long> LAST_REQUEST_TICK = new HashMap<>();

    private AbilityManager() {}

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(AbilityManager::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onDisconnect(handler.getPlayer()));
    }

    public static void request(ServerPlayerEntity player, int abilityId) {
        if (player == null || !player.isAlive() || player.isSpectator()) return;
        if (abilityId != AbilityRequestPayload.CATACLYSMIC_FISSURE
                && abilityId != AbilityRequestPayload.ABYSSAL_NOVA) return;

        if (!JuggernautUtil.hasHeart(player)) {
            player.sendMessage(Text.literal("The Heart of the Abyss rejects you."), true);
            return;
        }

        UUID playerId = player.getUuid();
        if (TectonicSlam.isCasting(playerId) || OverdriveSurge.isCasting(playerId)) {
            player.sendMessage(Text.literal("You are already channeling an ability."), true);
            return;
        }

        ServerWorld playerWorld = (ServerWorld) player.getEntityWorld();
        MinecraftServer server = playerWorld.getServer();
        if (server == null) return;

        long now = server.getOverworld().getTime();
        long lastRequest = LAST_REQUEST_TICK.getOrDefault(playerId, Long.MIN_VALUE / 2L);
        if (now - lastRequest < 4L) return;
        LAST_REQUEST_TICK.put(playerId, now);

        AbilityCooldownState cooldowns = AbilityCooldownState.get(server);
        boolean fissure = abilityId == AbilityRequestPayload.CATACLYSMIC_FISSURE;
        String key = fissure ? FISSURE : NOVA;
        long readyAt = cooldowns.getReadyAt(playerId, key);
        if (readyAt > now) {
            long seconds = Math.max(1L, (readyAt - now + 19L) / 20L);
            player.sendMessage(Text.literal((fissure ? "Cataclysmic Fissure" : "Abyssal Nova")
                    + " recharging: " + seconds + "s"), true);
            return;
        }

        if (fissure) {
            cooldowns.setReadyAt(playerId, FISSURE, now + FISSURE_COOLDOWN);
            TectonicSlam.begin(player);
        } else {
            cooldowns.setReadyAt(playerId, NOVA, now + NOVA_COOLDOWN);
            OverdriveSurge.begin(player);
        }
        HUD_STATES.computeIfAbsent(playerId, ignored -> new CooldownHudState()).markActive(abilityId);
    }

    private static void tick(MinecraftServer server) {
        long now = server.getOverworld().getTime();
        AbilityCooldownState cooldowns = AbilityCooldownState.get(server);

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID id = player.getUuid();
            if (!player.isAlive() || !JuggernautUtil.hasHeart(player)) {
                cancelCasts(player);
                HUD_STATES.remove(id);
                continue;
            }

            TectonicSlam.tick(player);
            OverdriveSurge.tick(player);
            updateCooldownHud(player, cooldowns, now);
        }

        // Cooldowns are persistent; only transient cast and display state is discarded on logout.
        Set<UUID> online = new HashSet<>();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            online.add(player.getUuid());
        }
        HUD_STATES.keySet().removeIf(id -> !online.contains(id));
        LAST_REQUEST_TICK.keySet().removeIf(id -> !online.contains(id));
    }

    private static void cancelCasts(ServerPlayerEntity player) {
        TectonicSlam.cancel(player);
        OverdriveSurge.cancel(player);
    }

    private static void onDisconnect(ServerPlayerEntity player) {
        cancelCasts(player);
        HUD_STATES.remove(player.getUuid());
        LAST_REQUEST_TICK.remove(player.getUuid());
    }

    private static void updateCooldownHud(ServerPlayerEntity player,
                                          AbilityCooldownState cooldowns, long now) {
        UUID id = player.getUuid();
        CooldownHudState hud = HUD_STATES.computeIfAbsent(id, ignored -> new CooldownHudState());
        long fissureEnd = cooldowns.getReadyAt(id, FISSURE);
        long novaEnd = cooldowns.getReadyAt(id, NOVA);
        boolean fissureActive = fissureEnd > now;
        boolean novaActive = novaEnd > now;

        if (now % 20L == 0L && (fissureActive || novaActive)) {
            String fissureText = fissureActive ? seconds(fissureEnd - now) + "s" : "READY";
            String novaText = novaActive ? seconds(novaEnd - now) + "s" : "READY";
            player.sendMessage(Text.literal("§5Fissure §f" + fissureText + " §8| §dNova §f" + novaText), true);
        }

        if (hud.fissureWasActive && !fissureActive) {
            player.sendMessage(Text.literal("§5Cataclysmic Fissure READY"), true);
        }
        if (hud.novaWasActive && !novaActive) {
            player.sendMessage(Text.literal("§dAbyssal Nova READY"), true);
        }
        hud.fissureWasActive = fissureActive;
        hud.novaWasActive = novaActive;
    }

    private static long seconds(long ticks) {
        return Math.max(1L, (ticks + 19L) / 20L);
    }

    private static final class CooldownHudState {
        private boolean fissureWasActive;
        private boolean novaWasActive;

        private void markActive(int abilityId) {
            if (abilityId == AbilityRequestPayload.CATACLYSMIC_FISSURE) fissureWasActive = true;
            if (abilityId == AbilityRequestPayload.ABYSSAL_NOVA) novaWasActive = true;
        }
    }
}
