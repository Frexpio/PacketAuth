package ru.niksne.packetauth.payload;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record TokenPayload(String token) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<TokenPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.parse("packetauth:token"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TokenPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, TokenPayload::token,
            TokenPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
