package dev.bloodlust.client;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record BloodMoonRequestPayload() implements CustomPayload {

    public static final Id<BloodMoonRequestPayload> ID = new Id<>(Identifier.of("bloodlust", "bloodmoon_request"));

    public static final PacketCodec<RegistryByteBuf, BloodMoonRequestPayload> CODEC = PacketCodec.of(
            (payload, buf) -> {},
            buf -> new BloodMoonRequestPayload()
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
