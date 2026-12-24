package com.myhunterxh.hunt.alpha;

/**
 * Los golpes de las alfas. Todos avisan en el suelo antes de caer.
 *
 * @see AlphaEntity#strike
 */
public enum AlphaMove {
    //      aviso  alcance mínimo y máximo  daño
    SWEEP(12, 0, 5.0, 1.0),
    SLAM(18, 0, 5.0, 1.3),
    CHARGE(18, 4, 13, 1.25),
    LEAP(20, 4, 14, 1.35),
    SPIT(16, 2, 9, 0.8),
    RING(20, 3, 9, 1.1),
    BURROW(30, 0, 16, 1.5);

    final int windup;
    final double near, far;
    final double damage;

    AlphaMove(int windup, double near, double far, double damage) {
        this.windup = windup;
        this.near = near;
        this.far = far;
        this.damage = damage;
    }

    /** Los que sabe hacer cada una. */
    static AlphaMove[] of(AlphaKind kind) {
        return switch (kind) {
            case ROACH -> new AlphaMove[] {CHARGE, SPIT, SLAM};
            case WOLF -> new AlphaMove[] {SWEEP, LEAP, CHARGE};
            case TIGER -> new AlphaMove[] {SWEEP, LEAP, SLAM};
            case TURTLE -> new AlphaMove[] {SLAM, RING, SPIT};
            case STALKER -> new AlphaMove[] {LEAP, SPIT, SWEEP};
            case WORM -> new AlphaMove[] {BURROW, SLAM, CHARGE};
        };
    }
}
