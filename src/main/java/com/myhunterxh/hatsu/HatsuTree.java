package com.myhunterxh.hatsu;

import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;

import java.util.Arrays;
import java.util.List;

/** Qué tipos salen en el árbol de Hatsu. Lo que hace falta para aprender está en {@link com.myhunterxh.mentor.Learning}. */
public final class HatsuTree {

    private HatsuTree() {}

    /** El suyo, los que tiene al alcance en el hexágono y los de cualquier instructor que ya le haya abierto su rama. */
    public static List<NenType> accessibleTypes(INenCapability cap) {
        NenType mine = cap == null ? NenType.UNKNOWN : cap.getNenType();
        if (mine == NenType.UNKNOWN) return List.of();
        return Arrays.stream(NenType.values()).filter(t -> t != NenType.UNKNOWN)
                .filter(t -> mine.hexDistance(t) <= Bonds.reach(mine)
                        || HatsuUmbrellas.forType(t).stream().anyMatch(u -> cap.hasUnlockedUmbrella(u.id()))).toList();
    }
}
