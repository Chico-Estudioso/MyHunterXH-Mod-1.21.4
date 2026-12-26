package com.myhunterxh.boss.fight;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Un ataque de un jefe. Todos siguen el mismo ritmo: <b>avisa</b> (la zona se pinta en el suelo y se llena), <b>cae</b>, a
 * veces <b>sigue</b> unos ticks más, y luego el jefe queda <b>abierto</b> un momento. Esa abertura es para pegarle.
 */
public final class Move {

    /** Lo que hace el cuerpo mientras avisa. El gesto con el que lo suelta va emparejado. */
    public enum Pose {
        JAB("wind_jab", "attack"), THROW("wind_throw", "hit_throw"), SLAM("wind_slam", "hit_slam"),
        CROUCH("wind_crouch", "hit_leap"), GATHER("wind_gather", "hit_release"), AIM("wind_aim", "hit_aim");

        public final String wind, hit;

        Pose(String wind, String hit) {
            this.wind = wind;
            this.hit = hit;
        }
    }

    /** Lo que pasa en cada tick después de caer. False = se acabó. */
    @FunctionalInterface
    public interface Step {
        boolean run(BossBrain b, int tick);
    }

    public final String id;
    final int windup, recover, cooldown;
    public double min = 0.0, max = 40.0;
    int phase = 1;
    double back;
    int weight = 10;
    boolean flurry;
    /** Lo que pega si pierde un choque, y si choca también después de caer. */
    double clash;
    boolean clashesOn;
    Pose pose = Pose.JAB;
    Consumer<BossBrain> cue = b -> {};
    Consumer<BossBrain> during = b -> {};
    Consumer<BossBrain> strike = b -> {};
    Step active;
    Predicate<BossBrain> when = b -> true;

    Move(String id, int windup, int recover, int cooldown) {
        this.id = id;
        this.windup = windup;
        this.recover = recover;
        this.cooldown = cooldown;
    }

    /** A qué distancia del jugador se usa. */
    public Move range(double min, double max) {
        this.min = min;
        this.max = max;
        return this;
    }

    /** Si tiene al jugador más cerca que esto, antes se aparta de un salto. */
    public Move back(double blocks) {
        this.back = blocks;
        return this;
    }

    /** Desde qué fase se usa. */
    public Move from(int phase) {
        this.phase = phase;
        return this;
    }

    public Move weight(int weight) {
        this.weight = weight;
        return this;
    }

    /** Es una ráfaga de golpes seguidos: puede chocar con la de quien va fundido. */
    public Move flurry() {
        this.flurry = true;
        return this;
    }

    /** Se le puede chocar con un Hatsu, al final del aviso. {@code stake}: lo que pega este ataque, que es de lo que te llevas una parte si pierdes. */
    public Move clash(double stake) {
        this.clash = stake;
        return this;
    }

    /** Y también mientras dura, no solo en el aviso. */
    public Move clashOn(double stake) {
        this.clashesOn = true;
        return clash(stake);
    }

    public Move pose(Pose pose) {
        this.pose = pose;
        return this;
    }

    /** Al empezar el aviso: aquí se marcan las zonas. */
    public Move cue(Consumer<BossBrain> cue) {
        this.cue = cue;
        return this;
    }

    /** En cada tick del aviso. */
    public Move during(Consumer<BossBrain> each) {
        this.during = each;
        return this;
    }

    /** Cuando cae. */
    public Move strike(Consumer<BossBrain> strike) {
        this.strike = strike;
        return this;
    }

    /** Lo que sigue después de caer, si sigue algo. */
    public Move active(Step active) {
        this.active = active;
        return this;
    }

    public Move when(Predicate<BossBrain> when) {
        this.when = when;
        return this;
    }
}
