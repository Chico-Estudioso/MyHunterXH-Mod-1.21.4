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
    FORTUNE_PLUS(ShuCategory.PICKAXE, true),
    DIG_DIRECTIONS(ShuCategory.PICKAXE, true),
    VEIN(ShuCategory.PICKAXE, true),
    // ── Espada ──
    BLEED(ShuCategory.SWORD, true),
    LIFESTEAL(ShuCategory.SWORD, true),
    PIERCING_STRIKE(ShuCategory.SWORD, true),
    LONG_REACH(ShuCategory.SWORD, true),
    // ── Hacha ──
    FELL_TREE(ShuCategory.AXE, true),
    CUT_LINE(ShuCategory.AXE, true),
    SKINNING(ShuCategory.AXE, false), // sin efecto todavía
    // ── Pala ──
    DIG_3X3(ShuCategory.SHOVEL, true),
    DIG_TUNNEL(ShuCategory.SHOVEL, true),
    AUTO_PATH(ShuCategory.SHOVEL, true),
    GRAVE_DIGGER(ShuCategory.SHOVEL, true),
    // ── Azada ──
    FERTILIZE(ShuCategory.HOE, true),
    HARVEST_REPLANT(ShuCategory.HOE, true),
    BLOOD_DEATH(ShuCategory.HOE, true),
    ORE_RUTI(ShuCategory.HOE, true),
    // ── Arco / Ballesta ──
    MULTISHOT(ShuCategory.BOW, true),
    ARROW_ANCHOR(ShuCategory.BOW, true),
    ARROW_BURST(ShuCategory.BOW, true),
    ARROW_CHAIN(ShuCategory.BOW, true),
    // ── Tridente ──
    DRY_RIPTIDE(ShuCategory.TRIDENT, true),
    GRAND_TRAVEL(ShuCategory.TRIDENT, true),
    IMPALE(ShuCategory.TRIDENT, true),
    // ── Mazo ──
    SEISMIC_WAVE(ShuCategory.MACE, true),
    AREA_STUN(ShuCategory.MACE, true),
    GRAVITY_SLAM(ShuCategory.MACE, true),
    // ── Caña de pescar ──
    REEL_ENTITY(ShuCategory.FISHING_ROD, true),
    TREASURE_AURA(ShuCategory.FISHING_ROD, true),
    ITEM_MAGNET(ShuCategory.FISHING_ROD, true);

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
