package com.myhunterxh.shu;

import java.util.ArrayList;
import java.util.List;

/**
 * Aplicaciones de Shu por categoría de ítem. Cada una define un efecto al tener Shu activo sobre
 * un ítem de su categoría. El jugador elige UNA por categoría (con cooldown de cambio). Los efectos
 * se implementan por fases; los pendientes quedan marcados y sin efecto (placeholder).
 */
public enum ShuApp {
    // ── Pico ──
    EFFICIENCY_MAX(ShuCategory.PICKAXE, true),
    MINE_3X3(ShuCategory.PICKAXE, true),
    FORTUNE_PLUS(ShuCategory.PICKAXE, false),
    DIG_DIRECTIONS(ShuCategory.PICKAXE, false),
    VEIN(ShuCategory.PICKAXE, false),
    // ── Espada ──
    BLEED(ShuCategory.SWORD, false),
    LIFESTEAL(ShuCategory.SWORD, false),
    PIERCING_STRIKE(ShuCategory.SWORD, false),
    LONG_REACH(ShuCategory.SWORD, false),
    // ── Hacha ──
    FELL_TREE(ShuCategory.AXE, false),
    CUT_LINE(ShuCategory.AXE, false),
    SKINNING(ShuCategory.AXE, false);

    private final ShuCategory category;
    /** Si su efecto ya está implementado (false = registrado pero "próximamente"). */
    private final boolean implemented;

    ShuApp(ShuCategory category, boolean implemented) {
        this.category = category;
        this.implemented = implemented;
    }

    public ShuCategory category() { return category; }
    public boolean isImplemented() { return implemented; }
    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    public String displayKey() { return "shu.myhunterxh.app." + id(); }

    public static ShuApp byId(String id) {
        if (id == null) return null;
        for (ShuApp a : values()) if (a.id().equals(id)) return a;
        return null;
    }

    public static List<ShuApp> forCategory(ShuCategory c) {
        List<ShuApp> list = new ArrayList<>();
        for (ShuApp a : values()) if (a.category == c) list.add(a);
        return list;
    }
}
