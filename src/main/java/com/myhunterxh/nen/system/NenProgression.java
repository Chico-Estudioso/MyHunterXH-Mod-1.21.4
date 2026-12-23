package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;

/**
 * Progresion del Cazador: nivel (1-100), rango por XP, maxAura y multiplicador de
 * regeneracion por tramo de nivel, y memoria muscular por habilidad.
 */
public final class NenProgression {

    private NenProgression() {}

    /**
     * Deriva el nivel de Cazador (1-100) a partir del XP. Curva cuadratica suave:
     * el nivel n requiere ~ n^2 * 4 XP, de modo que el nivel 100 cae cerca de 40000 XP
     * (umbral de Elite ★5).
     */
    public static int levelFromXp(int xp) {
        if (xp <= 0) return 1;
        int level = (int) Math.floor(Math.sqrt(xp / 4.0)) + 1;
        return Math.max(1, Math.min(100, level));
    }

    /** XP minima para estar en {@code level}. Es la inversa de {@link #levelFromXp}. */
    public static int xpForLevel(int level) {
        int below = Math.max(1, Math.min(100, level)) - 1;
        return below * below * 4;
    }

    /**
     * maxAura base segun el nivel (1-100), curva <b>continua</b> sin saltos por tramo:
     * {@code base + (nivel-1) * por_nivel}. Con los valores por defecto va de ~100 (nivel 1)
     * a ~525 (nivel 100) de forma lineal. No incluye especializacion, esencias ni talisman.
     */
    public static float maxAuraForLevel(int level) {
        NenConfig cfg = NenConfig.COMMON;
        int lvl = Math.max(1, Math.min(100, level));
        return cfg.progressionMaxAuraBase.get().floatValue()
                + (lvl - 1) * cfg.progressionMaxAuraPerLevel.get().floatValue();
    }

    /** Multiplicador de regeneracion base segun el tramo de nivel. */
    public static float regenMultiplierForLevel(int level) {
        if (level <= 10) return 1.0F;
        if (level <= 25) return 1.2F;
        if (level <= 50) return 1.5F;
        if (level <= 75) return 1.8F;
        return 2.2F;
    }

    /**
     * Multiplicador de coste por memoria muscular segun los usos acumulados:
     * 1-50 -> 1.0, 51-200 -> 0.85, 201-500 -> 0.70, 500+ -> 0.60.
     */
    public static float muscleMemoryMultiplier(int uses) {
        if (uses <= 50) return 1.0F;
        if (uses <= 200) return 0.85F;
        if (uses <= 500) return 0.70F;
        return 0.60F;
    }

    /**
     * Recalcula nivel, rango y maxAura de la capability tras un cambio de XP.
     * Aplica el bonus permanente +50 de la especializacion Grandioso (6).
     */
    public static void recalculate(INenCapability cap) {
        int level = levelFromXp(cap.getHunterXP());
        cap.setHunterLevel(level);
        cap.setHunterRank(HunterRank.fromXp(cap.getHunterXP(), cap.isNenUnlocked()));

        // Curva continua: maxAuraForLevel ya incorpora el crecimiento por nivel (sin saltos).
        float maxAura = maxAuraForLevel(level);
        if (cap.getHunterSpecialization() == 6) {
            maxAura += 50.0F;
        }
        // Bonus permanente acumulado con Esencias de Nen (Fase 8).
        maxAura += cap.getBonusMaxAura();
        // Bonus del talisman de Nen sintonizado (escalado por afinidad de tipo).
        maxAura += TalismanAttributes.maxAuraBonus(cap);
        // Mejoras "Reserva de Aura" del árbol de Hatsu (skill-tree).
        maxAura += com.myhunterxh.hatsu.umbrella.HatsuUpgrades.bonusMaxAura(cap);
        // Atributo Aura.
        maxAura *= HunterAttributes.maxAuraMult(cap);
        // Ren activo amplia temporalmente el pool de aura.
        if (cap.getRenActiveTicks() > 0) {
            maxAura *= NenConfig.COMMON.renBoostMultiplier.get().floatValue();
        }
        // Ojo de Aura con los nodos abiertos.
        maxAura *= AuraEye.maxAuraMult(cap);
        cap.setMaxAura(maxAura);
    }

    /** XP que otorga matar un mob segun el estado de Nen del cazador. */
    public static int xpForKill(boolean nenActive, boolean renActive) {
        if (renActive) return NenConfig.COMMON.xpKillRen.get();
        if (nenActive) return NenConfig.COMMON.xpKillNen.get();
        return NenConfig.COMMON.xpKillNoNen.get();
    }

    /**
     * Multiplicador de dano de Nen que aporta el nivel de Cazador. Se aplica ENCIMA del
     * dano ya calculado (Ko, Ren, imbue): a mayor nivel, mas pega el Nen. Crece de forma
     * lineal por nivel con un techo configurable. Nivel 1 -> x1.0; nivel 50 con los
     * valores por defecto -> x1.98; topado en x(1 + nen_damage_max).
     */
    public static float nenDamageScale(int level) {
        float perLevel = NenConfig.COMMON.progressionNenDamagePerLevel.get().floatValue();
        float max = NenConfig.COMMON.progressionNenDamageMax.get().floatValue();
        float bonus = Math.min(max, Math.max(0, level - 1) * perLevel);
        return 1.0F + bonus;
    }

    /**
     * XP que falta para alcanzar el siguiente rango de estrellas, o -1 si ya es el maximo.
     * Util para mostrar requisitos de progresion en la Tarjeta de Cazador.
     */
    public static int xpToNextRank(INenCapability cap) {
        int threshold = cap.getHunterRank().xpToNext();
        if (threshold < 0) return -1;
        return Math.max(0, threshold - cap.getHunterXP());
    }
}
