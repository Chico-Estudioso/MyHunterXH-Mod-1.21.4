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

    private NenCombatBar() {}

    public static boolean isActive() { return active; }
    public static void setActive(boolean value) {
        active = value;
        if (!active) stopCharge();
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
}
