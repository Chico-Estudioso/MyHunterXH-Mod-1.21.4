package com.myhunterxh.company;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Lo que puede pedir quien busca sitio. Se ve en su ficha si el clan ya lo tiene y, si no, cómo conseguirlo. */
public enum Topic {
    CASA, TRABAJO, SEGURIDAD, DINERO, COMPANIA, AVENTURA;

    /** Gente con la que ya no se cena a solas. */
    static final int CROWD = 4;

    public final String id = name().toLowerCase(Locale.ROOT);

    public Component label() { return Component.translatable("clan.myhunterxh.topic." + id); }

    /** Cómo lo dice quien lo busca. */
    public Component hint() { return Component.translatable("clan.myhunterxh.topic." + id + ".hint"); }

    /** Qué hay que hacer para tenerlo. */
    public Component how(Clan clan) {
        return Component.translatable("clan.myhunterxh.topic." + id + ".how", this == DINERO ? Math.max(1_000, 5 * clan.wages()) : CROWD);
    }

    /** ¿Lo tiene el clan ahora mismo? */
    public boolean backedBy(Clan clan) {
        return switch (this) {
            case CASA -> clan.beds() > clan.members.size();
            case TRABAJO -> clan.openPlaces() > 0;
            case SEGURIDAD -> clan.has(BuildingKind.ENFERMERIA) || clan.members.stream().anyMatch(m -> m.stars >= 1);
            case DINERO -> clan.jenny >= Math.max(1_000, 5 * clan.wages());
            case COMPANIA -> clan.members.size() >= CROWD;
            case AVENTURA -> clan.missionsWon > 0 || clan.has(BuildingKind.DOJO);
        };
    }

    /** ¿Podría tenerlo ya, con lo que el clan da de sí? Nadie pide lo que aún es imposible. */
    boolean within(Clan clan) {
        return backedBy(clan) || switch (this) {
            case CASA, TRABAJO, DINERO -> true;
            case SEGURIDAD -> clan.level() >= BuildingKind.ENFERMERIA.needs(1);
            case COMPANIA, AVENTURA -> clan.members.size() >= CROWD - 1;
        };
    }
}
