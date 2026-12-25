package com.myhunterxh.dimension.continent;

/**
 * Las partes del mundo exterior: el mar que rodea Pórpora, el Confín que lo cierra y los distritos del Continente
 * Oscuro, en dos anillos. El de dentro es el tercer acto; el de fuera espera tras la Segunda Muralla. Sin clases de
 * Minecraft: lo comparten el generador, el servidor y el mapa del cliente.
 */
public enum Realm {
    /** Pórpora y su costa: ahí manda {@code IslandZone}. */
    ISLA("isla", Belt.SEA, -1, "", 0x9C7BD0),
    MAR("mar_moebius", Belt.SEA, -1, "", 0x274B7A),
    CONFIN("confin", Belt.SEA, -1, "", 0x59566A),

    UMBRAL("umbral", Belt.INNER, 90, "", 0x4E6A62),
    TIERRA_ROJA("tierra_roja", Belt.INNER, 150, "brion", 0xB4472F),
    DUNAS("dunas_hueso", Belt.INNER, 210, "hellbell", 0xE4DCC2),
    SELVA("selva_muda", Belt.INNER, 270, "ai", 0x1F6B4E),
    GRIETA("grieta", Belt.INNER, 330, "pap", 0x7A5C8E),
    BLANCO("blanco_sin_fin", Belt.INNER, 30, "zobae", 0xE9F2F7),

    MURALLA("segunda_muralla", Belt.OUTER, -1, "", 0x3C3A46),
    FRAGUAS("fraguas", Belt.OUTER, 120, "tizne", 0x453B3A),
    MAR_COLGANTE("mar_colgante", Belt.OUTER, 240, "numa", 0x2F7F96),
    TIERRA_VIVA("tierra_viva", Belt.OUTER, 0, "nana", 0x8E3B4C),
    /** Lo que hay después: agua negra y niebla. Nadie ha vuelto de ahí. */
    BORDE("borde", Belt.OUTER, -1, "", 0x0E1626);

    public enum Belt { SEA, INNER, OUTER }

    private static final Realm[] INNER = {UMBRAL, TIERRA_ROJA, DUNAS, SELVA, GRIETA, BLANCO};
    private static final Realm[] OUTER = {FRAGUAS, MAR_COLGANTE, TIERRA_VIVA};

    public final String id;
    public final Belt belt;
    /** Centro de su sector en grados (0 = este, 90 = sur), o -1 si no es un distrito. */
    public final int angle;
    /** La Calamidad que duerme en él, o vacío. */
    public final String calamity;
    /** Color en el mapa. */
    public final int color;

    Realm(String id, Belt belt, int angle, String calamity, int color) {
        this.id = id;
        this.belt = belt;
        this.angle = angle;
        this.calamity = calamity;
        this.color = color;
    }

    /** Los seis distritos del tercer acto, en el orden en que se cruzan. */
    public static Realm[] inner() { return INNER.clone(); }

    /** Los tres de detrás de la Segunda Muralla. */
    public static Realm[] outer() { return OUTER.clone(); }

    /** Qué número de distrito es: del 1 al 6 los de dentro, del 7 al 9 los de detrás de la muralla. 0 si no es uno. */
    public int order() {
        for (int i = 0; i < INNER.length; i++) if (INNER[i] == this) return i + 1;
        for (int i = 0; i < OUTER.length; i++) if (OUTER[i] == this) return INNER.length + i + 1;
        return 0;
    }

    public boolean isDistrict() { return angle >= 0; }

    /** Tierra del Continente: del Confín hacia fuera. Aquí el aire no es para nosotros. */
    public boolean isContinent() { return ordinal() >= CONFIN.ordinal(); }

    /** El bioma que le toca. Las dos murallas comparten el suyo, y el borde del mundo es mar. */
    public String biome() {
        return this == MURALLA ? CONFIN.id : this == BORDE ? MAR.id : id;
    }

    public String key() { return "realm.myhunterxh." + id; }

    public static Realm byId(String id) {
        for (Realm r : values()) if (r.id.equals(id)) return r;
        return null;
    }
}
