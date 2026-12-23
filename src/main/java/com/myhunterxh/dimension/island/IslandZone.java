package com.myhunterxh.dimension.island;

/**
 * Zonas de la isla de Pórpora, en el orden en que se abren. Sin clases de Minecraft: la comparten el generador, el
 * servidor y el mapa del cliente.
 */
public enum IslandZone {
    //          ángulo  jefe que la abre  altura  relieve  anchura de costa
    PRADERA("pradera",     90, "",           71,   6, 130),
    BOSQUE("bosque",      150, "illumi",     79,  15,  90),
    SIERRA("sierra",      210, "hisoka",    104,  78,  70),
    COSTA("costa",        270, "razor",      70,   9, 260),
    PANTANO("pantano",    330, "pouf",       63,   3, 120),
    ALTIPLANO("altiplano", 30, "uvogin",    112,   5,  45),
    /** Donde está el Palacio (arco 4). De momento, cerrado siempre. */
    CENTRO("centro",       -1, null,        146,   0,   1);

    private static final IslandZone[] SECTORS = {PRADERA, BOSQUE, SIERRA, COSTA, PANTANO, ALTIPLANO};

    public final String id;
    /** Centro de su sector en grados (0 = este, 90 = sur), o -1 si no es un sector. */
    public final int angle;
    /** Jefe de Greed Island que hay que vencer para entrar. Vacío = abierta; null = cerrada. */
    public final String boss;
    final double base;
    final double relief;
    final double shore;

    IslandZone(String id, int angle, String boss, double base, double relief, double shore) {
        this.id = id;
        this.angle = angle;
        this.boss = boss;
        this.base = base;
        this.relief = relief;
        this.shore = shore;
    }

    /** Las seis zonas donde se juega, sin el centro. */
    public static IslandZone[] sectors() {
        return SECTORS.clone();
    }

    public String key() {
        return "zone.myhunterxh." + id;
    }

    public static IslandZone byId(String id) {
        for (IslandZone z : values()) if (z.id.equals(id)) return z;
        return null;
    }
}
