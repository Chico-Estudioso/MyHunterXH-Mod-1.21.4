package com.myhunterxh.phone;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Presentaciones entre mentores (rework 3/4). Si tienes suficiente lealtad con un mentor, él te
 * presenta a un mentor de un tipo de Nen ADYACENTE (te da su contacto). Así amplías tu red de
 * mentores hacia tus tipos compatibles.
 */
public final class MentorIntro {

    private MentorIntro() {}

    public static void introduce(ServerPlayer sp, String mentorId) {
        INenCapability cap = NenCapabilityProvider.get(sp);
        MentorRoster.Entry from = MentorRoster.byId(mentorId);
        if (from == null || !cap.getMentorContacts().contains(mentorId)) {
            sp.sendSystemMessage(Component.literal("§cContacto de mentor no disponible."));
            return;
        }
        int need = NenConfig.COMMON.mentorLoyaltyForIntro.get();
        int have = cap.getMentorLoyalty(mentorId);
        if (have < need) {
            say(sp, from, "Aún no te conozco lo suficiente (lealtad " + have + "/" + need
                    + "). Entréname más y te presentaré a un colega.");
            return;
        }
        NenType base = MentorRoster.typeOf(mentorId);
        MentorRank rank = MentorRoster.rankOf(mentorId);
        if (base != null && rank != null) {
            for (NenType t : NenType.values()) {
                if (t == NenType.UNKNOWN || !base.isAdjacentTo(t)) continue;
                MentorRoster.Entry adj = MentorRoster.mentor(t, rank);
                if (adj != null && !cap.getMentorContacts().contains(adj.id())) {
                    cap.addMentorContact(adj.id());
                    Bestiary.discoverId(sp, adj.id());
                    NenCapabilityProvider.sync(sp);
                    say(sp, from, "Te presento a " + adj.display() + ", un mentor " + t.getDisplayName()
                            + ". Ya tienes su contacto en el Teléfono.");
                    return;
                }
            }
        }
        say(sp, from, "Ya conoces a todos los mentores de mis tipos adyacentes.");
    }

    private static void say(ServerPlayer sp, MentorRoster.Entry from, String s) {
        sp.sendSystemMessage(Component.literal("§d[" + from.display() + "] §f" + s));
    }
}
