package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.speech.ClientSpeech;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: alguien de la historia te dice algo ({@code story/Speech}).
 *
 * @param kind qué es ({@code Speaker.Kind}, por su orden)
 * @param call habla por el Teléfono
 * @param ring acaba de llamar: antes suena
 * @param line la línea entera, con el nombre delante
 */
public record SpeechPacket(String name, int color, String face, int kind, boolean call, boolean ring, Component line) implements CustomPacketPayload {

    public static final Type<SpeechPacket> TYPE = new Type<>(MyHunterXH.id("speech"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpeechPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.name);
                buf.writeInt(p.color);
                buf.writeUtf(p.face);
                buf.writeVarInt(p.kind);
                buf.writeBoolean(p.call);
                buf.writeBoolean(p.ring);
                ComponentSerialization.STREAM_CODEC.encode(buf, p.line);
            },
            buf -> new SpeechPacket(buf.readUtf(), buf.readInt(), buf.readUtf(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(),
                    ComponentSerialization.STREAM_CODEC.decode(buf)));

    public static void handleClient(SpeechPacket payload, IPayloadContext context) { context.enqueueWork(() -> ClientSpeech.receive(payload)); }

    @Override
    public Type<SpeechPacket> type() { return TYPE; }
}
