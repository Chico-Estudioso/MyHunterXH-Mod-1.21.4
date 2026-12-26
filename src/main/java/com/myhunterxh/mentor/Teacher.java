package com.myhunterxh.mentor;

import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.mentor.lesson.LessonKind;
import com.myhunterxh.nen.NenType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Los dieciocho instructores: qué hace falta para que te enseñen, su prueba, la lección que dan y lo que les gusta. Hay uno de
 * cada en el mundo y no se mueren. Su rango, su tipo y sus técnicas están en {@link ModEntities#mentorDef}.
 */
public enum Teacher {
    GON(Gate.OPEN, Trial.LESSONS, 1, LessonKind.GOLPES, Items.COOKED_COD),
    KILLUA(Gate.OPEN, Trial.LESSONS, 1, LessonKind.PILLA, Items.COOKIE),
    LEORIO(Gate.OPEN, Trial.LESSONS, 1, LessonKind.DESCARGA, Items.HONEY_BOTTLE),
    KURAPIKA(Gate.OPEN, Trial.LESSONS, 1, LessonKind.POSTURAS, Items.CHAIN),
    ILLUMI(Gate.OPEN, Trial.PAY, 1, LessonKind.AGUANTE, Items.PUFFERFISH),
    PAIRO(Gate.OPEN, Trial.LESSONS, 1, LessonKind.SOMBRAS, Items.AMETHYST_SHARD),

    BISCUIT(Gate.OPEN, Trial.LESSONS, 2, LessonKind.AGUANTE, Items.EMERALD),
    HISOKA(Gate.OPEN, Trial.DUEL, 1, LessonKind.OCULTO, Items.SLIME_BALL),
    RAZOR(Gate.BOSS, Trial.BOSS, 1, LessonKind.AGUANTE, Items.SNOWBALL),
    SHIZUKU(Gate.OPEN, Trial.LESSONS, 2, LessonKind.DESCARGA, Items.BOOK),
    KORTOPI(Gate.OPEN, Trial.LESSONS, 2, LessonKind.SOMBRAS, Items.PAINTING),
    POUF(Gate.BOSS, Trial.BOSS, 1, LessonKind.POSTURAS, Items.NOTE_BLOCK),

    UVOGIN(Gate.BOSS, Trial.BOSS, 1, LessonKind.GOLPES, Items.COOKED_BEEF),
    SILVA(Gate.CARD, Trial.DUEL, 1, LessonKind.PILLA, Items.BONE),
    MERUEM(Gate.BOSS, Trial.BOSS, 1, LessonKind.POSTURAS, Items.GOLDEN_CARROT),
    NEFERPITOU(Gate.BOSS, Trial.BOSS, 1, LessonKind.SOMBRAS, Items.SALMON),
    MOREL(Gate.OPEN, Trial.LESSONS, 3, LessonKind.DESCARGA, Items.CAMPFIRE),
    GING(Gate.ISLAND, Trial.DUEL, 1, LessonKind.SOMBRAS, Items.COMPASS);

    /** Qué hace falta, además del rango de Cazador, para que te enseñe. */
    public enum Gate {
        OPEN,
        /** Haberlo vencido como jefe en Greed Island. */
        BOSS,
        /** Llevar encima la carta de acceso de los Zoldyck. */
        CARD,
        /** Que Greed Island esté abierta. */
        ISLAND
    }

    /** Lo que pide antes de abrir su rama. */
    public enum Trial { LESSONS, DUEL, PAY, BOSS }

    public final String id = name().toLowerCase(java.util.Locale.ROOT);
    public final Gate gate;
    public final Trial trial;
    /** Cuántas lecciones o duelos son la prueba. */
    public final int times;
    public final LessonKind lesson;
    private final Item favourite;

    Teacher(Gate gate, Trial trial, int times, LessonKind lesson, Item favourite) {
        this.gate = gate;
        this.trial = trial;
        this.times = times;
        this.lesson = lesson;
        this.favourite = favourite;
    }

    public static Teacher byId(String id) {
        for (Teacher t : values()) if (t.id.equals(id)) return t;
        return null;
    }

    /** El instructor que es esta entidad, o null. */
    public static Teacher of(Entity e) {
        return byId(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath());
    }

    public EntityType<MentorEntity> entity() { return ModEntities.mentorType(id).get(); }
    public NenType type() { return ModEntities.mentorDef(id).type(); }
    public MentorRank rank() { return ModEntities.mentorDef(id).rank(); }
    public HatsuUmbrellas.Umbrella umbrella() { return HatsuUmbrellas.forMentor(id); }
    public Item favourite() { return favourite; }

    public MutableComponent display() { return Component.translatable("entity.myhunterxh." + id); }
    /** Qué pide antes de abrir su rama. */
    public Component trialText() {
        return switch (trial) {
            case LESSONS -> Component.translatable(times == 1 ? "mentor.myhunterxh.trial.lesson" : "mentor.myhunterxh.trial.lessons", times, lesson.label());
            case DUEL -> Component.translatable("mentor.myhunterxh.trial.duel");
            case PAY -> Component.translatable("mentor.myhunterxh.trial.pay", String.format("%,d", Bonds.price()));
            case BOSS -> Component.translatable("mentor.myhunterxh.trial.boss");
        };
    }
    /** Dónde vive o cómo se le conoce. */
    public Component where() { return Component.translatable("mentor.myhunterxh.where." + id); }
}
