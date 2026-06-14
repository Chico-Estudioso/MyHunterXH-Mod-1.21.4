package com.myhunterxh.phone;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Llamadas a Netero desde el Teléfono (rework de mentores). Netero te presenta a un mentor
 * principiante de tu tipo de Nen (te da su contacto). Los tiers superiores se desbloquearán en
 * sub-PRs posteriores cuando reúnas suficientes mentores/lealtad.
 */
public final class NeteroStory {

    private NeteroStory() {}

    public static void call(ServerPlayer sp) {
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (cap.getStoryStage() < NenConfig.COMMON.phoneNeteroStoryStage.get()) {
            say(sp, "Aún no estás listo. Sigue progresando y vuelve a llamarme.");
            return;
        }
        NenType type = cap.getNenType();
        MentorRoster.Entry e = MentorRoster.beginner(type);
        if (e == null) {
            say(sp, "Primero revela tu tipo de Nen con la Copa con Hoja.");
            return;
        }
        if (cap.getMentorContacts().contains(e.id())) {
            say(sp, "Ya te presenté a " + e.display() + ". Llámalo desde tu Teléfono cuando quieras.");
            return;
        }
        cap.addMentorContact(e.id());
        NenCapabilityProvider.sync(sp);
        say(sp, "Te presento a " + e.display() + ", un mentor " + type.getDisplayName()
                + ". Tienes su contacto: llámalo desde el Teléfono y vendrá a entrenarte.");
    }

    private static void say(ServerPlayer sp, String s) {
        sp.sendSystemMessage(Component.literal("§6[Netero] §f" + s));
    }
}
