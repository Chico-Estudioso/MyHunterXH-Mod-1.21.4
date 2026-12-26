package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.speech.ClientSpeech;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: lo que hay en los mensajes del Teléfono, justo antes de abrirlo. */
public record SpeechLogPacket(CompoundTag log) implements CustomPacketPayload {

    public static final Type<SpeechLogPacket> TYPE = new Type<>(MyHunterXH.id("speech_log"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpeechLogPacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeNbt(p.log), buf -> new SpeechLogPacket(buf.readNbt()));

    public static void handleClient(SpeechLogPacket payload, IPayloadContext context) { context.enqueueWork(() -> ClientSpeech.log().load(payload.log)); }

    @Override
    public Type<SpeechLogPacket> type() { return TYPE; }
}
