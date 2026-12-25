package com.myhunterxh.expedition;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.fusion.Fusions;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.custom.CustomHatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;

/**
 * El voto con el que empieza el tercer acto: hasta comer el fruto solo responden la habilidad nata, las técnicas base y los tres
 * Hatsus propios. Lo que enseñan los instructores se puede aprender, pero duerme. A cambio, lo propio pega más.
 * Se hace una sola vez, al renacer por segunda vez.
 */
public enum Vow {
    NONE, SWORN, KEPT;

    /** ¿Lo tiene hecho y sin cumplir? */
    public boolean isSworn() { return this == SWORN && NenConfig.COMMON.vow.get(); }

    /** ¿Lo cumplió? */
    public boolean isKept() { return this == KEPT; }

    /** Lo que se multiplica el golpe de un Hatsu propio. */
    public float strength() { return isSworn() ? NenConfig.COMMON.vowStrength.get().floatValue() : 1.0F; }

    /** ¿Duerme esta técnica por el voto, o porque ahora mismo va fundido con una bestia? */
    public static boolean sleeps(INenCapability cap, HatsuTechnique tech) {
        return cap.fusion().isFused() || cap.expedition().vow().isSworn() && !(tech instanceof CustomHatsuTechnique);
    }

    /** Lo que se le dice a quien intenta lanzar una que duerme. */
    public static String why(INenCapability cap) { return cap.fusion().isFused() ? Fusions.ASLEEP : "expedition.myhunterxh.vow.asleep"; }

    static Vow byName(String name) {
        for (Vow v : values()) if (v.name().equals(name)) return v;
        return NONE;
    }
}
