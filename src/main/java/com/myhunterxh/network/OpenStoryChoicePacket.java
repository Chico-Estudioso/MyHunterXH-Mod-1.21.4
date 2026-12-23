package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/** Servidor -> cliente: abre una pregunta de la historia, con quien habla en 3D. */
public record OpenStoryChoicePacket(int ticket, String entity, String speaker, String text,
                                    List<Component> labels, List<Component> details) implements CustomPacketPayload {

    public static final Type<OpenStoryChoicePacket> TYPE = new Type<>(MyHunterXH.id("open_story_choice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenStoryChoicePacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.ticket);
                buf.writeUtf(p.entity);
                buf.writeUtf(p.speaker);
                buf.writeUtf(p.text);
                write(buf, p.labels);
                write(buf, p.details);
            },
            buf -> new OpenStoryChoicePacket(buf.readVarInt(), buf.readUtf(), buf.readUtf(), buf.readUtf(),
                    read(buf), read(buf)));

    private static void write(RegistryFriendlyByteBuf buf, List<Component> list) {
        buf.writeVarInt(list.size());
        for (Component c : list) ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, c);
    }

    private static List<Component> read(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<Component> list = new ArrayList<>();
        for (int i = 0; i < size; i++) list.add(ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf));
        return list;
    }

    public static void handleClient(OpenStoryChoicePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.openStoryChoice(payload));
    }

    @Override
    public Type<OpenStoryChoicePacket> type() { return TYPE; }
}
