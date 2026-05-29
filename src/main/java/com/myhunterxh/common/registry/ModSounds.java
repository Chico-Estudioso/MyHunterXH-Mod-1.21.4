package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Eventos de sonido del Nen. Los archivos .ogg se anaden en una fase posterior;
 * aqui solo se registran los SoundEvent con su ResourceLocation (placeholder).
 */
public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, MyHunterXH.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> REN_ACTIVATE = register("nen.ren.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEN_ACTIVATE = register("nen.ten.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZETSU_ACTIVATE = register("nen.zetsu.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> AURA_ACTIVATE = register("nen.aura.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> COLLAPSE = register("nen.collapse");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXAM_CORRECT = register("nen.exam.correct");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXAM_WRONG = register("nen.exam.wrong");
    public static final DeferredHolder<SoundEvent, SoundEvent> REVEAL_TYPE = register("nen.reveal.type");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String path) {
        ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(MyHunterXH.MOD_ID, path);
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(loc));
    }

    /**
     * Obtiene un SoundEvent de vanilla por su ID de sonido (e.g. "entity.player.levelup").
     * Más robusto que usar los campos estáticos de SoundEvents, cuyos nombres varían
     * entre versiones y mappings.
     */
    public static SoundEvent vanilla(String soundId) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getValue(
                ResourceLocation.withDefaultNamespace(soundId));
        // Fallback a un sonido nulo no-crash si el ID no existe
        return event != null ? event : SoundEvent.createVariableRangeEvent(
                ResourceLocation.withDefaultNamespace(soundId));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
