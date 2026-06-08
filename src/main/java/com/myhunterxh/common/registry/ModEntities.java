package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.CandidateEntity;
import com.myhunterxh.entity.ExaminerEntity;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.NeteroEntity;
import com.myhunterxh.hatsu.MentorRank;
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

    /** Bestia/familiar de Nen conjurada por el jugador (compañero que escala con el dueño). */
    public static final Supplier<EntityType<com.myhunterxh.entity.NenBeastEntity>> NEN_BEAST =
            ENTITIES.register("nen_beast",
                    () -> EntityType.Builder.of(com.myhunterxh.entity.NenBeastEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 1.95F)
                            .clientTrackingRange(10)
                            .build(entityKey("nen_beast")));

    private static ResourceKey<EntityType<?>> entityKey(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, MyHunterXH.id(name));
    }

    // --- Mentores (data-driven) ---

    /** Definicion de un mentor: rango, tipo, textura, rango minimo para hablar y tecnicas. */
    public record MentorDef(MentorRank rank, NenType type, ResourceLocation texture,
                            HunterRank minInteractRank, List<String> techniqueIds) {}

    private static final Map<String, MentorDef> MENTOR_DEFS = new HashMap<>();
    private static final Map<String, Supplier<EntityType<MentorEntity>>> MENTOR_BY_NAME = new HashMap<>();
    private static final List<Supplier<EntityType<MentorEntity>>> MENTOR_TYPES = new ArrayList<>();

    private static Supplier<EntityType<MentorEntity>> registerMentor(
            String name, MentorRank rank, NenType type, String... techniqueIds) {
        return registerMentor(name, rank, type, HunterRank.HUNTER, techniqueIds);
    }

    private static Supplier<EntityType<MentorEntity>> registerMentor(
            String name, MentorRank rank, NenType type, HunterRank minInteract, String... techniqueIds) {
        MENTOR_DEFS.put(name, new MentorDef(rank, type,
                MyHunterXH.id("textures/entity/" + name + ".png"), minInteract, List.of(techniqueIds)));
        Supplier<EntityType<MentorEntity>> sup = ENTITIES.register(name,
                () -> EntityType.Builder.of(MentorEntity::new, MobCategory.CREATURE)
                        .sized(0.6F, 1.95F)
                        .clientTrackingRange(10)
                        .build(entityKey(name)));
        MENTOR_TYPES.add(sup);
        MENTOR_BY_NAME.put(name, sup);
        return sup;
    }

    // PRINCIPIANTE (fase 4.2)
    public static final Supplier<EntityType<MentorEntity>> GON = registerMentor(
            "gon", MentorRank.PRINCIPIANTE, NenType.ENHANCER, "jajanken_rock", "aura_burst", "jajanken_scissors");
    public static final Supplier<EntityType<MentorEntity>> KILLUA = registerMentor(
            "killua", MentorRank.PRINCIPIANTE, NenType.TRANSMUTER, "lightning_palm", "speed_burst", "electric_dash");
    public static final Supplier<EntityType<MentorEntity>> LEORIO = registerMentor(
            "leorio", MentorRank.PRINCIPIANTE, NenType.EMITTER, "nen_punch_ranged", "medical_nen", "nen_wave");
    public static final Supplier<EntityType<MentorEntity>> KURAPIKA = registerMentor(
            "kurapika", MentorRank.PRINCIPIANTE, NenType.CONJURER, "nen_chain", "dowsing_chain", "judgment_chain");
    public static final Supplier<EntityType<MentorEntity>> ILLUMI = registerMentor(
            "illumi", MentorRank.PRINCIPIANTE, NenType.MANIPULATOR, "needle_curse", "hypnotic_needle", "pin_needle");
    public static final Supplier<EntityType<MentorEntity>> PAIRO = registerMentor(
            "pairo", MentorRank.PRINCIPIANTE, NenType.SPECIALIST, "nen_vision", "nen_whisper", "aura_sense");

    // AVANZADO (fase 4.3)
    public static final Supplier<EntityType<MentorEntity>> BISCUIT = registerMentor(
            "biscuit", MentorRank.AVANZADO, NenType.ENHANCER, "muscle_reinforce", "nen_regen_boost", "cookie_heal");
    public static final Supplier<EntityType<MentorEntity>> HISOKA = registerMentor(
            "hisoka", MentorRank.AVANZADO, NenType.TRANSMUTER, "bungee_gum", "texture_surprise", "bungee_pull");
    public static final Supplier<EntityType<MentorEntity>> RAZOR = registerMentor(
            "razor", MentorRank.AVANZADO, NenType.EMITTER, "nen_ball", "devils_gallery", "nen_volley");
    public static final Supplier<EntityType<MentorEntity>> SHIZUKU = registerMentor(
            "shizuku", MentorRank.AVANZADO, NenType.CONJURER, "deme_chan", "nen_shield", "nen_barrier");
    public static final Supplier<EntityType<MentorEntity>> KORTOPI = registerMentor(
            "kortopi", MentorRank.AVANZADO, NenType.CONJURER, "gallery_fake", "copy_object", "fake_double");
    public static final Supplier<EntityType<MentorEntity>> POUF = registerMentor(
            "pouf", MentorRank.AVANZADO, NenType.MANIPULATOR, "scale_powder", "spiritual_message", "spore_cloud");

    // MAESTRO (fase 4.4)
    public static final Supplier<EntityType<MentorEntity>> UVOGIN = registerMentor(
            "uvogin", MentorRank.MAESTRO, NenType.ENHANCER, "big_bang_impact", "skin_fortification", "nen_roar");
    public static final Supplier<EntityType<MentorEntity>> SILVA = registerMentor(
            "silva", MentorRank.MAESTRO, NenType.TRANSMUTER, "double_orb", "rhythm_echo", "ripper_cyclotron");
    public static final Supplier<EntityType<MentorEntity>> MERUEM = registerMentor(
            "meruem", MentorRank.MAESTRO, NenType.EMITTER, "aura_radiation", "nen_absorption", "rose_bomb");
    public static final Supplier<EntityType<MentorEntity>> NEFERPITOU = registerMentor(
            "neferpitou", MentorRank.MAESTRO, NenType.CONJURER, "doctor_blythe", "terpsichora", "puppeteer_dance");
    public static final Supplier<EntityType<MentorEntity>> MOREL = registerMentor(
            "morel", MentorRank.MAESTRO, NenType.MANIPULATOR, "deep_purple", "smoky_jail", "smoke_clone");
    public static final Supplier<EntityType<MentorEntity>> GING = registerMentor(
            "ging", MentorRank.MAESTRO, NenType.SPECIALIST, HunterRank.STAR_3, "nen_copy", "aura_reading", "nen_insight");

    public static MentorDef mentorDef(String name) {
        return MENTOR_DEFS.get(name);
    }

    public static Supplier<EntityType<MentorEntity>> mentorType(String name) {
        return MENTOR_BY_NAME.get(name);
    }

    // --- Mecanicas especiales por mentor ---
    private static final java.util.Set<String> REQUIRES_CARD = java.util.Set.of("silva");
    private static final Map<String, HunterRank> HOSTILE_BELOW = Map.of("uvogin", HunterRank.STAR_2);

    /** True si el mentor exige la carta de acceso para hablar (Silva). */
    public static boolean mentorRequiresCard(String name) {
        return REQUIRES_CARD.contains(name);
    }

    /** Rango por debajo del cual el mentor es hostil, o null si nunca lo es (Uvogin). */
    public static HunterRank mentorHostileBelow(String name) {
        return HOSTILE_BELOW.get(name);
    }

    public static List<Supplier<EntityType<MentorEntity>>> mentorTypes() {
        return MENTOR_TYPES;
    }

    private ModEntities() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
