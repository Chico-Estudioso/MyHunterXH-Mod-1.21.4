package com.myhunterxh.hatsu;

/**
 * Modo de casteo de una tecnica Hatsu. Adaptacion al sistema de Nen del concepto de "cast type"
 * de Iron's Spells &amp; Spellbooks (MIT), con nombres y semantica propios:
 * <ul>
 *   <li>{@link #INSTANT}: se lanza al instante al pulsar (efecto en {@code execute}).</li>
 *   <li>{@link #CHARGE}: se mantiene pulsada para cargar y se lanza al soltar, escalada por la
 *       fraccion de carga ({@code executeCharged}). Equivale al "charge" original.</li>
 *   <li>{@link #CHANNELED}: canalizada — mientras se mantiene pulsada aplica su efecto cada tick
 *       ({@code onChannelTick}) y drena aura por tick; termina al soltar o al quedarse sin aura.
 *       Adapta el "continuous" de Iron's.</li>
 *   <li>{@link #CAST_TIME}: invocacion con tiempo de conjuro — al pulsar arranca una barra que se
 *       llena durante {@code castTimeTicks()}; el efecto ({@code execute}) se dispara al completarse.
 *       Soltar antes de tiempo la cancela. Adapta el "long" de Iron's.</li>
 * </ul>
 */
public enum HatsuCastMode {
    INSTANT,
    CHARGE,
    CHANNELED,
    CAST_TIME
}
