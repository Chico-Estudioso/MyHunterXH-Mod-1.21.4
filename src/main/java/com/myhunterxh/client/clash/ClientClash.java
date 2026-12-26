package com.myhunterxh.client.clash;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.NenCombatBar;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hatsu.clash.Rhythm;
import com.myhunterxh.network.ClashBeatPacket;
import com.myhunterxh.network.ClashPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * El choque visto desde aquí. El compás lo lleva esta pantalla y al servidor se le dice en qué tick se ha pulsado: así lo que tarda la red
 * no cuenta en contra, y el aro contesta en el momento.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class ClientClash {

    /** Ticks que se queda a la vista cómo ha acabado, y los que aguanta sin noticias del servidor. */
    static final int SHOWN = 34;
    private static final int LOST = 60;

    private static ClashPacket now;
    private static Rhythm rhythm;
    private static int t, readyFor = -1, endedFor, pressedFor = -1;
    private static boolean pressedWell;

    private ClientClash() {}

    public static void receive(ClashPacket p) {
        switch (p.state()) {
            case READY -> {
                readyFor = 0;
                sound(ModSounds.CLASH_READY.get(), 1.0F);
            }
            case CALM -> readyFor = -1;
            case START -> {
                now = p;
                rhythm = new Rhythm(Rhythm.LEAD, p.every(), p.beats());
                t = endedFor = 0;
                readyFor = pressedFor = -1;
                NenCombatBar.stopCharge();
                NenCombatBar.stopCast();
            }
            case GONE -> reset();
            default -> {
                if (now == null) return;
                now = p;
                endedFor = 0;
            }
        }
    }

    private static void reset() {
        now = null;
        rhythm = null;
        readyFor = -1;
    }

    /** ¿Está trabado ahora mismo? */
    public static boolean isOn() { return now != null && !isOver(); }
    static boolean isOver() { return now != null && now.state() != ClashPacket.State.START && now.state() != ClashPacket.State.SCORE; }

    static ClashPacket now() { return now; }
    static Rhythm rhythm() { return rhythm; }
    static int time() { return t; }
    /** Ticks que lleva viéndose «¡suelta!», o -1. */
    public static int readyFor() { return readyFor; }
    /** Cómo va, o null. */
    public static ClashPacket.State state() { return now == null ? null : now.state(); }
    /** ¿Es justo este el momento del compás {@code beat}? Para las pruebas. */
    public static boolean isAt(int beat) { return isOn() && beat <= rhythm.beats() && t >= rhythm.at(beat) && t <= rhythm.at(beat) + 1 && !rhythm.wasHit(beat); }
    static int endedFor() { return endedFor; }
    /** Ticks desde la última pulsación, o -1, y si entró. */
    static int pressedFor() { return pressedFor; }
    static boolean pressedWell() { return pressedWell; }

    @SubscribeEvent
    public static void onTick(final ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            reset();
            return;
        }
        if (mc.isPaused()) return;
        if (readyFor >= 0) readyFor++;
        if (pressedFor >= 0) pressedFor++;
        if (now == null) return;
        if (isOver()) {
            if (++endedFor > SHOWN) reset();
            return;
        }
        t++;
        // Se los queda el choque: ni pega con el arma ni pica.
        while (mc.options.keyAttack.consumeClick()) if (mc.screen == null) press();
        if (t > rhythm.end() + LOST) reset();
    }

    /** Pulsa. Lo que cuenta es lo que diga el servidor; aquí solo se ve y se oye ya. */
    public static void press() {
        if (!isOn() || t >= rhythm.end()) return;
        pressedWell = rhythm.press(t);
        pressedFor = 0;
        if (pressedWell) sound(ModSounds.CLASH_BEAT.get(), 0.9F + 0.08F * rhythm.nearest(t));
        else sound(ModSounds.vanilla("block.note_block.bass"), 0.6F);
        PacketDistributor.sendToServer(new ClashBeatPacket(t));
    }

    private static void sound(net.minecraft.sounds.SoundEvent event, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, 0.7F));
    }

    @SubscribeEvent
    public static void onClick(final InputEvent.InteractionKeyMappingTriggered event) {
        if (!isOn()) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }
}
