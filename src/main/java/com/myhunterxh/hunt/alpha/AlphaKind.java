package com.myhunterxh.hunt.alpha;

import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.hunt.Instinct;
import com.myhunterxh.hunt.PartKind;

import java.util.List;

import static com.myhunterxh.hunt.PartKind.BONE;
import static com.myhunterxh.hunt.PartKind.CLAW;
import static com.myhunterxh.hunt.PartKind.CORE;
import static com.myhunterxh.hunt.PartKind.EYE;
import static com.myhunterxh.hunt.PartKind.FANG;
import static com.myhunterxh.hunt.PartKind.GLAND;
import static com.myhunterxh.hunt.PartKind.HIDE;
import static com.myhunterxh.hunt.PartKind.SCALE;
import static com.myhunterxh.hunt.PartKind.SHELL;
import static com.myhunterxh.hunt.PartKind.SILK;

/**
 * Las seis bestias alfa de Pórpora, una por zona. Mientras no tengan modelo propio se ven como un animal de Minecraft
 * agrandado ({@code look}, {@code scale}).
 *
 * @see AlphaEntity
 */
public enum AlphaKind {
    ROACH("alpha_roach", IslandZone.PRADERA, "endermite", "", 5.5F, 2.2F, 1.4F, 0xFF7A3C, 0x7A2A14, 0xFF7A3C, 1.0, 1.0, 0.34, Instinct.ASCUA,
            List.of("fire_roach_leg"), CLAW, SHELL, CLAW, GLAND, EYE, CORE),
    WOLF("alpha_wolf", IslandZone.BOSQUE, "wolf", "minecraft:ashen", 2.3F, 1.5F, 1.9F, 0xC8D2F0, 0x5A6078, 0xC8D2F0, 0.9, 1.05, 0.37, Instinct.RASTRO,
            List.of("night_fragment"), FANG, HIDE, FANG, CLAW, EYE, CORE),
    TIGER("alpha_tiger", IslandZone.SIERRA, "cat", "minecraft:white", 3.2F, 1.9F, 2.1F, 0x78C8F0, 0xE8F0F6, 0x3C4A5A, 1.0, 1.15, 0.36, Instinct.ZARPA,
            List.of("white_tiger_claws", "silverwhite_hide"), CLAW, HIDE, CLAW, FANG, EYE, CORE),
    TURTLE("alpha_turtle", IslandZone.COSTA, "turtle", "", 2.4F, 2.6F, 1.4F, 0x64C8A0, 0x2E6E58, 0x9ADCB4, 1.35, 0.95, 0.26, Instinct.CAPARAZON,
            List.of("light_fate_thread"), SHELL, SHELL, SCALE, BONE, EYE, CORE),
    STALKER("alpha_stalker", IslandZone.PANTANO, "spider", "", 1.9F, 2.6F, 1.7F, 0x9BC85A, 0x2E3A1C, 0x9BC85A, 0.95, 1.05, 0.35, Instinct.TREPAR,
            List.of("stalker_jaw"), FANG, SILK, FANG, GLAND, EYE, CORE),
    WORM("alpha_worm", IslandZone.ALTIPLANO, "silverfish", "", 6.0F, 2.4F, 1.7F, 0xD2A064, 0x7A5428, 0xF0C88C, 1.15, 1.1, 0.30, Instinct.TEMBLOR,
            List.of("crawling_worm_tooth"), FANG, FANG, SCALE, GLAND, BONE, CORE);

    public final String id;
    public final IslandZone zone;
    /** Animal de Minecraft con el que se dibuja, y cuánto se agranda. */
    public final String look;
    /** Su pelaje, si ese animal tiene varios. */
    public final String fur;
    public final float scale;
    public final float width, height;
    public final int color;
    /** Los dos colores de su huevo. */
    public final int[] egg;
    /** Vida, golpe y velocidad respecto a las demás alfas. */
    public final double health, damage, speed;
    public final Instinct instinct;
    /** Objetos únicos que salen al sacar bien su parte más conocida ({@code trophyPart}). */
    public final List<String> trophies;
    public final PartKind trophyPart;
    public final List<PartKind> parts;

    AlphaKind(String id, IslandZone zone, String look, String fur, float scale, float width, float height, int color, int egg, int spots, double health, double damage,
              double speed, Instinct instinct, List<String> trophies, PartKind trophyPart, PartKind... parts) {
        this.id = id;
        this.zone = zone;
        this.look = look;
        this.fur = fur;
        this.scale = scale;
        this.width = width;
        this.height = height;
        this.color = color;
        this.egg = new int[] {egg, spots};
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.instinct = instinct;
        this.trophies = trophies;
        this.trophyPart = trophyPart;
        this.parts = List.of(parts);
    }

    public static AlphaKind byId(String id) {
        for (AlphaKind k : values()) if (k.id.equals(id)) return k;
        return null;
    }

    public static AlphaKind of(IslandZone zone) {
        for (AlphaKind k : values()) if (k.zone == zone) return k;
        return null;
    }
}
