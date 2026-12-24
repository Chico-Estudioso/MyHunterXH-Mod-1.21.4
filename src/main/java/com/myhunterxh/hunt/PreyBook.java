package com.myhunterxh.hunt;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.common.registry.ModWorldNpcs.NpcDef;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hunt.alpha.AlphaKind;
import com.myhunterxh.island.IslandFoes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.myhunterxh.hunt.PartKind.BADGE;
import static com.myhunterxh.hunt.PartKind.BONE;
import static com.myhunterxh.hunt.PartKind.CLAW;
import static com.myhunterxh.hunt.PartKind.CORE;
import static com.myhunterxh.hunt.PartKind.EYE;
import static com.myhunterxh.hunt.PartKind.FANG;
import static com.myhunterxh.hunt.PartKind.FEATHER;
import static com.myhunterxh.hunt.PartKind.GLAND;
import static com.myhunterxh.hunt.PartKind.HIDE;
import static com.myhunterxh.hunt.PartKind.HORN;
import static com.myhunterxh.hunt.PartKind.INK;
import static com.myhunterxh.hunt.PartKind.POUCH;
import static com.myhunterxh.hunt.PartKind.RESIDUE;
import static com.myhunterxh.hunt.PartKind.SCALE;
import static com.myhunterxh.hunt.PartKind.SHELL;
import static com.myhunterxh.hunt.PartKind.SILK;

/** Todo lo que se puede cazar. Una presa nueva es una línea aquí. */
public final class PreyBook {

    /** Personas con Nen a las que se puede registrar. Los de la historia no están: su final lo cuenta el capítulo. */
    private static final List<String> PEOPLE = List.of("delincuente_nen", "cazador_novel", "carmesi_purpura", "carmesi_verdugo", "jefe_mafioso",
            "asesino_sueldo", "cazador_experimentado", "soldado_peligroso", "cazador_renegado", "cazador_elite", "mercenario_elite",
            "carmesi_arteria", "guardia_real", "porpora_centinela", "porpora_alquimista", "porpora_espectro", "porpora_titiritero",
            "porpora_conjurador", "porpora_vidente");

    private static final Map<String, Prey> ALL = new LinkedHashMap<>();

    private PreyBook() {}

    private static void minor(String id, int level, PartKind... parts) {
        ALL.put("minecraft:" + id, new Prey("minecraft:" + id, Prey.Kind.MINOR, level, List.of(parts)));
    }

    private static void colossus(String id, int level, PartKind... parts) {
        ALL.put("minecraft:" + id, new Prey("minecraft:" + id, Prey.Kind.COLOSSUS, level, List.of(parts)));
    }

    static {
        minor("chicken", 2, FEATHER, BONE);
        minor("rabbit", 2, HIDE, BONE);
        minor("pig", 3, HIDE, BONE);
        minor("sheep", 3, HIDE, BONE);
        minor("cow", 5, HIDE, HORN, BONE);
        minor("armadillo", 6, SCALE, CLAW);
        minor("squid", 8, INK, EYE);
        minor("goat", 8, HIDE, HORN, BONE);
        minor("fox", 9, HIDE, FANG);
        minor("zombie", 10, BONE, EYE);
        minor("glow_squid", 12, INK, EYE);
        minor("wolf", 12, HIDE, FANG, CLAW);
        minor("skeleton", 12, BONE);
        minor("spider", 12, SILK, FANG, EYE);
        minor("husk", 14, BONE, EYE);
        minor("drowned", 14, BONE, EYE);
        minor("creeper", 15, HIDE, GLAND);
        minor("stray", 16, BONE, CORE);
        minor("bogged", 16, BONE, GLAND);
        minor("cave_spider", 18, SILK, GLAND, FANG);
        minor("polar_bear", 20, HIDE, CLAW, FANG);
        minor("phantom", 22, HIDE, EYE);
        minor("hoglin", 26, HIDE, FANG, BONE);
        minor("guardian", 28, SCALE, EYE, FANG);
        minor("ghast", 28, EYE, GLAND);
        minor("zoglin", 30, HIDE, FANG, BONE);
        minor("wither_skeleton", 30, BONE, CORE);
        minor("blaze", 32, BONE, CORE);
        minor("enderman", 32, EYE, CORE);
        minor("breeze", 34, CORE);
        minor("shulker", 35, SHELL, CORE);
        minor("ravager", 40, HIDE, HORN, FANG);
        for (String id : PEOPLE) {
            NpcDef def = ModWorldNpcs.npcDef(id);
            // Los de Pórpora no llevan nivel propio: el suyo es el de la zona. Para el estudio cuenta el de la primera.
            int level = def == null || IslandFoes.isFoe(id) ? 0 : def.nenLevel();
            String key = MyHunterXH.MOD_ID + ":" + id;
            ALL.put(key, new Prey(key, Prey.Kind.PERSON, level > 0 ? level : id.startsWith("porpora_") ? 30 : 8, List.of(RESIDUE, POUCH, BADGE)));
        }
        for (AlphaKind a : AlphaKind.values()) {
            String key = MyHunterXH.MOD_ID + ":" + a.id;
            ALL.put(key, new Prey(key, Prey.Kind.ALPHA, 0, a.parts));
        }
        colossus("elder_guardian", 60, SCALE, EYE, FANG, CORE);
        colossus("warden", 80, HIDE, HORN, BONE, CORE);
        colossus("wither", 80, BONE, FANG, EYE, CORE);
        colossus("ender_dragon", 95, SCALE, HORN, FANG, EYE, CORE);
    }

    public static Collection<Prey> all() { return ALL.values(); }

    /** La presa con ese id, o null. */
    public static Prey byId(String id) { return ALL.get(id); }

    /** La especie de una entidad, o null si no se caza. */
    public static Prey of(Entity e) { return of(e.getType()); }

    public static Prey of(EntityType<?> type) { return ALL.get(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString()); }

    /** Nivel mínimo de la alfa de una zona: el de sus vecinos. */
    public static int zoneLevel(IslandZone zone) { return NenConfig.COMMON.islandFoeLevel[zone.ordinal()].get(); }
}
