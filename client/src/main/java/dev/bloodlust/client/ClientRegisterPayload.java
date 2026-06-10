package dev.bloodlust.client;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ClientRegisterPayload() implements CustomPayload {

    public static final Id<ClientRegisterPayload> ID = new Id<>(Identifier.of("bloodlust", "client_register"));

    public static final PacketCodec<RegistryByteBuf, ClientRegisterPayload> CODEC = PacketCodec.of(
            (payload, buf) -> {},
            buf -> new ClientRegisterPayload()
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
