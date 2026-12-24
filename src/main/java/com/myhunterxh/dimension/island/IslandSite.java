package com.myhunterxh.dimension.island;

/**
 * Lugares fijos de la isla: el santuario de llegada, las tres poblaciones, un campo de entrenamiento por zona y el
 * Palacio. El terreno se allana solo bajo cada uno. Sin clases de Minecraft.
 */
public enum IslandSite {
    //                          ángulo  distancia  radio llano  altura
    SANTUARIO("santuario", Kind.HUB, IslandZone.PRADERA,          90, 540, 20, 72),
    MERCADO("mercado", Kind.TOWN, IslandZone.PRADERA,             74, 700, 30, 70),
    PUERTO("puerto", Kind.TOWN, IslandZone.PRADERA,               99, 962, 26, 65),
    CONTRATOS("contratos", Kind.TOWN, IslandZone.BOSQUE,         134, 640, 28, 78),
    CARRERA("carrera", Kind.TRAINING, IslandZone.PRADERA,        108, 650, 10, 71),
    CACERIA("caceria", Kind.TRAINING, IslandZone.BOSQUE,         157, 720, 16, 80),
    CANTERA("cantera", Kind.TRAINING, IslandZone.SIERRA,         210, 640, 18, 112),
    PLAYA("playa", Kind.TRAINING, IslandZone.COSTA,              270, 850, 18, 65),
    CIENAGA("cienaga", Kind.TRAINING, IslandZone.PANTANO,        330, 640, 24, 64),
    CORRIENTE("corriente", Kind.TRAINING, IslandZone.ALTIPLANO,   30, 640, 18, 114),
    /** En el centro de la cumbre, que no cae justo en el centro de la isla. */
    PALACIO("palacio", Kind.PALACE, IslandZone.CENTRO,            75,  78, 60, 146);

    public enum Kind { HUB, TOWN, TRAINING, PALACE }

    public final String id;
    public final Kind kind;
    public final IslandZone zone;
    /** Posición en el mundo. */
    public final int x;
    public final int z;
    /** Radio de terreno llano y primera altura libre (donde se pisa). */
    public final int radius;
    public final int floor;
    /** En cuántos bloques se une con el terreno de alrededor. En el puerto, pocos: el agua llega al muelle. */
    final double slope;

    IslandSite(String id, Kind kind, IslandZone zone, double angle, double distance, int radius, int floor) {
        this.id = id;
        this.kind = kind;
        this.zone = zone;
        this.x = IslandShape.CENTER_X + (int) Math.round(Math.cos(Math.toRadians(angle)) * distance);
        this.z = IslandShape.CENTER_Z + (int) Math.round(Math.sin(Math.toRadians(angle)) * distance);
        this.radius = radius;
        this.floor = floor;
        this.slope = id.equals("puerto") ? 6 : 26;
    }

    public String key() {
        return "site.myhunterxh." + id;
    }

    public double distance(double px, double pz) {
        return Math.hypot(px - x, pz - z);
    }

    public static IslandSite byId(String id) {
        for (IslandSite s : values()) if (s.id.equals(id)) return s;
        return null;
    }

    /** Campo de entrenamiento de una zona, o null. */
    public static IslandSite trainingOf(IslandZone zone) {
        for (IslandSite s : values()) if (s.kind == Kind.TRAINING && s.zone == zone) return s;
        return null;
    }

    /** El lugar en cuyo radio, más {@code margin}, cae el punto; o null. */
    public static IslandSite near(double px, double pz, double margin) {
        for (IslandSite s : values()) if (s.distance(px, pz) <= s.radius + margin) return s;
        return null;
    }
}
