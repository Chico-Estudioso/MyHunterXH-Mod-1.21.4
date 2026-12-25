package com.myhunterxh.boss;

import net.minecraft.server.level.ServerPlayer;

/**
 * Un combate de jefe que no es ni el de Greed Island ni el de la carta: lo encarga otro (la Fila, una grieta), que dice cómo de
 * fuerte es, qué reglas cambia y qué pasa al acabar. No da los premios de siempre.
 */
public abstract class BossTerms {

    /** Por cuánto se multiplican su vida y su golpe a máximo poder. */
    public double health() { return 1; }
    public double attack() { return 1; }
    /** Lo que duran sus pausas y sus avisos: por debajo de 1, va más deprisa. */
    public double tempo() { return 1; }

    /** Daño que le hace el jugador, y que recibe de él. */
    public float dealt(ServerPlayer p, float amount) { return amount; }
    public float taken(ServerPlayer p, float amount) { return amount; }

    /** Cartas del Libro que se pueden usar. */
    public int cards(int usual) { return usual; }

    /** ¿Se cura el jugador? */
    public boolean heals() { return true; }

    /** Ante un golpe mortal: la vida con la que sigue, o 0 si cae. */
    public float rescue(ServerPlayer p) { return 0; }

    /** Cada tick de pelea. */
    public void tick(ServerPlayer p) {}

    /**
     * Ha ganado, y ya ha pasado el rato de celebrarlo. Sigue en la arena y nadie lo echa: hay que empezar otro combate o
     * llamar a {@link BossArena#goBack}.
     */
    public abstract void won(ServerPlayer p, int ticks, int cards);

    /** Ha caído o se ha ido. Ya está de vuelta donde estaba. */
    public abstract void lost(ServerPlayer p);
}
