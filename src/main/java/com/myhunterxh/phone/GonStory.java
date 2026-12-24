package com.myhunterxh.phone;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryGuide;
import com.myhunterxh.story.underworld.UnderworldChapter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Progresión narrativa con Gon (Fase 10.5). Al llamar a Gon desde el Teléfono, responde según
 * el estado actual del jugador y avanza su {@code storyStage} (que también desbloquea a Netero).
 * La historia es opcional: nada de esto bloquea el juego normal.
 */
public final class GonStory {

    private GonStory() {}

    /** Nivel a partir del cual Gon te considera listo para hablar con Netero. */
    public static int neteroReadyLevel() {
        return NenConfig.COMMON.phoneHisokaUnlockLevel.get() * 2;
    }

    public static void call(ServerPlayer sp) {
        INenCapability cap = NenCapabilityProvider.get(sp);

        if (!cap.isNenUnlocked() || cap.getNenType() == NenType.UNKNOWN) {
            say(sp, "Primero necesitas despertar tu Nen. Usa la Copa con Hoja para revelar tu tipo.");
            return;
        }

        if (cap.getLearnedHatsu().isEmpty()) {
            // Guía del early game: cómo subir de Cazador y recargar aura cuando aún no tienes Hatsus.
            say(sp, "Ya tienes Nen. Mientras consigues tu primer Hatsu, así subes de Cazador:");
            say(sp, "§7• Activa el aura (V) y derrota enemigos: con aura das §fx3 XP§7, y aguantando Ren (R) §fx5§7.");
            say(sp, "§7• Mantener Ren/Ken/Ryu/En y batir tu récord en la Prueba de Ren dan XP.");
            say(sp, "§7• Medita agachado junto a una Piedra de Meditación: da XP y recarga aura rápido.");
            say(sp, "§7• El aura vuelve sola: más deprisa si no estás peleando, y el doble en Zetsu (Z).");
            say(sp, "Cuando puedas, busca un mentor cerca de un Puesto de Cazadores para tu primer Hatsu.");
            advance(sp, cap, 1, null);
            return;
        }
        if (cap.getMissionsCompleted() == 0) {
            say(sp, "¡Ya usas Hatsus! Dañar con Nen y lanzarlos también da XP.");
            say(sp, "§7Coge misiones del tablón y contratos del Ordenador de Cazador para avanzar más rápido.");
            advance(sp, cap, 2, null);
            return;
        }
        int netero = NenConfig.COMMON.phoneNeteroStoryStage.get();
        if (cap.getStoryStage() < netero && cap.getHunterLevel() < neteroReadyLevel()) {
            if (cap.getStoryStage() < 3) {
                say(sp, "Vas fuerte. Hay alguien que quiere ponerte a prueba: te paso el contacto de Hisoka.");
                advance(sp, cap, 3, "Hisoka");
            } else {
                say(sp, "Sigue así. Al nivel " + neteroReadyLevel() + " te presento a alguien importante (vas por el "
                        + cap.getHunterLevel() + ").");
            }
            return;
        }
        if (cap.getStoryStage() < netero) {
            say(sp, "Ya es hora de que hables con Netero. Te he enviado su contacto.");
            advance(sp, cap, netero, "Netero");
            return;
        }
        chat(sp, cap);
    }

    /** Con Netero ya presentado, Gon sigue pendiente de ti: comenta por dónde vas y recuerda qué toca. */
    private static void chat(ServerPlayer sp, INenCapability cap) {
        StoryGuide.Step step = StoryGuide.current(cap);
        if (step.key().startsWith("a1_")) {
            say(sp, "Netero no lo dice, pero le has caído bien.");
        } else if (step.key().startsWith("a2_")) {
            say(sp, UnderworldChapter.reached(cap, UnderworldChapter.VENA)
                    ? "Killua dice que ese talismán huele a problema. Killua suele tener razón."
                    : "¿El puerto bajo? Ten cuidado. Allí hasta los que te ayudan te están mirando los bolsillos.");
        } else if (cap.innate().isReborn()) {
            say(sp, "¿Nos conocemos? Tu número está en mi teléfono y no sé por qué. Pero me caes bien.");
        } else if (step.key().startsWith("a4_")) {
            say(sp, "Killua se ha puesto pálido al mirar hacia allí. Killua no se pone pálido.");
        } else {
            say(sp, "¡Greed Island! Mi padre hizo ese juego. Disfrútalo, y no dejes de entrenar.");
        }
        say(sp, "§7" + step.text());
    }

    private static void say(ServerPlayer sp, String s) {
        sp.sendSystemMessage(Component.literal("§a[Gon] §f" + s));
    }

    private static void advance(ServerPlayer sp, INenCapability cap, int stage, String newContact) {
        if (cap.getStoryStage() >= stage) return;
        cap.setStoryStage(stage);
        NenCapabilityProvider.sync(sp);
        if (newContact != null) {
            sp.sendSystemMessage(Component.literal("§b[Teléfono] §fNuevo contacto desbloqueado: §e" + newContact));
        }
    }
}
