package com.myhunterxh.company;

import com.myhunterxh.nen.HunterAttribute;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** A qué se dedica cada miembro del clan. El atributo dice cuánto rinde; el edificio, dónde lo hace. */
public enum Job {
    NINGUNO(null, null, 20, 0xFF9A9AAC),
    CONSTRUCTOR(HunterAttribute.AGILIDAD, BuildingKind.SEDE, 60, 0xFFE0A03C),
    LABRIEGO(HunterAttribute.RESISTENCIA, BuildingKind.HUERTO, 50, 0xFF9BD14B),
    LENADOR(HunterAttribute.FUERZA, BuildingKind.ASERRADERO, 50, 0xFFB8743A),
    MINERO(HunterAttribute.RESISTENCIA, BuildingKind.MINA, 60, 0xFF9FA8B4),
    HERRERO(HunterAttribute.CONTROL, BuildingKind.FRAGUA, 70, 0xFFE0563C),
    MERCADER(HunterAttribute.PERCEPCION, BuildingKind.MERCADO, 60, 0xFFFFD23C),
    SANADOR(HunterAttribute.AURA, BuildingKind.ENFERMERIA, 70, 0xFF8FE6A0),
    INSTRUCTOR(HunterAttribute.CONTROL, BuildingKind.DOJO, 100, 0xFFB07CFF),
    ALUMNO(null, BuildingKind.DOJO, 20, 0xFF5FC8FF);

    public final String id = name().toLowerCase(Locale.ROOT);
    /** El que decide lo que rinde; null si no produce. */
    public final HunterAttribute attribute;
    public final BuildingKind place;
    /** Jenny al día. */
    public final int wage;
    public final int color;

    Job(HunterAttribute attribute, BuildingKind place, int wage, int color) {
        this.attribute = attribute;
        this.place = place;
        this.wage = wage;
        this.color = color;
    }

    public Component label() { return Component.translatable("clan.myhunterxh.job." + id); }
    /** Qué hace, en una frase. */
    public Component what() { return Component.translatable("clan.myhunterxh.job." + id + ".what"); }

    public static Job byId(String id) {
        for (Job j : values()) if (j.id.equals(id)) return j;
        return NINGUNO;
    }
}
