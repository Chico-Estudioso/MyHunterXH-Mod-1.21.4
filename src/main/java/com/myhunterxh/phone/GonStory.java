package com.myhunterxh.phone;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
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
    private static int neteroReadyLevel() {
        return NenConfig.COMMON.phoneHisokaUnlockLevel.get() * 2;
    }

    public static void call(ServerPlayer sp) {
        INenCapability cap = NenCapabilityProvider.get(sp);
        int stage = cap.getStoryStage();
        String msg;

        if (!cap.isNenUnlocked() || cap.getNenType() == NenType.UNKNOWN) {
            msg = "Primero necesitas descubrir tu tipo de Nen. Usa la Copa con Hoja.";
        } else if (cap.getLearnedHatsu().isEmpty()) {
            msg = "Encuentra a un mentor. Los he visto cerca de los Puestos de Cazadores.";
            advance(sp, cap, 1, null);
        } else if (cap.getMissionsCompleted() == 0) {
            msg = "Gana experiencia. Los contratos del tablón son un buen comienzo.";
            advance(sp, cap, 2, null);
        } else if (cap.getHunterLevel() < neteroReadyLevel()) {
            msg = "Hay alguien que quiere ponerte a prueba. Te paso el contacto de Hisoka.";
            advance(sp, cap, 3, "Hisoka");
        } else {
            msg = "Ya estás listo para hablar con Netero. Te he enviado su contacto.";
            advance(sp, cap, NenConfig.COMMON.phoneNeteroStoryStage.get(), "Netero");
        }

        sp.sendSystemMessage(Component.literal("§a[Gon] §f" + msg));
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
