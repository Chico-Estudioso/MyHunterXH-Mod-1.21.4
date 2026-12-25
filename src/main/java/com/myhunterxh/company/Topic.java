package com.myhunterxh.company;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/** De lo que se puede hablar con quien busca sitio. A cada persona le importan dos cosas y le molesta otra. */
public enum Topic {
    CASA, TRABAJO, SEGURIDAD, DINERO, COMPANIA, AVENTURA;

    public final String id = name().toLowerCase(Locale.ROOT);

    public Component label() { return Component.translatable("clan.myhunterxh.topic." + id); }
    /** Cómo lo deja caer quien lo busca. */
    public Component hint() { return Component.translatable("clan.myhunterxh.topic." + id + ".hint"); }

    /** ¿Puede el clan respaldarlo ahora mismo? */
    public boolean backedBy(Clan clan) {
        return switch (this) {
            case CASA -> clan.beds() > clan.members.size();
            case TRABAJO -> clan.openPlaces() > 0;
            case SEGURIDAD -> clan.has(BuildingKind.ENFERMERIA) || clan.members.stream().anyMatch(m -> m.stars >= 1);
            case DINERO -> clan.jenny >= 5L * clan.wages() && clan.jenny >= 1_000;
            case COMPANIA -> clan.members.size() >= 4;
            case AVENTURA -> clan.missionsWon > 0 || clan.has(BuildingKind.DOJO);
        };
    }
}
