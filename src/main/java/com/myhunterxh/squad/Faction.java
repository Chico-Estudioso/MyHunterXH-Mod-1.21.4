package com.myhunterxh.squad;

import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.mission.MafiaMissions;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Quién manda en un sitio grande: su gente, y con qué reputación te miden. */
public enum Faction {

    /** No son amigos de nadie. */
    BANDITS(0xFFD0603A),
    FAMILY(0xFFC23B4E),
    ASSOCIATION(0xFF3FBF8F),
    SOLDIERS(0xFF7F9A4A),
    /** El bosque no es de nadie. */
    BEASTS(0xFF8A6A3C);

    public final int color;

    Faction(int color) { this.color = color; }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Component label() { return Garrison.tr("holder." + id()); }

    public static @Nullable Faction byId(String id) {
        for (Faction h : values()) if (h.id().equals(id)) return h;
        return null;
    }

    /** ¿Se puede hablar con ellos? */
    boolean listens() { return this != BANDITS && this != BEASTS; }

    public int reputation(INenCapability cap) { return this == FAMILY ? cap.getReputationMafia() : cap.getReputationAssociation(); }

    /** Avalado por el Corredor: para las familias, eres de los suyos aunque no te conozcan. */
    boolean vouches(INenCapability cap) { return this == FAMILY && MafiaMissions.welcomes(cap); }

    void shift(INenCapability cap, int by) {
        if (this == FAMILY) cap.addReputationMafia(by);
        else if (listens()) cap.addReputationAssociation(by);
    }

    /** Lo que se gana echándolos: se alegra la otra parte. */
    void beaten(INenCapability cap, int fame) {
        if (this == BANDITS || this == FAMILY) cap.addReputationAssociation(fame);
        else cap.addReputationMafia(fame);
    }

    /** Quién sale en ese puesto. {@code tier}: hasta dónde ha llegado quien se acerca. */
    EntityType<? extends WorldNpcEntity> pick(String role, Place place, int tier, RandomSource random) {
        boolean leads = role.equals("lead"), strong = leads || role.equals("post") && random.nextInt(2) == 0;
        return switch (this) {
            case FAMILY -> leads && place == Place.FORTRESS ? ModWorldNpcs.JEFE_MAFIOSO.get()
                    : leads || strong && tier >= 2 ? ModWorldNpcs.ASESINO_SUELDO.get()
                    : one(random, tier == 0 ? List.of(ModWorldNpcs.MATON, ModWorldNpcs.MAFIOSO_ARMADO) : List.of(ModWorldNpcs.MAFIA_GUARD, ModWorldNpcs.MAFIA_GUARD, ModWorldNpcs.MAFIOSO_ARMADO));
            case ASSOCIATION -> tier >= 2 && strong ? ModWorldNpcs.CAZADOR_ELITE.get() : tier >= 1 && strong || leads ? ModWorldNpcs.CAZADOR_EXPERIMENTADO.get() : ModWorldNpcs.CAZADOR_NOVEL.get();
            case SOLDIERS -> strong ? ModWorldNpcs.MERCENARIO_ELITE.get() : ModWorldNpcs.SOLDADO_PELIGROSO.get();
            default -> Happenings.foe(strong ? tier : Math.max(0, tier - 1), random);
        };
    }

    private static EntityType<WorldNpcEntity> one(RandomSource random, List<Supplier<EntityType<WorldNpcEntity>>> of) { return of.get(random.nextInt(of.size())).get(); }
}
