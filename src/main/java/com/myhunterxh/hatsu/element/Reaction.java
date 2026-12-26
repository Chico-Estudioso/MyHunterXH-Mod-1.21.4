package com.myhunterxh.hatsu.element;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Lo que pasa cuando a quien lleva un elemento encima le llega otro. Qué hace cada una está en {@link Elements}. */
public enum Reaction {
    /** El rayo salta a todos los que haya cerca. */
    DESCARGA(Element.AGUA, Element.RAYO, 0xFFE24A),
    /** Se queda dentro de un bloque de hielo. */
    TEMPANO(Element.AGUA, Element.HIELO, 0x9FE8FF),
    /** Una nube que ciega. */
    VAPOR(Element.FUEGO, Element.AGUA, 0xE6EEF2),
    /** El fuego pasa a los de al lado. */
    LLAMARADA(Element.FUEGO, Element.VIENTO, 0xFF8A2A),
    /** El hielo se rompe de un golpe. */
    QUIEBRA(Element.HIELO, Element.GOLPE, 0xC8F4FF),
    /** El veneno prende y revienta. */
    ESTALLIDO(Element.VENENO, Element.FUEGO, 0xC8E23A),
    /** El veneno se lo lleva el viento a los de al lado. */
    CONTAGIO(Element.VENENO, Element.VIENTO, 0x8BD12E);

    public final String id = name().toLowerCase(Locale.ROOT);
    /** Lo que hay que llevar encima. */
    public final Element on;
    /** Lo que tiene que llegar. Si también se queda, vale al revés. */
    public final Element by;
    public final int color;

    Reaction(Element on, Element by, int color) {
        this.on = on;
        this.by = by;
        this.color = color;
    }

    public Component title() { return Component.translatable("reaction.myhunterxh." + id); }
    public Component desc() { return Component.translatable("reaction.myhunterxh." + id + ".desc"); }

    /** La que sale de esos dos, dé igual cuál estaba antes, o null. El hielo con fuego también es vapor. */
    public static @Nullable Reaction of(Element a, Element b) {
        if (a == b) return null;
        for (Reaction r : values()) if (r.on == a && r.by == b || r.on == b && r.by == a) return r;
        return a == Element.HIELO && b == Element.FUEGO || a == Element.FUEGO && b == Element.HIELO ? VAPOR : null;
    }
}
