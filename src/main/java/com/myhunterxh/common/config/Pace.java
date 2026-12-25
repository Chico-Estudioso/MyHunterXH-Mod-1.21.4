package com.myhunterxh.common.config;

import net.minecraft.network.chat.Component;

/** A qué ritmo se juega: cuánta experiencia da todo y cuánto piden las pruebas de estrella. Uno para todo el mundo. */
public enum Pace {
    LENTO(0.7, 1.5), NORMAL(1.0, 1.0), RAPIDO(1.6, 0.5);

    /** Multiplica la experiencia de Cazador. */
    public final double xp;
    /** Multiplica lo que piden las pruebas de estrella. */
    public final double trials;

    Pace(double xp, double trials) {
        this.xp = xp;
        this.trials = trials;
    }

    public static Pace current() { return NenConfig.COMMON.pace.get(); }

    public static Pace of(int ordinal) { return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : NORMAL; }

    /** Lo que se pide a este ritmo, partiendo de lo normal. Nunca menos de uno. */
    public int ask(int normal) { return Math.max(1, (int) Math.round(normal * trials)); }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    public Component label() { return Component.translatable("pace.myhunterxh." + id()); }
}
