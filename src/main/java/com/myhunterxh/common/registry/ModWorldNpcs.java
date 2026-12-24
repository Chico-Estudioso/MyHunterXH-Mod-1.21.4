package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.MafiaBossEntity;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Registro de los NPC del mundo (civiles y mafiosos sin Nen) de la Fase 5. */
public final class ModWorldNpcs {

    public static final DeferredRegister<EntityType<?>> NPCS =
            DeferredRegister.create(Registries.ENTITY_TYPE, MyHunterXH.MOD_ID);

    /**
     * Datos de un NPC del mundo. {@code retaliates}=neutral que se defiende al ser
     * atacado; {@code hasNen}/{@code nenType}=activa Nen al spawnear; {@code requiredRank}=
     * rango minimo de Cazador del jugador cercano para que aparezca (null = sin requisito);
     * {@code nenLevel}=nivel de Cazador con el que pelea: decide cuanto resiste su Ten y cuanto escala
     * su dano, con las mismas formulas que el jugador. Es el de partida: luego sube con quien se enfrenta a el
     * (FoeGrowth), y la vida y el dano de aqui son los que tiene a ese nivel.
     */
    public record NpcDef(ResourceLocation texture, boolean hostile, boolean retaliates, boolean ranged,
                         boolean hasNen, NenType nenType, HunterRank requiredRank,
                         double health, double damage, double speed, int nenLevel) {}

    private static final Map<String, NpcDef> DEFS = new HashMap<>();
    private static final List<Supplier<EntityType<WorldNpcEntity>>> NPC_TYPES = new ArrayList<>();

    private static ResourceKey<EntityType<?>> key(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, MyHunterXH.id(name));
    }

    private static Supplier<EntityType<WorldNpcEntity>> register(
            String name, MobCategory category, boolean hostile, boolean ranged,
            double health, double damage, double speed) {
        return register(name, category, hostile, ranged, health, damage, speed, 1);
    }

    private static Supplier<EntityType<WorldNpcEntity>> register(
            String name, MobCategory category, boolean hostile, boolean ranged,
            double health, double damage, double speed, int level) {
        return register(name, category, hostile, false, ranged, false, null, null, health, damage, speed, level);
    }

    private static Supplier<EntityType<WorldNpcEntity>> register(
            String name, MobCategory category, boolean hostile, boolean retaliates, boolean ranged,
            boolean hasNen, NenType nenType, HunterRank requiredRank,
            double health, double damage, double speed) {
        return register(name, category, hostile, retaliates, ranged, hasNen, nenType, requiredRank,
                health, damage, speed, 1);
    }

    private static Supplier<EntityType<WorldNpcEntity>> register(
            String name, MobCategory category, boolean hostile, boolean retaliates, boolean ranged,
            boolean hasNen, NenType nenType, HunterRank requiredRank,
            double health, double damage, double speed, int nenLevel) {
        DEFS.put(name, new NpcDef(MyHunterXH.id("textures/entity/" + name + ".png"),
                hostile, retaliates, ranged, hasNen, nenType, requiredRank, health, damage, speed, nenLevel));
        Supplier<EntityType<WorldNpcEntity>> sup = NPCS.register(name,
                () -> EntityType.Builder.of(WorldNpcEntity::new, category)
                        .sized(0.6F, 1.95F).clientTrackingRange(10).build(key(name)));
        NPC_TYPES.add(sup);
        return sup;
    }

    // Civiles (neutrales)
    public static final Supplier<EntityType<WorldNpcEntity>> ALDEANO_CAZADOR =
            register("aldeano_cazador", MobCategory.CREATURE, false, false, 20.0, 1.0, 0.4);
    public static final Supplier<EntityType<WorldNpcEntity>> COMERCIANTE =
            register("comerciante_ambulante", MobCategory.CREATURE, false, false, 20.0, 1.0, 0.4);
    public static final Supplier<EntityType<WorldNpcEntity>> MERCADER_TEMATICO =
            register("mercader_tematico", MobCategory.CREATURE, false, false, 20.0, 1.0, 0.4);
    public static final Supplier<EntityType<WorldNpcEntity>> MERCADO_NEGRO =
            register("mercado_negro", MobCategory.CREATURE, false, false, 20.0, 1.0, 0.4);
    public static final Supplier<EntityType<WorldNpcEntity>> PERIODISTA =
            register("periodista", MobCategory.CREATURE, false, false, 20.0, 1.0, 0.4);
    public static final Supplier<EntityType<WorldNpcEntity>> ESTUDIANTE_MEDICINA =
            register("estudiante_medicina", MobCategory.CREATURE, false, false, 20.0, 1.0, 0.4);

    // Mafiosos (hostiles, sin Nen)
    public static final Supplier<EntityType<WorldNpcEntity>> MATON =
            register("maton_callejero", MobCategory.MONSTER, true, false, 24.0, 3.0, 0.27);
    public static final Supplier<EntityType<WorldNpcEntity>> MAFIOSO_ARMADO =
            register("mafioso_armado", MobCategory.MONSTER, true, true, 24.0, 2.5, 0.27, 2);
    public static final Supplier<EntityType<WorldNpcEntity>> MAFIA_GUARD =
            register("guardia_mafia", MobCategory.MONSTER, true, false, 40.0, 5.0, 0.28, 4);

    // Cazadores con Nen basico (neutrales, se defienden). requiredRank = rango del jugador.
    public static final Supplier<EntityType<WorldNpcEntity>> CAZADOR_NOVEL = register(
            "cazador_novel", MobCategory.CREATURE, false, true, false, true, NenType.ENHANCER,
            HunterRank.STAR_1, 28.0, 3.5, 0.28, 8);
    public static final Supplier<EntityType<WorldNpcEntity>> CAZADOR_EXPERIMENTADO = register(
            "cazador_experimentado", MobCategory.CREATURE, false, true, false, true, NenType.TRANSMUTER,
            HunterRank.STAR_1, 36.0, 4.0, 0.3, 12);
    public static final Supplier<EntityType<WorldNpcEntity>> CAZADOR_ELITE = register(
            "cazador_elite", MobCategory.CREATURE, false, true, true, true, NenType.EMITTER,
            HunterRank.STAR_2, 40.0, 5.0, 0.3, 22);

    // Criminales con Nen (hostiles).
    public static final Supplier<EntityType<WorldNpcEntity>> DELINCUENTE_NEN = register(
            "delincuente_nen", MobCategory.MONSTER, true, false, false, true, NenType.ENHANCER,
            HunterRank.HUNTER, 28.0, 3.2, 0.28, 3);
    public static final Supplier<EntityType<WorldNpcEntity>> ASESINO_SUELDO = register(
            "asesino_sueldo", MobCategory.MONSTER, true, false, false, true, NenType.TRANSMUTER,
            HunterRank.STAR_1, 32.0, 4.2, 0.34, 11);
    public static final Supplier<EntityType<WorldNpcEntity>> CAZADOR_RENEGADO = register(
            "cazador_renegado", MobCategory.MONSTER, true, false, false, true, NenType.SPECIALIST,
            HunterRank.STAR_2, 38.0, 6.0, 0.3, 21);

    // Corazón Carmesí (arco del Inframundo): sindicato Nen, puente de poder Examen→Greed Island.
    // Miembros púrpura (rasos) → Arteria Carmesí (teniente) → Corazón Escarlata (líder ★3). La vida es
    // contenida porque su aguante sale del nivel de Nen (último número): el Ten de un nivel 39 frena el
    // 90 % del daño. Cifras y razones en BALANCE.md §9.
    public static final Supplier<EntityType<WorldNpcEntity>> CARMESI_PURPURA = register(
            "carmesi_purpura", MobCategory.MONSTER, true, false, false, true, NenType.ENHANCER,
            HunterRank.STAR_1, 26.0, 5.0, 0.28, 8);
    public static final Supplier<EntityType<WorldNpcEntity>> CARMESI_VERDUGO = register(
            "carmesi_verdugo", MobCategory.MONSTER, true, false, true, true, NenType.EMITTER,
            HunterRank.STAR_1, 24.0, 5.0, 0.28, 8);
    public static final Supplier<EntityType<WorldNpcEntity>> CARMESI_ARTERIA = register(
            "carmesi_arteria", MobCategory.MONSTER, true, false, false, true, NenType.MANIPULATOR,
            HunterRank.STAR_2, 48.0, 7.0, 0.30, 23);
    public static final Supplier<EntityType<WorldNpcEntity>> CARMESI_CORAZON = register(
            "carmesi_corazon", MobCategory.MONSTER, true, false, false, true, NenType.SPECIALIST,
            HunterRank.STAR_3, 68.0, 9.0, 0.30, 39);

    // Solo salen en la historia: nadie los pone en un bioma. El Forzado se consume solo (WorldNpcEntity).
    public static final Supplier<EntityType<WorldNpcEntity>> FORZADO = register(
            "forzado", MobCategory.MONSTER, true, false, false, true, NenType.ENHANCER,
            HunterRank.STAR_1, 18.0, 7.0, 0.33, 5);
    public static final Supplier<EntityType<WorldNpcEntity>> CARMESI_VENA = register(
            "carmesi_vena", MobCategory.MONSTER, true, false, false, true, NenType.TRANSMUTER,
            HunterRank.STAR_2, 40.0, 6.0, 0.36, 20);
    public static final Supplier<EntityType<WorldNpcEntity>> CARMESI_SANGRADOR = register(
            "carmesi_sangrador", MobCategory.MONSTER, true, false, false, true, NenType.CONJURER,
            HunterRank.STAR_2, 44.0, 6.0, 0.28, 22);

    // NPCs con Nen avanzado (requieren 2 estrellas+).
    public static final Supplier<EntityType<WorldNpcEntity>> SOLDADO_PELIGROSO = register(
            "soldado_peligroso", MobCategory.MONSTER, true, false, true, true, NenType.MANIPULATOR,
            HunterRank.STAR_2, 36.0, 5.0, 0.3, 20);
    public static final Supplier<EntityType<WorldNpcEntity>> MERCENARIO_ELITE = register(
            "mercenario_elite", MobCategory.MONSTER, true, false, false, true, NenType.ENHANCER,
            HunterRank.STAR_2, 44.0, 7.0, 0.34, 23);
    public static final Supplier<EntityType<WorldNpcEntity>> GUARDIA_REAL = register(
            "guardia_real", MobCategory.MONSTER, true, false, false, true, NenType.SPECIALIST,
            HunterRank.STAR_3, 40.0, 9.0, 0.34, 38);

    // ── Guardianes de Pórpora (enemigos de Nen del endgame, uno por tipo; pueblan la dimensión) ──
    public static final Supplier<EntityType<WorldNpcEntity>> PORPORA_CENTINELA = register(
            "porpora_centinela", MobCategory.MONSTER, true, false, false, true, NenType.ENHANCER,
            HunterRank.STAR_3, 110.0, 14.0, 0.30);
    public static final Supplier<EntityType<WorldNpcEntity>> PORPORA_ALQUIMISTA = register(
            "porpora_alquimista", MobCategory.MONSTER, true, false, true, true, NenType.TRANSMUTER,
            HunterRank.STAR_3, 80.0, 10.0, 0.32);
    public static final Supplier<EntityType<WorldNpcEntity>> PORPORA_ESPECTRO = register(
            "porpora_espectro", MobCategory.MONSTER, true, false, true, true, NenType.EMITTER,
            HunterRank.STAR_3, 75.0, 9.0, 0.32);
    public static final Supplier<EntityType<WorldNpcEntity>> PORPORA_CONJURADOR = register(
            "porpora_conjurador", MobCategory.MONSTER, true, false, true, true, NenType.CONJURER,
            HunterRank.STAR_3, 85.0, 10.0, 0.30);
    public static final Supplier<EntityType<WorldNpcEntity>> PORPORA_TITIRITERO = register(
            "porpora_titiritero", MobCategory.MONSTER, true, false, false, true, NenType.MANIPULATOR,
            HunterRank.STAR_3, 90.0, 12.0, 0.30);
    public static final Supplier<EntityType<WorldNpcEntity>> PORPORA_VIDENTE = register(
            "porpora_vidente", MobCategory.MONSTER, true, false, false, true, NenType.SPECIALIST,
            HunterRank.STAR_4, 100.0, 13.0, 0.30);

    // Arco 4. Sin tipo de Nen: Gyo no lo lee. Solo sale en la historia y no se le puede ganar.
    public static final Supplier<EntityType<WorldNpcEntity>> EL_PRIMERO = register(
            "el_primero", MobCategory.MONSTER, true, false, 2000.0, 40.0, 0.5);

    // Jefe Mafioso (mini-boss)
    public static final Supplier<EntityType<MafiaBossEntity>> JEFE_MAFIOSO = NPCS.register("jefe_mafioso",
            () -> EntityType.Builder.of(MafiaBossEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.1F).clientTrackingRange(10).build(key("jefe_mafioso")));

    static {
        // El jefe usa WorldNpcEntity.registerGoals/getTextureLocation, asi que necesita def.
        DEFS.put("jefe_mafioso", new NpcDef(
                MyHunterXH.id("textures/entity/jefe_mafioso.png"), true, false, false, false, null, null,
                140.0, 9.0, 0.25, 8));
    }

    public static NpcDef npcDef(String name) {
        return DEFS.get(name);
    }

    public static List<Supplier<EntityType<WorldNpcEntity>>> npcTypes() {
        return NPC_TYPES;
    }

    private ModWorldNpcs() {}

    public static void register(IEventBus modBus) {
        NPCS.register(modBus);
    }
}
