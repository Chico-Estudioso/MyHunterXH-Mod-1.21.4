package com.myhunterxh.client;

/**
 * Estado (solo cliente) de la barra de combate de Hatsu. Cuando esta activa, la hotbar
 * pasa a "modo Nen": las teclas 1-8 lanzan el hatsu equipado en esa ranura en vez de
 * cambiar de objeto, y el HUD pinta la barra de Hatsus sobre la hotbar.
 */
public final class NenCombatBar {

    private static boolean active = false;

    private NenCombatBar() {}

    public static boolean isActive() { return active; }
    public static void setActive(boolean value) { active = value; }
    public static void toggle() { active = !active; }
}
