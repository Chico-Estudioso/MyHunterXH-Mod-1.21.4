package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;

/**
 * Fuentes de XP de Cazador ligadas al uso del Nen (Fase 8, Capa A):
 * <ul>
 *   <li><b>Por dano de Nen</b>: XP proporcional al dano canalizado, limitado por un
 *       presupuesto (reserva) que se gasta y se rellena solo, para evitar farmeo.</li>
 *   <li><b>Por mantener tecnicas</b>: goteo de XP mientras se sostiene Ren/Ken/En (su
 *       coste de aura ya limita el abuso).</li>
 * </ul>
 * Toda la logica es de servidor.
 */
public final class NenXp {

    private NenXp() {}

    /** Tope del presupuesto de XP por dano de Nen (de config). */
    public static int damageBudgetCap() {
        return NenConfig.COMMON.xpNenDamageCap.get();
    }

    /** XP de presupuesto disponible ahora mismo (cap - consumido). */
    public static int availableDamageBudget(INenCapability cap) {
        return Math.max(0, damageBudgetCap() - cap.getNenXpSpent());
    }

    /**
     * Concede XP por dano de Nen dentro del presupuesto disponible. Devuelve el XP
     * efectivamente concedido (0 si no quedaba presupuesto o el dano era nulo).
     */
    public static int grantFromDamage(INenCapability cap, float damage) {
        if (damage <= 0.0F) return 0;
        int available = availableDamageBudget(cap);
        if (available <= 0) return 0;
        int intended = Math.round(damage * NenConfig.COMMON.xpNenDamagePerPoint.get().floatValue());
        int grant = Math.min(intended, available);
        if (grant <= 0) return 0;
        cap.addHunterXP(grant);
        cap.addNenXpSpent(grant);
        NenProgression.recalculate(cap);
        return grant;
    }

    /** XP por lanzar un Hatsu: solo peleando. Soltarlos al aire no enseña nada. */
    public static void grantFromHatsu(INenCapability cap) {
        if (com.myhunterxh.hatsu.custom.CustomHatsuCast.isInCombat(cap)) cap.addHunterXP(NenConfig.COMMON.xpHatsuUse.get());
    }

    /** Rellena el presupuesto consumido (llamar una vez por segundo). True si cambio. */
    public static boolean tickRefill(INenCapability cap) {
        if (cap.getNenXpSpent() <= 0) return false;
        cap.addNenXpSpent(-NenConfig.COMMON.xpNenDamageRefillPerSecond.get());
        return true;
    }

    /** True si el jugador esta sosteniendo una tecnica de aura (Ren/Ken/Ryu/En). */
    public static boolean isSustaining(INenCapability cap) {
        NenTechnique t = cap.getActiveTechnique();
        return t == NenTechnique.REN || t == NenTechnique.KEN
                || t == NenTechnique.RYU || cap.isEnActive();
    }

    /**
     * Concede XP por mantener tecnicas de aura en el intervalo configurado. Devuelve true
     * si se concedio XP en este tick (para sincronizar).
     */
    public static boolean tickSustain(INenCapability cap, int tickCount) {
        int interval = NenConfig.COMMON.xpSustainIntervalTicks.get();
        if (interval <= 0 || tickCount % interval != 0) return false;
        if (!isSustaining(cap)) return false;
        int amount = NenConfig.COMMON.xpSustainPerInterval.get();
        if (amount <= 0) return false;
        cap.addHunterXP(amount);
        NenProgression.recalculate(cap);
        return true;
    }
}
