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

    /** Zetsu forzado / cancelacion de aura: impide usar Hatsu mientras dura (breve). */
    public static final DeferredHolder<MobEffect, MobEffect> FORCED_ZETSU =
            EFFECTS.register("forced_zetsu",
                    () -> new MobEffect(MobEffectCategory.HARMFUL, 0x33224D) {});

    /** Invisibilidad verdadera: oculta tambien la armadura y objetos (gestionado en render cliente). */
    public static final DeferredHolder<MobEffect, MobEffect> TRUE_INVISIBILITY =
            EFFECTS.register("true_invisibility",
                    () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x8899AA) {});

    /** Percepcion de minerales: resalta menas cercanas con particulas mientras dura. */
    public static final DeferredHolder<MobEffect, MobEffect> MINERAL_SENSE =
            EFFECTS.register("mineral_sense",
                    () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xFFD24A) {});

    /** Técnica ofensiva de un enemigo: cada grado sube su golpe un 10 %. La Fuerza de Minecraft suma un número fijo y desmadraba a los flojos. */
    public static final DeferredHolder<MobEffect, MobEffect> NEN_FURY =
            EFFECTS.register("nen_fury", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xFF6A2A) {}
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, MyHunterXH.id("nen_fury"), 0.1,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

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
