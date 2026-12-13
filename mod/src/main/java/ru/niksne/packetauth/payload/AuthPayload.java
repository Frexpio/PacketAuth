package ru.niksne.packetauth.payload;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record AuthPayload(String token) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AuthPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.parse("packetauth:auth"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AuthPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, AuthPayload::token,
            AuthPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
