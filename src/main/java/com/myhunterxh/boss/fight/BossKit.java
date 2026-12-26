package com.myhunterxh.boss.fight;

import com.myhunterxh.nen.NenTechnique;

import java.util.ArrayList;
import java.util.List;

/**
 * Cómo pelea un jefe: sus ataques, a qué distancia le gusta estar, cuándo cambia de fase y lo que tenga de suyo. Se crea
 * uno nuevo por combate, así que puede guardar estado.
 */
public abstract class BossKit {

    private final List<Move> moves = new ArrayList<>();
    final double near, far, speed;
    final int color;

    /**
     * @param near  más cerca que esto, se aparta
     * @param far   más lejos que esto, se acerca
     * @param speed velocidad de movimiento
     * @param color color de su aura en partículas y proyectiles
     */
    protected BossKit(double near, double far, double speed, int color) {
        this.near = near;
        this.far = far;
        this.speed = speed;
        this.color = color;
    }

    /** Añade un ataque. Los ticks de aviso y de abertura son los de la primera fase en Greed Island. */
    protected final Move move(String id, int windup, int recover, int cooldown) {
        Move m = new Move(id, windup, recover, cooldown);
        moves.add(m);
        return m;
    }

    public final List<Move> moves() {
        return moves;
    }

    /** Los que se pueden chocar con un Hatsu. */
    public final List<String> clashes() { return moves.stream().filter(m -> m.clash > 0).map(m -> m.id).toList(); }

    /** Partes de vida a las que cambia de fase, de mayor a menor. */
    public float[] phases() {
        return new float[]{0.5F};
    }

    public final double speed() {
        return speed;
    }

    /** Tamaño del cuerpo. */
    public double scale() {
        return 1.0;
    }

    /** En cada tick, haga lo que haga. */
    protected void tick(BossBrain b) {}

    protected void onPhase(BossBrain b, int phase) {}

    /** Un golpe del jugador, antes de restar vida. Devuelve lo que entra. */
    protected float onHurt(BossBrain b, float amount) {
        return amount;
    }

    /** Lo que enseña su barra de vida, de 0 a 1. */
    protected float shownHealth(BossBrain b) { return b.health(); }

    /** Postura del jugador que ya se sabe y aguanta mejor, o NONE. */
    protected NenTechnique knows(BossBrain b) {
        return NenTechnique.NONE;
    }

    /** Han golpeado a una copia suya. */
    protected void onDecoyHit(BossBrain b, net.minecraft.world.entity.Entity decoy) {}

    public static BossKit of(String bossId) {
        return switch (bossId) {
            case "illumi" -> new IllumiKit();
            case "hisoka" -> new HisokaKit();
            case "razor" -> new RazorKit();
            case "pouf" -> new PoufKit();
            case "uvogin" -> new UvoginKit();
            case "neferpitou" -> new NeferpitouKit();
            case "meruem" -> new MeruemKit();
            default -> throw new IllegalArgumentException("Jefe sin forma de pelear: " + bossId);
        };
    }
}
