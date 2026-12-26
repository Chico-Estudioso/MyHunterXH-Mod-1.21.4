package com.myhunterxh.client.speech;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.network.SpeechNextPacket;
import com.myhunterxh.network.SpeechPacket;
import com.myhunterxh.story.Speaker;
import com.myhunterxh.story.Speech;
import com.myhunterxh.story.SpeechLog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Supplier;

/**
 * Lo que te están diciendo: una frase detrás de otra, con su timbre si es una llamada. Con una pantalla abierta espera, para que no se pierda nada. Lo
 * pinta {@link SpeechOverlay}.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class ClientSpeech {

    /** Lo que se queda en pantalla la última frase después de leerla. */
    private static final int LINGER = 50;
    /** Qué parte del tiempo se va en escribirla. */
    private static final float WRITING = 0.7F;
    private static final String[] GESTURES = {"talk_right", "talk_both", "talk_left"};

    /** @param words lo que dice, sin el nombre, ya en su idioma */
    record Line(SpeechPacket said, Speaker who, String words, int ticks) {}

    private static final Deque<Line> NEXT = new ArrayDeque<>();
    private static final SpeechLog LOG = new SpeechLog();
    private static final GuiActor ACTOR = new GuiActor().greets("greet");

    /** La que se está diciendo; al irse, se queda para el final de la animación. */
    private static Line now;
    private static boolean talking;
    private static int age, ringing, calling;
    private static float open, openO;

    private ClientSpeech() {}

    public static SpeechLog log() { return LOG; }

    public static void receive(SpeechPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Speaker.Kind[] kinds = Speaker.Kind.values();
        Speaker who = new Speaker(Speaker.nameIn(p.line().getString(), p.name()), p.color(), p.face(), kinds[Math.floorMod(p.kind(), kinds.length)], p.call());
        LOG.add(who, p.line(), p.call(), mc.level.registryAccess());
        if (!NenConfig.COMMON.storyCalls.get()) {
            mc.gui.getChat().addMessage(p.line());
            return;
        }
        String words = Speaker.words(p.line().getString());
        NEXT.add(new Line(p, who, words, Speech.readingTicks(words)));
    }

    // ── Paso del tiempo ─────────────────────────────────────────────────────────

    public static void tick(Minecraft mc) {
        openO = open;
        if (mc.level == null || mc.isPaused() || mc.screen != null && !(mc.screen instanceof ChatScreen)) return;
        if (!talking && !NEXT.isEmpty()) start(NEXT.poll());
        open = Math.clamp(open + (talking ? 0.2F : -0.2F), 0, 1);
        if (!talking) return;
        if (ringing > 0) {
            if (--ringing == 0) play(ModSounds.PHONE_PICK, 0.6F, 1);
            return;
        }
        age++;
        if (now.said.call()) calling++;
        if (writes() && now.who.kind() == Speaker.Kind.PERSON) {
            if (age % 3 == 1) play(ModSounds.VOICE, 0.22F, now.who.pitch() * (0.94F + mc.level.random.nextFloat() * 0.12F));
            if (age % 46 == 1) ACTOR.play(GESTURES[mc.level.random.nextInt(GESTURES.length)]);
        }
        if (age >= now.ticks && !NEXT.isEmpty()) start(NEXT.poll());
        else if (age >= now.ticks + LINGER) end();
    }

    private static void start(Line line) {
        if (!talking || now == null || !now.said.call() || !line.said.call()) calling = 0;
        now = line;
        talking = true;
        age = 0;
        ringing = line.said.ring() ? Speech.RING : 0;
        if (ringing > 0) play(ModSounds.PHONE_RING, 0.7F, 1);
        else if (line.who.kind() != Speaker.Kind.PERSON) play(ModSounds.PHONE_PICK, 0.35F, 1.5F);
    }

    private static void end() {
        if (now.said.call()) play(ModSounds.PHONE_HANG, 0.5F, 1);
        talking = false;
    }

    /** Intro: acaba de escribir la frase y, si ya está entera, pasa a la siguiente. */
    public static void next() {
        if (!talking) return;
        if (ringing > 0) ringing = 1;
        else if (writes()) age = (int) Math.ceil(now.ticks * WRITING);
        else if (!NEXT.isEmpty()) start(NEXT.poll());
        else if (age >= now.ticks) end();
        else {
            age = now.ticks;
            PacketDistributor.sendToServer(new SpeechNextPacket());
        }
    }

    private static void play(Supplier<SoundEvent> sound, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound.get().getLocation(), SoundSource.VOICE, volume, pitch,
                RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    @SubscribeEvent
    public static void onLeave(final ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
        LOG.load(new CompoundTag());
    }

    /** Calla de golpe. */
    public static void clear() {
        NEXT.clear();
        talking = false;
        open = openO = 0;
    }

    // ── Para pintarlo ──────────────────────────────────────────────────────────

    static Line now() { return now; }
    static GuiActor actor() { return ACTOR; }
    static float open(float partial) { return openO + (open - openO) * partial; }
    static boolean isRinging() { return talking && ringing > 0; }
    static float ringing(float partial) { return ringing - partial; }
    static float age(float partial) { return age + partial; }
    static int seconds() { return calling / 20; }
    static boolean writes() { return talking && age < now.ticks * WRITING; }

    /** Cuántas letras se ven ya. */
    static int letters(float partial) {
        return !writes() ? now.words.length() : Math.min(now.words.length(), (int) ((age + partial) / (now.ticks * WRITING) * now.words.length()) + 1);
    }

    /** ¿Está diciendo algo ahora mismo? */
    public static boolean isTalking() { return talking; }
}
