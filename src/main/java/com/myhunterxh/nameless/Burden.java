package com.myhunterxh.nameless;

import net.minecraft.network.chat.Component;

/** Las siete cargas de la Fila torcida, una por combate y sin repetir. Lo que hace cada una está en {@link Row}. */
public enum Burden {
    SIN_CARTAS("sin_cartas"),
    SIN_KEN("sin_ken"),
    MEDIA_AURA("media_aura"),
    JEFE_VELOZ("jefe_veloz"),
    JEFE_DURO("jefe_duro"),
    SIN_CURA("sin_cura"),
    FRAGIL("fragil");

    public final String id;

    Burden(String id) { this.id = id; }

    public Component label() { return Component.translatable("nameless.myhunterxh.burden." + id); }
    public Component text() { return Component.translatable("nameless.myhunterxh.burden." + id + ".text"); }

    public static Burden byId(String id) {
        for (Burden b : values()) if (b.id.equals(id)) return b;
        return null;
    }
}
