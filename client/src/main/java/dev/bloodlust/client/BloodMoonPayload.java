package dev.bloodlust.client;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record BloodMoonPayload(boolean active) implements CustomPayload {

    public static final Id<BloodMoonPayload> ID = new Id<>(Identifier.of("bloodlust", "bloodmoon"));

    public static final PacketCodec<RegistryByteBuf, BloodMoonPayload> CODEC = PacketCodec.of(
            (payload, buf) -> buf.writeBoolean(payload.active()),
            buf -> new BloodMoonPayload(buf.readBoolean())
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
