package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.MafiaBossEntity;
import com.myhunterxh.entity.WorldNpcEntity;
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

    /** Datos de un NPC del mundo. */
    public record NpcDef(ResourceLocation texture, boolean hostile, boolean ranged,
                         double health, double damage, double speed) {}

    private static final Map<String, NpcDef> DEFS = new HashMap<>();
    private static final List<Supplier<EntityType<WorldNpcEntity>>> NPC_TYPES = new ArrayList<>();

    private static ResourceKey<EntityType<?>> key(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, MyHunterXH.id(name));
    }

    private static Supplier<EntityType<WorldNpcEntity>> register(
            String name, MobCategory category, boolean hostile, boolean ranged,
            double health, double damage, double speed) {
        DEFS.put(name, new NpcDef(MyHunterXH.id("textures/entity/" + name + ".png"),
                hostile, ranged, health, damage, speed));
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
    public static final Supplier<EntityType<WorldNpcEntity>> PERIODISTA =
            register("periodista", MobCategory.CREATURE, false, false, 20.0, 1.0, 0.4);
    public static final Supplier<EntityType<WorldNpcEntity>> ESTUDIANTE_MEDICINA =
            register("estudiante_medicina", MobCategory.CREATURE, false, false, 20.0, 1.0, 0.4);

    // Mafiosos (hostiles, sin Nen)
    public static final Supplier<EntityType<WorldNpcEntity>> MATON =
            register("maton_callejero", MobCategory.MONSTER, true, false, 16.0, 3.0, 0.27);
    public static final Supplier<EntityType<WorldNpcEntity>> MAFIOSO_ARMADO =
            register("mafioso_armado", MobCategory.MONSTER, true, true, 18.0, 2.0, 0.27);
    public static final Supplier<EntityType<WorldNpcEntity>> MAFIA_GUARD =
            register("guardia_mafia", MobCategory.MONSTER, true, false, 30.0, 6.0, 0.28);

    // Jefe Mafioso (mini-boss)
    public static final Supplier<EntityType<MafiaBossEntity>> JEFE_MAFIOSO = NPCS.register("jefe_mafioso",
            () -> EntityType.Builder.of(MafiaBossEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.1F).clientTrackingRange(10).build(key("jefe_mafioso")));

    static {
        // El jefe usa WorldNpcEntity.registerGoals/getTextureLocation, asi que necesita def.
        DEFS.put("jefe_mafioso", new NpcDef(
                MyHunterXH.id("textures/entity/jefe_mafioso.png"), true, false, 120.0, 10.0, 0.25));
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
