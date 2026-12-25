package com.myhunterxh.nameless;

import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.server.level.ServerPlayer;

/** Entrega los títulos que se acaban de ganar. */
final class Honors {

    private Honors() {}

    static void check(ServerPlayer p) {
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        for (Honor h : Honor.values()) {
            if (h.isEarned(state) && state.own(h.id)) p.sendSystemMessage(NamelessTrip.tr("title_won", h.label()));
        }
    }
}
