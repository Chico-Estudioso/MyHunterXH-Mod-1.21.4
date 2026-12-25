package com.myhunterxh.nameless;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Los colores de aura. Los hay que se compran con ceniza, que piden además haber vencido a un jefe en la Fila, y los que no se compran (precio 0): los de cada renacer y los de aguantar a una Calamidad despierta. */
public enum Tint {
    RESCOLDO(0xE0563A, 0, ""),
    AURORA(0x8CF0C8, 0, ""),

    BRION(0xD8432F, 0, ""),
    HELLBELL(0xE4DCC2, 0, ""),
    AI(0x2FA06E, 0, ""),
    PAP(0xA06CD0, 0, ""),
    ZOBAE(0xF4FAFF, 0, ""),
    TIZNE(0xD9A441, 0, ""),
    NUMA(0x2F9FC8, 0, ""),
    NANA(0xC2607A, 0, ""),

    CENIZA(0xB8B0A4, 150, ""),
    HUESO(0xF2EAD0, 250, ""),
    BRASA(0xFF8A2A, 300, ""),
    ABISMO(0x1FB8A6, 350, ""),
    ANIL(0x4B3AAC, 450, ""),
    ALBA(0xFFE9A8, 600, ""),
    SIN_LUZ(0x241C30, 900, ""),

    AGUJAS(0x2FA07A, 250, "illumi"),
    CHICLE(0xFF4FA0, 250, "hisoka"),
    BALON(0x9ACB3A, 250, "razor"),
    ESCAMAS(0xE8D94A, 250, "pouf"),
    COBRE(0xC8692A, 250, "uvogin"),
    MARIONETA(0x9FB8FF, 250, "neferpitou"),
    REY(0x5FBF6A, 400, "meruem");

    public final String id = "tint_" + name().toLowerCase(Locale.ROOT);
    public final int color, price;
    /** El jefe al que hay que haber vencido en la Fila, o "". */
    public final String boss;

    Tint(int color, int price, String boss) {
        this.color = color;
        this.price = price;
        this.boss = boss;
    }

    public Component label() { return Component.translatable("nameless.myhunterxh." + id); }

    public static Tint byId(String id) {
        if (id.isEmpty()) return null;
        for (Tint t : values()) if (t.id.equals(id)) return t;
        return null;
    }
}
