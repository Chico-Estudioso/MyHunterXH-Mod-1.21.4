package com.myhunterxh.boss;

/**
 * Modo de un combate de jefe.
 *
 * <ul>
 *   <li>{@link #NORMAL}: en Greed Island, versión <b>nerfeada</b> (mid-game). Progresión de una sola
 *       vez por jefe; al vencer al último se desbloquea la Pórpora.</li>
 *   <li>{@link #EMPOWERED}: en la Pórpora, los jefes a <b>máximo poder</b> (mid/late-game). Rejugable
 *       sin límite y con recompensas mayores.</li>
 * </ul>
 */
public enum BossMode {
    NORMAL,
    EMPOWERED
}
