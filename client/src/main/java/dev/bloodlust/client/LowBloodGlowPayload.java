package dev.bloodlust.client;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public record LowBloodGlowPayload(Set<UUID> glowingPlayers) implements CustomPayload {

    public static final Id<LowBloodGlowPayload> ID = new Id<>(Identifier.of("bloodlust", "low_blood_glow"));

    public static final PacketCodec<RegistryByteBuf, LowBloodGlowPayload> CODEC = PacketCodec.of(
            (payload, buf) -> {
                buf.writeInt(payload.glowingPlayers().size());
                for (UUID uuid : payload.glowingPlayers()) {
                    buf.writeUuid(uuid);
                }
            },
            buf -> {
                int size = buf.readInt();
                Set<UUID> players = new HashSet<>();
                for (int i = 0; i < size; i++) {
                    players.add(buf.readUuid());
                }
                return new LowBloodGlowPayload(players);
            }
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
