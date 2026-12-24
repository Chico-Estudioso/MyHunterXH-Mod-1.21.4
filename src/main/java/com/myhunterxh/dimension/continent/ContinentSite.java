package com.myhunterxh.dimension.continent;

import com.myhunterxh.dimension.island.IslandShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Lugares fijos del mundo exterior: las Puertas, el campamento y, en cada distrito, un faro, tres sellos, la guarida de su
 * Calamidad y una maravilla. Sin clases de Minecraft.
 */
public final class ContinentSite {

    public enum Kind {
        GATE(0, 1, 92, 170),
        CAMP(26, 34, 34, 30),
        BEACON(9, 26, 14, 34),
        SEAL(9, 22, 14, 24),
        LAIR(62, 60, 72, 90),
        WONDER(0, 1, 127, 190),
        SEALED_GATE(0, 1, 60, 120);

        private final int radius;
        private final double slope;
        /** Hasta dónde llega lo construido, a los lados y hacia arriba. */
        public final int reach;
        public final int height;

        Kind(int radius, double slope, int reach, int height) {
            this.radius = radius;
            this.slope = slope;
            this.reach = reach;
            this.height = height;
        }
    }

    /** Cuánto baja lo construido por debajo del suelo. */
    public static final int DEPTH = 62;

    private static final List<ContinentSite> LIST = new ArrayList<>();

    public static final ContinentSite GATE = add("puertas", Kind.GATE, Realm.CONFIN, 90, ContinentShape.GATE, ContinentShape.SEA);
    public static final ContinentSite CAMP = add("campamento", Kind.CAMP, Realm.UMBRAL, 90, ContinentShape.BAY + ContinentShape.BAY_RADIUS + 26, 66);

    static {
        // Faro (ángulo, distancia), tres sellos, guarida y maravilla. En el Umbral el faro es el del campamento.
        district(Realm.UMBRAL, null, new int[]{74, 4_750, 92, 5_500, 107, 4_700}, null, 83, 5_050);
        district(Realm.TIERRA_ROJA, new int[]{126, 5_000}, new int[]{140, 5_900, 152, 4_500, 166, 5_500}, new int[]{153, 5_300}, 137, 5_050);
        district(Realm.DUNAS, new int[]{189, 4_800}, new int[]{198, 5_800, 211, 4_650, 226, 5_500}, new int[]{213, 5_350}, 203, 5_150);
        district(Realm.SELVA, new int[]{248, 5_000}, new int[]{256, 5_850, 271, 4_600, 286, 5_500}, new int[]{273, 5_250}, 261, 5_150);
        district(Realm.GRIETA, new int[]{309, 4_800}, new int[]{317, 5_800, 331, 4_550, 345, 5_500}, new int[]{333, 5_200}, 322, 5_100);
        district(Realm.BLANCO, new int[]{9, 4_900}, new int[]{17, 5_800, 31, 4_700, 46, 5_600}, new int[]{34, 5_300}, 22, 5_150);
        // Tras la Segunda Muralla solo hay, de momento, la puerta sellada y la maravilla.
        outer(Realm.FRAGUAS, 120, 104, 7_900);
        outer(Realm.MAR_COLGANTE, 240, 222, 7_800);
        outer(Realm.TIERRA_VIVA, 0, 18, 7_900);
    }

    private static final ContinentSite[] ALL = LIST.toArray(ContinentSite[]::new);

    public final String id;
    public final Kind kind;
    public final Realm realm;
    /** Cuál de los tres sellos es, o 0. */
    public final int index;
    public final int x;
    public final int z;
    /** Primera altura libre: donde se pisa. */
    public final int floor;
    /** Radio de terreno llano, y en cuántos bloques se une con lo de alrededor. */
    final int radius;
    final double slope;

    private ContinentSite(String id, Kind kind, Realm realm, int index, double angle, double distance, int floor) {
        this.id = id;
        this.kind = kind;
        this.realm = realm;
        this.index = index;
        this.x = IslandShape.CENTER_X + (int) Math.round(Math.cos(Math.toRadians(angle)) * distance);
        this.z = IslandShape.CENTER_Z + (int) Math.round(Math.sin(Math.toRadians(angle)) * distance);
        // Las maravillas se adaptan al terreno, menos el Árbol Caído: un tronco recto necesita sitio.
        boolean fallen = kind == Kind.WONDER && realm == Realm.UMBRAL;
        this.radius = fallen ? 118 : kind.radius;
        this.slope = fallen ? 70 : kind.slope;
        this.floor = floor > 0 ? floor : Math.max(ContinentShape.SEA + 2, (int) Math.ceil(ContinentShape.natural(x, z)));
    }

    private static ContinentSite add(String id, Kind kind, Realm realm, double angle, double distance, int floor) {
        ContinentSite site = new ContinentSite(id, kind, realm, 0, angle, distance, floor);
        LIST.add(site);
        return site;
    }

    private static void district(Realm realm, int[] beacon, int[] seals, int[] lair, double wonderAngle, int wonderDistance) {
        if (beacon != null) add("faro_" + realm.id, Kind.BEACON, realm, beacon[0], beacon[1], 0);
        for (int i = 0; i < 3; i++) {
            LIST.add(new ContinentSite("sello_" + realm.id + "_" + (i + 1), Kind.SEAL, realm, i, seals[i * 2], seals[i * 2 + 1], 0));
        }
        // La guarida de la Grieta está en el fondo de una sima.
        if (lair != null) add("guarida_" + realm.id, Kind.LAIR, realm, lair[0], lair[1], realm == Realm.GRIETA ? 72 : 0);
        add("maravilla_" + realm.id, Kind.WONDER, realm, wonderAngle, wonderDistance, 0);
    }

    private static void outer(Realm realm, double gateAngle, double angle, int distance) {
        LIST.add(sealedGate(realm, gateAngle));
        add("maravilla_" + realm.id, Kind.WONDER, realm, angle, distance, realm == Realm.MAR_COLGANTE ? 206 : 0);
    }

    /** La muralla no es un círculo perfecto: la puerta se busca andando hacia fuera hasta dar con ella. */
    private static ContinentSite sealedGate(Realm realm, double angle) {
        int distance = 5_600;
        while (distance < 7_600 && ContinentShape.realmAt(IslandShape.CENTER_X + Math.cos(Math.toRadians(angle)) * distance,
                IslandShape.CENTER_Z + Math.sin(Math.toRadians(angle)) * distance) != Realm.MURALLA) distance += 4;
        return new ContinentSite("puerta_" + realm.id, Kind.SEALED_GATE, Realm.MURALLA, 0, angle, distance - 20, 0);
    }

    public String key() { return "site.myhunterxh." + id; }

    public double distance(double px, double pz) { return Math.hypot(px - x, pz - z); }

    public static List<ContinentSite> all() { return LIST; }

    /** Los que allanan el terreno al pasar por él. */
    static ContinentSite[] array() { return ALL; }

    public static ContinentSite byId(String id) {
        for (ContinentSite s : ALL) if (s.id.equals(id)) return s;
        return null;
    }

    /** El lugar de esta clase en un distrito (el primero, si hay varios), o null. */
    public static ContinentSite of(Realm realm, Kind kind) {
        for (ContinentSite s : ALL) if (s.realm == realm && s.kind == kind) return s;
        return null;
    }

    /** Si ahí hay algo construido, más {@code margin}: que no crezca un árbol en medio. */
    static boolean occupied(double px, double pz, double margin) {
        for (ContinentSite s : ALL) {
            double reach = s.kind != Kind.WONDER ? s.kind.reach : s.radius > 0 ? s.radius : 64;
            if (s.distance(px, pz) <= reach + margin) return true;
        }
        return false;
    }

    /** El lugar en cuya parte construida, más {@code margin}, cae el punto; o null. */
    public static ContinentSite near(double px, double pz, double margin) {
        for (ContinentSite s : ALL) if (s.distance(px, pz) <= s.kind.reach + margin) return s;
        return null;
    }
}
