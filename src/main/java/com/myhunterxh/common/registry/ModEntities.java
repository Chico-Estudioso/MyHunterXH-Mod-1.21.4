package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.CandidateEntity;
import com.myhunterxh.entity.ExaminerEntity;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.NeteroEntity;
import com.myhunterxh.hatsu.MentorRank;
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

/** Registro de las entidades NPC del mod. */
public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MyHunterXH.MOD_ID);

    public static final Supplier<EntityType<ExaminerEntity>> EXAMINER = ENTITIES.register("examiner",
            () -> EntityType.Builder.of(ExaminerEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build(entityKey("examiner")));

    public static final Supplier<EntityType<CandidateEntity>> CANDIDATE = ENTITIES.register("candidate",
            () -> EntityType.Builder.of(CandidateEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build(entityKey("candidate")));

    public static final Supplier<EntityType<NeteroEntity>> NETERO = ENTITIES.register("netero",
            () -> EntityType.Builder.of(NeteroEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build(entityKey("netero")));

    private static ResourceKey<EntityType<?>> entityKey(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, MyHunterXH.id(name));
    }

    // --- Mentores (data-driven) ---

    /** Definicion de un mentor: rango, tipo de Nen, textura y tecnicas que ensena. */
    public record MentorDef(MentorRank rank, NenType type, ResourceLocation texture, List<String> techniqueIds) {}

    private static final Map<String, MentorDef> MENTOR_DEFS = new HashMap<>();
    private static final List<Supplier<EntityType<MentorEntity>>> MENTOR_TYPES = new ArrayList<>();

    private static Supplier<EntityType<MentorEntity>> registerMentor(
            String name, MentorRank rank, NenType type, String... techniqueIds) {
        MENTOR_DEFS.put(name, new MentorDef(rank, type,
                MyHunterXH.id("textures/entity/" + name + ".png"), List.of(techniqueIds)));
        Supplier<EntityType<MentorEntity>> sup = ENTITIES.register(name,
                () -> EntityType.Builder.of(MentorEntity::new, MobCategory.CREATURE)
                        .sized(0.6F, 1.95F)
                        .clientTrackingRange(10)
                        .build(entityKey(name)));
        MENTOR_TYPES.add(sup);
        return sup;
    }

    // PRINCIPIANTE (fase 4.2)
    public static final Supplier<EntityType<MentorEntity>> GON = registerMentor(
            "gon", MentorRank.PRINCIPIANTE, NenType.ENHANCER, "jajanken_rock", "aura_burst");
    public static final Supplier<EntityType<MentorEntity>> KILLUA = registerMentor(
            "killua", MentorRank.PRINCIPIANTE, NenType.TRANSMUTER, "lightning_palm", "speed_burst");
    public static final Supplier<EntityType<MentorEntity>> LEORIO = registerMentor(
            "leorio", MentorRank.PRINCIPIANTE, NenType.EMITTER, "nen_punch_ranged", "medical_nen");
    public static final Supplier<EntityType<MentorEntity>> KURAPIKA = registerMentor(
            "kurapika", MentorRank.PRINCIPIANTE, NenType.CONJURER, "nen_chain", "dowsing_chain");
    public static final Supplier<EntityType<MentorEntity>> ILLUMI = registerMentor(
            "illumi", MentorRank.PRINCIPIANTE, NenType.MANIPULATOR, "needle_curse");
    public static final Supplier<EntityType<MentorEntity>> PAIRO = registerMentor(
            "pairo", MentorRank.PRINCIPIANTE, NenType.SPECIALIST, "nen_vision", "nen_whisper");

    public static MentorDef mentorDef(String name) {
        return MENTOR_DEFS.get(name);
    }

    public static List<Supplier<EntityType<MentorEntity>>> mentorTypes() {
        return MENTOR_TYPES;
    }

    private ModEntities() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
