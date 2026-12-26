package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Efectos de pocion del mod. El Colapso de Aura aplica Weakness/Slowness vanilla;
 * AURA_COLLAPSE es un efecto marcador para el tinte de pantalla y el bloqueo de Nen.
 */
public final class ModEffects {

    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, MyHunterXH.MOD_ID);

    // Efecto marcador sin logica propia: solo senaliza el estado para HUD/render.
    public static final DeferredHolder<MobEffect, MobEffect> AURA_COLLAPSE =
            EFFECTS.register("aura_collapse",
                    () -> new MobEffect(MobEffectCategory.HARMFUL, 0xAA0000) {});

    /** Clavado en el sitio: ni anda ni salta. Se pone con {@code NenControl.bind}, que a los jefes se lo acorta. */
    public static final DeferredHolder<MobEffect, MobEffect> BOUND =
            EFFECTS.register("bound", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x4E9A5B) {}
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, MyHunterXH.id("bound"), -1.0,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.FLYING_SPEED, MyHunterXH.id("bound"), -1.0,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH, MyHunterXH.id("bound"), -1.0,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** Leído con Lectura de Aura: los golpes y Hatsus de los jugadores le entran mejor ({@code hatsu.analyzed_bonus}). */
    public static final DeferredHolder<MobEffect, MobEffect> ANALYZED =
            EFFECTS.register("analyzed", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xFF69B4) {});

    /** Zetsu forzado / cancelacion de aura: ni usa técnicas ni se cubre del todo mientras dura (breve). */
    public static final DeferredHolder<MobEffect, MobEffect> FORCED_ZETSU =
            EFFECTS.register("forced_zetsu",
                    () -> new MobEffect(MobEffectCategory.HARMFUL, 0x33224D) {});

    /** Invisibilidad verdadera: los enemigos no te ven a más de tres bloques, lleves lo que lleves puesto. Pegar la rompe (MobMinds). */
    public static final DeferredHolder<MobEffect, MobEffect> TRUE_INVISIBILITY =
            EFFECTS.register("true_invisibility",
                    () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x8899AA) {});

    /** Percepcion de minerales: las menas cercanas se ven a través de la piedra (NenOreRevealHandler). */
    public static final DeferredHolder<MobEffect, MobEffect> MINERAL_SENSE =
            EFFECTS.register("mineral_sense",
                    () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xFFD24A) {});

    /** Técnica ofensiva de un enemigo: cada grado sube su golpe un 10 %. La Fuerza de Minecraft suma un número fijo y desmadraba a los flojos. */
    public static final DeferredHolder<MobEffect, MobEffect> NEN_FURY =
            EFFECTS.register("nen_fury", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xFF6A2A) {}
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, MyHunterXH.id("nen_fury"), 0.1,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** Lo que deja un golpe de agua o de hielo hasta que le llega otro elemento: hatsu/element. */
    public static final DeferredHolder<MobEffect, MobEffect> SOAKED = ailment("soaked", 0x2E8BFF);
    public static final DeferredHolder<MobEffect, MobEffect> CHILLED =
            EFFECTS.register("chilled", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x9FE8FF) {}
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, MyHunterXH.id("chilled"), -0.15,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    // Lo que dejan los ataques de una fusión. Lo que hace cada nivel está en fusion/Ailment.
    public static final DeferredHolder<MobEffect, MobEffect> BLEEDING = ailment("bleeding", 0xB01824);
    public static final DeferredHolder<MobEffect, MobEffect> OFF_BALANCE = ailment("off_balance", 0xE0B04A);
    public static final DeferredHolder<MobEffect, MobEffect> MELTING = ailment("melting", 0x7FC83A);
    public static final DeferredHolder<MobEffect, MobEffect> EXPOSED = ailment("exposed", 0xFF6A4A);

    private static DeferredHolder<MobEffect, MobEffect> ailment(String id, int color) {
        return EFFECTS.register(id, () -> new MobEffect(MobEffectCategory.HARMFUL, color) {});
    }

    // Cartas que duran un rato. Lo que hacen está en card/CardEvents.
    public static final DeferredHolder<MobEffect, MobEffect> CARD_WARD = card("card_ward", 0x4878D8);
    public static final DeferredHolder<MobEffect, MobEffect> CARD_MIRROR = card("card_mirror", 0x9CD8F0);
    public static final DeferredHolder<MobEffect, MobEffect> CARD_LESSON = card("card_lesson", 0xFFD23C);
    public static final DeferredHolder<MobEffect, MobEffect> CARD_PHOENIX = card("card_phoenix", 0xF0541C);
    public static final DeferredHolder<MobEffect, MobEffect> CARD_PETALS = card("card_petals", 0xF8A8CC);
    public static final DeferredHolder<MobEffect, MobEffect> CARD_CROWN = card("card_crown", 0xB05CFF);

    private static DeferredHolder<MobEffect, MobEffect> card(String id, int color) {
        return EFFECTS.register(id, () -> new MobEffect(MobEffectCategory.BENEFICIAL, color) {});
    }

    private ModEffects() {}

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }
}
