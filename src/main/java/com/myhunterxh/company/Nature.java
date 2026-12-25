package com.myhunterxh.company;

import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.Random;

/** La forma de ser de cada uno: lo fácil que es convencerle y en qué destaca o flojea. */
public enum Nature {
    AFABLE(1.2, 0, 0),
    BROMISTA(1.1, 2, -2),
    RESERVADO(0.9, 5, -3),
    CASCARRABIAS(0.85, 1, -5),
    OSADO(1.1, 0, -4),
    TENAZ(1.0, 3, -2);

    public final String id = name().toLowerCase(Locale.ROOT);
    /** Por cuánto se multiplica lo que le convence algo. */
    public final double ears;
    /** Atributo que se le da bien (posición en el hexágono) y cuánto pierde en el opuesto. */
    final int gift, flaw;

    Nature(double ears, int gift, int flaw) {
        this.ears = ears;
        this.gift = gift;
        this.flaw = flaw;
    }

    public Component label() { return Component.translatable("clan.myhunterxh.nature." + id); }

    public static Nature of(long seed) { return values()[new Random(seed ^ 0x5EED_F00DL).nextInt(values().length)]; }
}
