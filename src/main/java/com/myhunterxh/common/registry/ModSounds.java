package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import com.myhunterxh.nen.NenType;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Los sonidos propios del mod. Los archivos los hace {@code art_templates/sounds/generar.py}, sin copiar audio de nadie. Uno nuevo es una
 * línea aquí, su función en el generador, su entrada en {@code sounds.json} y su subtítulo en los dos idiomas: si falta algo, lo dice la CI.
 */
public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, MyHunterXH.MOD_ID);

    // ── Nen ──
    public static final DeferredHolder<SoundEvent, SoundEvent> AURA_ON = register("nen.aura.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> AURA_OFF = register("nen.aura.deactivate");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEN = register("nen.ten.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> REN = register("nen.ren.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZETSU = register("nen.zetsu.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> KEN = register("nen.ken.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> RYU = register("nen.ryu.activate");
    /** Soltar una postura, o dejar En y Gyo. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STANCE_OFF = register("nen.stance.off");
    public static final DeferredHolder<SoundEvent, SoundEvent> KO_READY = register("nen.ko.ready");
    public static final DeferredHolder<SoundEvent, SoundEvent> KO_HIT = register("nen.ko.hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> GYO = register("nen.gyo");
    public static final DeferredHolder<SoundEvent, SoundEvent> IN_READY = register("nen.in.ready");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRICK = register("nen.prick");
    public static final DeferredHolder<SoundEvent, SoundEvent> VEIL_BREAK = register("nen.veil.break");
    public static final DeferredHolder<SoundEvent, SoundEvent> EN = register("nen.en");
    public static final DeferredHolder<SoundEvent, SoundEvent> COLLAPSE = register("nen.collapse");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXAM_CORRECT = register("nen.exam.correct");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXAM_WRONG = register("nen.exam.wrong");
    public static final DeferredHolder<SoundEvent, SoundEvent> REVEAL_TYPE = register("nen.reveal.type");

    // ── Hatsus: cada tipo tiene su voz ──
    private static final Map<NenType, DeferredHolder<SoundEvent, SoundEvent>> CASTS = new EnumMap<>(NenType.class);

    static {
        for (NenType type : NenType.values()) if (type != NenType.UNKNOWN) CASTS.put(type, register("hatsu.cast." + type.getSerialName()));
    }

    // ── Choque de Hatsus ──
    /** Toca soltar, se traban, un compás acertado y se rompe. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CLASH_READY = register("hatsu.clash.ready");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLASH_START = register("hatsu.clash.start");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLASH_BEAT = register("hatsu.clash.beat");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLASH_BREAK = register("hatsu.clash.break");

    // ── El Teléfono y quien habla ──
    public static final DeferredHolder<SoundEvent, SoundEvent> PHONE_RING = register("phone.ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> PHONE_PICK = register("phone.pick");
    public static final DeferredHolder<SoundEvent, SoundEvent> PHONE_HANG = register("phone.hang");
    /** Una sílaba: cada persona la dice en su tono. */
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE = register("speech.voice");

    // ── Forma híbrida ──
    public static final DeferredHolder<SoundEvent, SoundEvent> FUSION_ENTER = register("fusion.enter");
    public static final DeferredHolder<SoundEvent, SoundEvent> FUSION_LEAVE = register("fusion.leave");
    public static final DeferredHolder<SoundEvent, SoundEvent> FUSION_STRIKE = register("fusion.strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> FUSION_HEAVY_READY = register("fusion.heavy.ready");
    public static final DeferredHolder<SoundEvent, SoundEvent> FUSION_HEAVY_HIT = register("fusion.heavy.hit");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String path) {
        ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(MyHunterXH.MOD_ID, path);
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(loc));
    }

    /** La voz de un tipo de Nen al lanzar un Hatsu. */
    public static SoundEvent cast(NenType type) { return CASTS.getOrDefault(type, AURA_ON).get(); }

    /** Suena donde está alguien y lo oye quien ande cerca. */
    public static void play(Entity who, Supplier<SoundEvent> sound, float volume, float pitch) {
        who.level().playSound(null, who.blockPosition(), sound.get(), who instanceof Enemy ? SoundSource.HOSTILE : SoundSource.PLAYERS, volume, pitch);
    }

    /**
     * Obtiene un SoundEvent de vanilla por su ID de sonido (e.g. "entity.player.levelup").
     * Más robusto que usar los campos estáticos de SoundEvents, cuyos nombres varían
     * entre versiones y mappings.
     */
    public static SoundEvent vanilla(String soundId) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(
                ResourceLocation.withDefaultNamespace(soundId));
        // Fallback a un sonido nulo no-crash si el ID no existe
        return event != null ? event : SoundEvent.createVariableRangeEvent(
                ResourceLocation.withDefaultNamespace(soundId));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
