package com.myhunterxh.phone;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Llamadas a Netero desde el Teléfono (rework de mentores 4/4). Netero abre los tiers de mentores
 * de TU tipo de Nen: primero el Principiante; luego, cuando reúnes el círculo de mentores de un
 * tier (el de tu tipo + los de tus tipos adyacentes, conseguidos vía presentaciones por lealtad),
 * te da el contacto del mentor de tu tipo del tier siguiente, hasta llegar a Maestro.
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
        if (type == NenType.UNKNOWN) {
            say(sp, "Primero revela tu tipo de Nen con la Copa con Hoja.");
            return;
        }

        // Busca, de menor a mayor, el primer tier cuyo mentor de TU tipo aún no tengas.
        for (MentorRank tier : MentorRank.values()) {
            MentorRoster.Entry own = MentorRoster.mentor(type, tier);
            if (own == null) continue; // hueco del canon (p.ej. especialista avanzado): salta al siguiente
            if (cap.getMentorContacts().contains(own.id())) continue; // ya lo tienes

            // Requisito de rango de Cazador para ese tier de mentor.
            if (!tier.canTrain(cap.getHunterRank())) {
                say(sp, "Para un mentor " + tier.getSerialName() + " necesitas el rango "
                        + tier.getMinHunterRank().getDisplayName() + ". Sigue progresando.");
                return;
            }

            // A partir del Avanzado: debes haber reunido el círculo de mentores del tier anterior.
            if (tier != MentorRank.PRINCIPIANTE) {
                MentorRank prereq = MentorRank.values()[tier.ordinal() - 1];
                List<MentorRoster.Entry> circle = MentorRoster.tierCircle(type, prereq);
                long have = circle.stream().filter(e -> cap.getMentorContacts().contains(e.id())).count();
                int need = circle.size();
                if (have < need) {
                    say(sp, "Aún no. Reúne a los mentores " + prereq.getSerialName()
                            + " de tu tipo y de tus tipos adyacentes (" + have + "/" + need
                            + "). Gánate su lealtad y deja que te presenten entre ellos.");
                    return;
                }
            }

            cap.addMentorContact(own.id());
            Bestiary.discoverId(sp, own.id());
            NenCapabilityProvider.sync(sp);
            say(sp, "Te presento a " + own.display() + ", un mentor " + tier.getSerialName() + " "
                    + type.getDisplayName() + ". Tienes su contacto: llámalo desde el Teléfono.");
            return;
        }

        say(sp, "Ya te presenté a todos los mentores que conozco de tu tipo. El resto del camino es tuyo.");
    }

    private static void say(ServerPlayer sp, String s) {
        sp.sendSystemMessage(Component.literal("§6[Netero] §f" + s));
    }
}
