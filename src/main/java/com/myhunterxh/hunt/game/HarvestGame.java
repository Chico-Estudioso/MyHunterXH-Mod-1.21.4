package com.myhunterxh.hunt.game;

/** Los cinco minijuegos de la caza. Cada uno sabe crear su partida. */
public enum HarvestGame {
    CORTE("corte"), PALANCA("palanca"), AGUJA("aguja"), LATIDO("latido"), NODOS("nodos");

    public final String id;

    HarvestGame(String id) { this.id = id; }

    public String key() { return "harvest.myhunterxh." + id; }

    /**
     * Una partida nueva.
     *
     * @param level  nivel de la presa: cuanto más fuerte, más difícil
     * @param steady lo que ayuda el cuchillo (0 = nada, 0.2 = las zonas buenas son un 20 % más anchas)
     */
    public MiniGame start(long seed, int level, double steady) {
        double hard = Math.max(0, Math.min(1, (level - 5) / 80.0));
        double room = 1 + Math.max(0, steady);
        return switch (this) {
            case CORTE -> new CutGame(seed, hard, room);
            case PALANCA -> new PryGame(seed, hard, room);
            case AGUJA -> new NeedleGame(seed, hard, room);
            case LATIDO -> new PulseGame(seed, hard, room);
            case NODOS -> NodesGame.create(seed, hard, room);
        };
    }
}
