package com.myhunterxh.fusion;

/**
 * Una casilla de la barra de una pareja.
 *
 * @param seconds recarga
 * @param hold    ticks que se puede mantener pulsada, o 0 si sale al pulsarla
 */
public record Skill(String id, double seconds, int hold) {

    Skill(String id, double seconds) { this(id, seconds, 0); }

    public String key() { return "fusion.myhunterxh." + id; }
    public String descKey() { return key() + ".desc"; }
}
