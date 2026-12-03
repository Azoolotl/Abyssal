package com.azoolotl.abyssal.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.UUID;

/** World-persistent identity for the single legitimate Heart item. */
public final class HeartState extends PersistentState {
    private static final Codec<HeartState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("token").forGetter(state -> state.token),
            Codec.BOOL.optionalFieldOf("ever_spawned", false).forGetter(state -> state.everSpawned)
    ).apply(instance, HeartState::new));

    private static final PersistentStateType<HeartState> TYPE = new PersistentStateType<>(
            "abyssal_juggernaut_heart",
            HeartState::new,
            CODEC,
            DataFixTypes.LEVEL
    );

    private String token;
    private boolean everSpawned;

    public HeartState() {
        this(UUID.randomUUID().toString(), false);
        markDirty();
    }

    private HeartState(String token, boolean everSpawned) {
        this.token = token;
        this.everSpawned = everSpawned;
    }

    public static HeartState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE);
    }

    public String getToken() {
        return token;
    }

    public boolean hasEverSpawned() {
        return everSpawned;
    }

    public void markSpawned() {
        if (!everSpawned) {
            everSpawned = true;
            markDirty();
        }
    }

    /**
     * Invalidates every previously issued Heart token and makes the unique
     * artifact available to /juggernaut spawn again.
     */
    public void resetArtifact() {
        token = UUID.randomUUID().toString();
        everSpawned = false;
        markDirty();
    }
}
