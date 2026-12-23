package com.myhunterxh.client;

/**
 * Estado (solo cliente) de la barra de combate de Hatsu. Cuando esta activa, la hotbar
 * pasa a "modo Nen": las teclas 1-8 lanzan el hatsu equipado en esa ranura en vez de
 * cambiar de objeto, y el HUD pinta la barra de Hatsus sobre la hotbar.
 *
 * <p>Tambien guarda el estado de CARGA: mientras se mantiene pulsada la tecla de una
 * tecnica cargable, {@code chargingSlot} apunta a su ranura y {@code chargeTicks} sube
 * hasta {@code chargeMax}; al soltar se lanza con esa carga.
 */
public final class NenCombatBar {

    private static boolean active = false;
    private static int chargingSlot = -1;
    private static int chargeTicks = 0;
    private static int chargeMax = 0;
    // Estado de casteo (canalizada / tiempo de conjuro) para pintar la barra de casteo.
    private static int castingSlot = -1;
    private static int castTicks = 0;
    private static int castMax = 0;
    private static boolean castChanneled = false;
    // Técnica de dos toques preparada, a la espera del segundo (reflejo del servidor para el HUD).
    private static String armedId = "";
    private static int armedTicks = 0;
    private static int armedMax = 0;

    private NenCombatBar() {}

    public static boolean isActive() { return active; }
    public static void setActive(boolean value) {
        active = value;
        if (!active) { stopCharge(); stopCast(); }
    }
    public static void toggle() { setActive(!active); }

    public static boolean isCharging() { return chargingSlot >= 0; }
    public static int chargingSlot() { return chargingSlot; }
    public static int chargeTicks() { return chargeTicks; }
    public static int chargeMax() { return chargeMax; }

    /** Fraccion de carga 0..1 (0 si no se esta cargando). */
    public static float chargePct() {
        return (chargingSlot >= 0 && chargeMax > 0)
                ? Math.min(1.0F, chargeTicks / (float) chargeMax) : 0.0F;
    }

    public static void startCharge(int slot, int max) {
        chargingSlot = slot;
        chargeMax = Math.max(1, max);
        chargeTicks = 0;
    }

    public static void tickCharge() {
        if (chargingSlot >= 0 && chargeTicks < chargeMax) chargeTicks++;
    }

    /** Detiene la carga y devuelve los ticks acumulados (0 si no habia carga). */
    public static int stopCharge() {
        int t = chargingSlot >= 0 ? chargeTicks : 0;
        chargingSlot = -1;
        chargeTicks = 0;
        chargeMax = 0;
        return t;
    }

    // ── Casteo (canalizada / tiempo de conjuro) ──────────────────────────────
    // Reflejo en cliente del estado de casteo solo para el HUD; el servidor es autoritativo.

    public static boolean isCasting() { return castingSlot >= 0; }
    public static int castingSlot() { return castingSlot; }
    public static boolean isCastChanneled() { return castChanneled; }

    /** Fraccion de casteo 0..1 (para la barra). En canalizadas sin tope se queda al 100%. */
    public static float castPct() {
        if (castingSlot < 0 || castMax <= 0) return 0.0F;
        return Math.min(1.0F, castTicks / (float) castMax);
    }

    /** Arranca el reflejo del casteo. {@code channeled}=true para CHANNELED, false para CAST_TIME. */
    public static void startCast(int slot, int max, boolean channeled) {
        castingSlot = slot;
        castMax = Math.max(1, max);
        castTicks = 0;
        castChanneled = channeled;
    }

    public static void tickCast() {
        if (castingSlot >= 0 && castTicks < castMax) castTicks++;
    }

    /** True si una tecnica CAST_TIME ya alcanzo su tiempo de conjuro (el servidor la dispara sola). */
    public static boolean castReachedFull() {
        return castingSlot >= 0 && !castChanneled && castTicks >= castMax;
    }

    // ── Técnicas de dos toques ───────────────────────────────────────────────

    /** El servidor avisa: preparada durante {@code ticks}, o suelta si es 0. */
    public static void setArmed(String id, int ticks) {
        boolean on = id != null && !id.isEmpty() && ticks > 0;
        armedId = on ? id : "";
        armedTicks = on ? ticks : 0;
        armedMax = armedTicks;
    }

    public static void clearArmed() { setArmed("", 0); }

    /** Una vez por tick de cliente: baja la cuenta atrás. */
    public static void tickArmed() {
        if (armedTicks > 0 && --armedTicks == 0) clearArmed();
    }

    public static boolean isArmed() { return armedTicks > 0; }
    public static boolean isArmed(String id) { return armedTicks > 0 && armedId.equals(id); }
    public static String armedId() { return armedId; }
    public static int armedTicks() { return armedTicks; }

    /** Tiempo que queda para el segundo toque, de 1 a 0. */
    public static float armedPct() {
        return armedMax > 0 ? armedTicks / (float) armedMax : 0.0F;
    }

    public static void stopCast() {
        castingSlot = -1;
        castTicks = 0;
        castMax = 0;
        castChanneled = false;
    }
}
