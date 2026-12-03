package com.azoolotl.abyssal.network;

import com.azoolotl.abyssal.AbyssalJuggernaut;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** C2S request. The client sends only an ability ID; all gameplay values are server-derived. */
public final class AbilityRequestPayload implements CustomPayload {
    public static final int CATACLYSMIC_FISSURE = 0;
    public static final int ABYSSAL_NOVA = 1;

    public static final Id<AbilityRequestPayload> ID = new Id<>(
            Identifier.of(AbyssalJuggernaut.MOD_ID, "ability_request")
    );

    public static final PacketCodec<RegistryByteBuf, AbilityRequestPayload> CODEC =
            PacketCodec.of(AbilityRequestPayload::write, AbilityRequestPayload::new);

    private final int abilityId;

    public AbilityRequestPayload(int abilityId) {
        this.abilityId = abilityId;
    }

    private AbilityRequestPayload(RegistryByteBuf buf) {
        this(buf.readVarInt());
    }

    public int abilityId() {
        return abilityId;
    }

    private void write(RegistryByteBuf buf) {
        buf.writeVarInt(abilityId);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
