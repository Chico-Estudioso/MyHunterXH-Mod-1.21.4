package com.myhunterxh.nameless;

import net.minecraft.network.chat.Component;

/** Lo que se elige entre un combate y otro de la Fila. Dura lo que dure la Fila. Lo que hace cada uno está en {@link Row}. */
public enum Favor {
    /** Entre combates te curas entero. */
    CALMA("calma", 1, 0x8FE6A0),
    /** Tus golpes hacen más daño al jefe. */
    BRASAS("brasas", 3, 0xFF8040),
    /** Recibes menos daño. */
    CORAZA("coraza", 3, 0x9FB4D8),
    /** Una vez en toda la Fila, un golpe mortal te deja con parte de la vida. */
    ALIENTO("aliento", 2, 0xFFE9A8),
    /** Las recargas de tus Hatsus corren más. */
    PRISA("prisa", 3, 0x6FE0CF),
    /** El aura vuelve sola, también en Ren. */
    MANANTIAL("manantial", 3, 0x3CB8FF),
    /** Al acertarle al jefe recuperas vida. */
    SED("sed", 2, 0xE0263C),
    /** Al esquivar a tiempo recuperas aura y vida. */
    QUIEBRO("quiebro", 2, 0xF2EAD0),
    /** El jefe empieza ya tocado. */
    GRIETA("grieta", 2, 0xB95AFF),
    /** Una carta más en cada combate. */
    BARAJA("baraja", 2, 0xFFD23C);

    public final String id;
    /** Cuántas veces se puede coger. */
    public final int most;
    public final int color;

    Favor(String id, int most, int color) {
        this.id = id;
        this.most = most;
        this.color = color;
    }

    public Component label() { return Component.translatable("nameless.myhunterxh.favor." + id); }
    public Component text() { return Component.translatable("nameless.myhunterxh.favor." + id + ".text"); }

    public static Favor byId(String id) {
        for (Favor f : values()) if (f.id.equals(id)) return f;
        return null;
    }
}
