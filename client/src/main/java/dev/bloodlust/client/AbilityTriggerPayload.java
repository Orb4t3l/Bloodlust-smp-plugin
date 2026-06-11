package dev.bloodlust.client;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record AbilityTriggerPayload(byte abilityType) implements CustomPayload {

    public static final byte BLADE_ABILITY = 0;
    public static final byte CLOAK_ABILITY = 1;
    public static final byte SCYTHE_ABILITY = 2;
    public static final byte SCEPTER_ABILITY = 3;

    public static final Id<AbilityTriggerPayload> ID = new Id<>(Identifier.of("bloodlust", "ability_trigger"));

    public static final PacketCodec<RegistryByteBuf, AbilityTriggerPayload> CODEC = PacketCodec.of(
            (payload, buf) -> buf.writeByte(payload.abilityType()),
            buf -> new AbilityTriggerPayload(buf.readByte())
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
