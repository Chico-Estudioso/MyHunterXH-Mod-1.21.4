package com.myhunterxh.client.hud;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Estado de feedback del cliente: detecta transiciones del Nen del jugador local
 * (técnica activada, Ko cargado, colapso, golpe defensivo bloqueado) leyendo la
 * capability sincronizada — sin paquetes nuevos — y encola toasts y destellos de
 * pantalla que {@link NenFeedbackOverlay} dibuja. Estética HxH.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class NenFeedback {

    private NenFeedback() {}

    /** Toast emergente (banner que entra deslizando y se desvanece). */
    public static final class Toast {
        public final String text;
        public final int color;
        public int age;
        public final int life;
        Toast(String text, int color, int life) {
            this.text = text; this.color = color; this.life = life;
        }
    }

    /** Destello de bordes de pantalla. */
    public static final class Flare {
        public final int rgb;
        public final int peakAlpha;
        public final int band;
        public int age;
        public final int life;
        Flare(int rgb, int peakAlpha, int band, int life) {
            this.rgb = rgb; this.peakAlpha = peakAlpha; this.band = band; this.life = life;
        }
    }

    public static final List<Toast> TOASTS = new ArrayList<>();
    public static final List<Flare> FLARES = new ArrayList<>();

    // Estado previo para detectar transiciones.
    private static boolean hadData = false;
    private static boolean prevActivated = false;
    private static NenTechnique prevTech = NenTechnique.NONE;
    private static boolean prevKoArmed = false;
    private static boolean prevEn = false;
    private static boolean prevGyo = false;
    private static boolean prevCollapse = false;
    private static float prevHealth = 0f;

    /** Banner épico central (desbloqueo de Hatsu-paraguas). Texto null = sin banner activo. */
    public static String epicText = null;
    public static int epicColor = 0xFFFFFF;
    public static int epicAge = 0;
    public static final int EPIC_LIFE = 90;

    /** Banner épico con sonido de logro. */
    public static void epicUnlock(String name, int color) {
        epic(name, color);
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player != null) {
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F));
        }
    }

    /** Dispara el banner épico central con el nombre del paraguas y su color de acento. */
    public static void epic(String text, int color) {
        epicText = text;
        epicColor = color & 0xFFFFFF;
        epicAge = 0;
    }

    @SubscribeEvent
    public static void onClientTick(final ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;

        // Envejecer y caducar.
        TOASTS.removeIf(t -> ++t.age >= t.life);
        FLARES.removeIf(f -> ++f.age >= f.life);
        if (epicText != null && ++epicAge >= EPIC_LIFE) epicText = null;

        if (mc.player == null) { hadData = false; return; }
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null || !cap.isNenUnlocked()) { hadData = false; return; }

        NenType type = cap.getNenType();
        int typeColor = type.getColor();
        boolean activated = cap.isNenActivated();
        NenTechnique tech = cap.getActiveTechnique();
        boolean koArmed = cap.isKoArmed();
        boolean en = cap.isEnActive();
        boolean gyo = cap.getGyoActiveTicks() > 0;
        boolean collapse = cap.getCollapseLockout() > 0;
        float health = mc.player.getHealth();

        if (hadData) {
            if (activated && !prevActivated) {
                toast("Aura Activada", typeColor); flare(typeColor, 60, 24, 12);
            } else if (!activated && prevActivated) {
                toast("Aura Desactivada", 0xAAAAAA);
            }
            if (tech != prevTech && tech != NenTechnique.NONE) {
                toast(techName(tech), techColor(tech, typeColor));
                flare(techColor(tech, typeColor) & 0xFFFFFF, 45, 20, 10);
            }
            if (koArmed && !prevKoArmed) {
                toast("¡Ko Cargado!", 0xFFD23C); flare(0xFFD23C, 70, 28, 14);
            }
            if (en && !prevEn) toast("En — Percepción", typeColor);
            if (gyo && !prevGyo) toast("Gyo", typeColor);
            if (collapse && !prevCollapse) {
                toast("¡COLAPSO DE AURA!", 0xFF3A30); flare(0xFF2010, 140, 48, 50);
            }
            // Golpe defensivo: pierde vida con Ten/Ken activo → destello azul.
            if (health < prevHealth - 0.01f && activated
                    && (tech == NenTechnique.TEN || tech == NenTechnique.KEN)) {
                flare(0x44AAFF, 60, 24, 8);
            }
        }

        prevActivated = activated; prevTech = tech; prevKoArmed = koArmed;
        prevEn = en; prevGyo = gyo; prevCollapse = collapse; prevHealth = health;
        hadData = true;
    }

    private static void toast(String text, int rgb) {
        TOASTS.add(0, new Toast(text, 0xFF000000 | (rgb & 0xFFFFFF), 50));
        while (TOASTS.size() > 4) TOASTS.remove(TOASTS.size() - 1);
    }

    private static void flare(int rgb, int peakAlpha, int band, int life) {
        FLARES.add(new Flare(rgb & 0xFFFFFF, peakAlpha, band, life));
    }

    private static String techName(NenTechnique t) {
        return switch (t) {
            case TEN -> "Ten — Defensa";
            case REN -> "Ren — Concentración";
            case ZETSU -> "Zetsu — Aura Suprimida";
            case KEN -> "Ken — Defensa Total";
            case RYU -> "Ryu — Flujo de Aura";
            default -> t.name();
        };
    }

    private static int techColor(NenTechnique t, int typeColor) {
        return switch (t) {
            case KEN -> 0xFF44AAFF;
            case ZETSU -> 0xFFE8E8E8;
            case RYU -> 0xFFFFC04D;
            default -> 0xFF000000 | typeColor;
        };
    }
}
