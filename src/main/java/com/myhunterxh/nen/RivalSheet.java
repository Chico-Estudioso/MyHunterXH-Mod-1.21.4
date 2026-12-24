package com.myhunterxh.nen;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;

/**
 * Lo que el jugador sabe de un rival: su hexágono, su vida y cómo saldría la pelea. Lo calcula siempre el servidor
 * ({@link com.myhunterxh.nen.system.RivalSheets}); el cliente solo lo dibuja.
 *
 * @param entity    id de la entidad (sin el prefijo del mod), para dibujarlo en 3D
 * @param values    los seis atributos en el orden de {@link HunterAttribute}; -1 = no lo lees («?»)
 * @param health    vida actual, o -1 si no la lees
 * @param worst     atributo (índice) en el que más te gana de los que lees, o -1 si no te gana en ninguno
 */
public record RivalSheet(String entity, Component name, NenType type, int[] values, float health, float maxHealth,
                         Verdict verdict, int worst) {

    /** Valor de un atributo que no cabe en la ficha: el dibujo se sale de la rejilla. */
    public static final int BEYOND = 125;

    /** Cómo saldría la pelea, de mejor a peor para el jugador. */
    public enum Verdict {
        PAN_COMIDO("pan_comido", 0xFF78DC8C),
        FAVORABLE("favorable", 0xFFB5E05A),
        RENIDO("renido", 0xFFFFD23C),
        PELIGROSO("peligroso", 0xFFFF9A3C),
        HUYE("huye", 0xFFFF4650);

        private final String id;
        private final int color;

        Verdict(String id, int color) {
            this.id = id;
            this.color = color;
        }

        public String key() { return "verdict.myhunterxh." + id; }
        public int getColor() { return color; }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RivalSheet> CODEC =
            StreamCodec.of(RivalSheet::write, RivalSheet::read);

    private static void write(RegistryFriendlyByteBuf buf, RivalSheet s) {
        buf.writeUtf(s.entity);
        ComponentSerialization.STREAM_CODEC.encode(buf, s.name);
        buf.writeVarInt(s.type == null ? -1 : s.type.ordinal());
        for (int v : s.values) buf.writeByte(v);
        buf.writeFloat(s.health);
        buf.writeFloat(s.maxHealth);
        buf.writeEnum(s.verdict);
        buf.writeByte(s.worst);
    }

    private static RivalSheet read(RegistryFriendlyByteBuf buf) {
        String entity = buf.readUtf();
        Component name = ComponentSerialization.STREAM_CODEC.decode(buf);
        int t = buf.readVarInt();
        int[] values = new int[HunterAttribute.COUNT];
        for (int i = 0; i < values.length; i++) values[i] = buf.readByte();
        return new RivalSheet(entity, name, t >= 0 && t < NenType.values().length ? NenType.values()[t] : null, values,
                buf.readFloat(), buf.readFloat(), buf.readEnum(Verdict.class), buf.readByte());
    }
}
