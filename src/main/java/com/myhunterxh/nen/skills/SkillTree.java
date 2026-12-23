package com.myhunterxh.nen.skills;

import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;

/**
 * Arbol de habilidades por nivel de Cazador. Define a partir de que nivel se
 * desbloquea cada tecnica/percepcion. No contiene logica de ejecucion, solo gates.
 */
public enum SkillTree {
    AURA_ACTIVATION("aura_activation", 1),
    TEN("ten", 5),
    REN("ren", 10),
    GYO("gyo", 15),
    ZETSU("zetsu", 20),
    IN("in", 25),
    KEN("ken", 25),
    KO("ko", 30),
    EN("en", 35),
    SHU("shu", 40),
    RYU("ryu", 50),
    HATSU("hatsu", 75),
    HATSU_ADVANCED("hatsu_advanced", 100);

    private final String serialName;
    private final int requiredLevel;

    SkillTree(String serialName, int requiredLevel) {
        this.serialName = serialName;
        this.requiredLevel = requiredLevel;
    }

    public String getSerialName() {
        return serialName;
    }

    public String nameKey() {
        return "skill.myhunterxh." + serialName;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    /** True si la capability cumple los requisitos para usar esta habilidad. */
    public boolean isUnlocked(INenCapability cap) {
        if (!cap.isNenUnlocked()) return false;
        if (cap.getHunterLevel() < requiredLevel) return false;
        // In: solo Specialists (al maximo dominio) pueden ocultar aura de objetos.
        if (this == IN && cap.getNenType() != NenType.SPECIALIST) return false;
        return true;
    }
}
