package com.myhunterxh.nameless;

import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.Predicate;

/** Los títulos: se ven junto al nombre y en la Tarjeta. Unos se compran con ceniza; los buenos solo se ganan. */
public enum Honor {
    /** Estos dos los deja un renacer ({@code prestige/Keepsake}). */
    VOLVIO(0xFFB08A, 0),
    CINCO_VIDAS(0x8CF0C8, 0),
    /** Cumplir el voto del tercer acto ({@code expedition/Vow}). */
    PALABRA(0xF2C84B, 0),
    /** Qué se hizo con la cuenta de Beyra ({@code expedition/Tally}). */
    CUENTA(0xFFC36B, 0),
    APAGO_LA_LUZ(0x9C93B8, 0),
    QUIEN_VUELVE(0x8FE6A0, 0),

    CAMINANTE(0xB8B0A4, 100),
    CENICIENTO(0xD8D2C8, 250),
    SIN_MAPA(0x8FC7E0, 400),
    CASI_NADIE(0x9A8FB8, 700),

    HONDO(0x5FE0E8, s -> s.best() >= 10),
    SIN_ORILLA(0x3C9CFF, s -> s.best() >= 25),
    NO_VOLVIO(0x7A5CFF, s -> s.best() >= 50),
    AGUJA(0xB95AFF, s -> s.anchors().size() >= 5),
    ZURCIDO(0xE07AFF, s -> s.anchors().size() >= 20),
    CIEN(0xFF7A3C, s -> s.streak() >= 100),
    EN_LA_FILA(0xC98A56, s -> s.medal(Row.Mode.LINE) >= Row.BRONZE),
    CON_PRISA(0xFFD23C, s -> s.medal(Row.Mode.LINE) >= Row.GOLD),
    MANO_VACIA(0x8C7BA8, s -> s.medal(Row.Mode.LINE) >= Row.BLACK),
    DEL_REVES(0x6FE0CF, s -> s.medal(Row.Mode.TWISTED) >= Row.BRONZE),
    NO_SE_ACABA(0xFF4FA0, s -> s.record(Row.Mode.ENDLESS) >= 14),
    SIN_FINAL(0xFF3A28, s -> s.record(Row.Mode.ENDLESS) >= 28);

    public final String id = "honor_" + name().toLowerCase(Locale.ROOT);
    public final int color;
    /** Lo que cuesta; 0 si hay que ganárselo. */
    public final int price;
    private final Predicate<NamelessState> earned;

    Honor(int color, int price) {
        this.color = color;
        this.price = price;
        this.earned = s -> false;
    }

    Honor(int color, Predicate<NamelessState> earned) {
        this.color = color;
        this.price = 0;
        this.earned = earned;
    }

    boolean isEarned(NamelessState state) { return earned.test(state); }

    public Component label() { return Component.translatable("nameless.myhunterxh." + id).withColor(color); }
    /** Qué hay que hacer para ganarlo. */
    public Component how() { return Component.translatable("nameless.myhunterxh." + id + ".how"); }

    public static Honor byId(String id) {
        if (id.isEmpty()) return null;
        for (Honor h : values()) if (h.id.equals(id)) return h;
        return null;
    }
}
