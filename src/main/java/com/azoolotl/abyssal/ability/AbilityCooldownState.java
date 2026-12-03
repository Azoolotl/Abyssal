package com.azoolotl.abyssal.ability;

import com.mojang.serialization.Codec;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Stores cooldown end-times against the world's persistent game time. */
public final class AbilityCooldownState extends PersistentState {
    private static final Codec<AbilityCooldownState> CODEC = Codec.unboundedMap(Codec.STRING, Codec.LONG)
            .xmap(AbilityCooldownState::new, state -> state.readyAt);

    private static final PersistentStateType<AbilityCooldownState> TYPE = new PersistentStateType<>(
            "abyssal_juggernaut_ability_cooldowns",
            AbilityCooldownState::new,
            CODEC,
            DataFixTypes.LEVEL
    );

    private final Map<String, Long> readyAt;

    public AbilityCooldownState() {
        this(new HashMap<>());
    }

    private AbilityCooldownState(Map<String, Long> readyAt) {
        this.readyAt = new HashMap<>(readyAt);
    }

    public static AbilityCooldownState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE);
    }

    public long getReadyAt(UUID playerId, String ability) {
        return readyAt.getOrDefault(key(playerId, ability), 0L);
    }

    public void setReadyAt(UUID playerId, String ability, long gameTime) {
        readyAt.put(key(playerId, ability), gameTime);
        markDirty();
    }

    private static String key(UUID playerId, String ability) {
        return playerId + ":" + ability;
    }
}
