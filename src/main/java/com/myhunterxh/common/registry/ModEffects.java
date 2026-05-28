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

    private ModEffects() {}

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }
}
