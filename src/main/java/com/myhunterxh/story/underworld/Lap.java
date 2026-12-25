package com.myhunterxh.story.underworld;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.server.level.ServerPlayer;

/** Qué vuelta de la historia de las mafias se está jugando: la primera, otra más, o la de la semilla (tercer acto). */
public enum Lap {
    FIRST, AGAIN, SEED;

    public static Lap of(INenCapability cap) {
        if (cap.expedition().isSeedArc()) return SEED;
        return cap.innate().isReborn() ? AGAIN : FIRST;
    }

    static boolean isSeed(ServerPlayer p) { return of(NenCapabilityProvider.get(p)) == SEED; }
}
