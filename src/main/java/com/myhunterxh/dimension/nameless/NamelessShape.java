package com.myhunterxh.dimension.nameless;

import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentShape.Slab;
import com.myhunterxh.dimension.continent.Landmark;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.continent.Terrain;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.myhunterxh.dimension.ShapeNoise.chance;
import static com.myhunterxh.dimension.ShapeNoise.lerp;
import static com.myhunterxh.dimension.ShapeNoise.noise;
import static com.myhunterxh.dimension.ShapeNoise.smooth;

/**
 * El Sin Nombre: los nueve suelos del Continente repartidos en comarcas, sin fin en ninguna dirección y distinto con cada
 * semilla. Lo único fijo es el centro, donde se llega. Cada comarca tiene una grieta.
 *
 * <p>Sin clases de Minecraft. Se puede llamar desde los hilos del generador: solo guarda dónde cae cada grieta.</p>
 */
public final class NamelessShape implements Terrain {

    /** Bloques por cada punto de hondura. */
    public static final int STEP = 400;
    /** Lo que mide de lado una comarca, más o menos. */
    public static final int GRID = 760;
    /** Lo ancha que es la mezcla entre dos comarcas. */
    private static final double BLEND = 130;
    private static final int HUB = 24, HUB_SLOPE = 60, HUB_FLOOR = 94;
    /** Alrededor de la llegada no salen ecos: ahí se descansa. */
    public static final int CALM = HUB + HUB_SLOPE;
    /** Radio llano de una grieta y lo que tarda en volver al terreno. */
    public static final int RIFT = 13;
    private static final int RIFT_SLOPE = 26;

    private static final Realm[] NEAR = {Realm.UMBRAL, Realm.TIERRA_ROJA, Realm.DUNAS};
    private static final Realm[] MID = Realm.inner();
    private static final Realm[] ALL = {Realm.UMBRAL, Realm.TIERRA_ROJA, Realm.DUNAS, Realm.SELVA, Realm.GRIETA, Realm.BLANCO,
            Realm.FRAGUAS, Realm.MAR_COLGANTE, Realm.TIERRA_VIVA};

    /** Una grieta: su comarca, dónde se abre y a qué altura se pisa. */
    public record Rift(int cellX, int cellZ, int x, int z, int floor, Realm realm) {
        /** Número propio, para apuntar cuáles se han cerrado. */
        public long id() { return id(cellX, cellZ); }
        public static long id(int cellX, int cellZ) { return (long) cellX << 32 | cellZ & 0xFFFFFFFFL; }
        public int depth() { return depthAt(x, z); }
    }

    private final int salt;
    /** Qué trozo de los ruidos del Continente le toca a este mundo. */
    private final double ox, oz;
    private final Map<Long, Rift> rifts = new ConcurrentHashMap<>();

    public NamelessShape(long seed) {
        long mixed = (seed ^ seed >>> 31) * 0x9E3779B97F4A7C15L;
        this.salt = (int) (mixed >>> 33) | 1;
        this.ox = 40_000 + Math.floorMod((int) (mixed >>> 7), 1_500_000);
        this.oz = 40_000 + Math.floorMod((int) (mixed >>> 24), 1_500_000);
    }

    /** Lo hondo que es un punto. */
    public static int depthAt(double x, double z) { return (int) (Math.hypot(x, z) / STEP); }

    // ── Comarcas ──────────────────────────────────────────────────────────────

    /** Lo que se necesita saber de un punto: las nueve comarcas de alrededor, y cuál manda. */
    private final class Spot {
        final Realm[] realm = new Realm[9];
        final double[] far = new double[9];
        int best;

        Spot(double x, double z) {
            double wx = x + 130 * noise((x + ox) / 520, (z + oz) / 520, 711) + 36 * noise((x + ox) / 140, (z + oz) / 140, 713);
            double wz = z + 130 * noise((x + ox) / 520, (z + oz) / 520, 712) + 36 * noise((x + ox) / 140, (z + oz) / 140, 714);
            int cx = (int) Math.floor(wx / GRID), cz = (int) Math.floor(wz / GRID);
            for (int i = 0; i < 9; i++) {
                int gx = cx + i % 3 - 1, gz = cz + i / 3 - 1;
                realm[i] = realmOf(gx, gz);
                far[i] = Math.hypot(wx - middleX(gx, gz), wz - middleZ(gx, gz));
                if (far[i] < far[best]) best = i;
            }
        }

        Realm realm() { return realm[best]; }

        /** Cuánto falta para donde manda otra región. */
        double margin() {
            double least = 1e9;
            for (int i = 0; i < 9; i++) if (realm[i] != realm[best]) least = Math.min(least, far[i] - far[best]);
            return least;
        }
    }

    private double middleX(int gx, int gz) { return (gx + 0.2 + 0.6 * chance(gx, gz, salt + 1)) * GRID; }
    private double middleZ(int gx, int gz) { return (gz + 0.2 + 0.6 * chance(gx, gz, salt + 2)) * GRID; }

    private Realm realmOf(int gx, int gz) {
        double depth = Math.hypot(middleX(gx, gz), middleZ(gx, gz)) / STEP;
        Realm[] pool = depth < 2.4 ? NEAR : depth < 4.5 ? MID : ALL;
        return pool[(int) (chance(gx, gz, salt + 3) * pool.length)];
    }

    @Override
    public Realm realmAt(double x, double z) { return new Spot(x, z).realm(); }

    @Override
    public int salt() { return salt; }

    // ── Altura ────────────────────────────────────────────────────────────────

    @Override
    public double height(double x, double z) {
        double h = natural(x, z), hub = Math.hypot(x, z);
        if (hub < HUB + HUB_SLOPE) return lerp(hub <= HUB ? 0 : smooth((hub - HUB) / HUB_SLOPE), HUB_FLOOR, h);
        Rift r = riftNear(x, z, RIFT + RIFT_SLOPE);
        if (r == null) return h;
        double d = Math.hypot(x - r.x, z - r.z);
        return lerp(d <= RIFT ? 0 : smooth((d - RIFT) / RIFT_SLOPE), r.floor, h);
    }

    /** El terreno sin la llegada ni las grietas. */
    private double natural(double x, double z) {
        Spot at = new Spot(x, z);
        double least = at.far[at.best], margin = at.margin(), total = 0, ground = 0;
        for (Realm realm : ALL) {
            // Varias comarcas de la misma región cuentan como una: la que más pese.
            double w = 0;
            for (int i = 0; i < 9; i++) if (at.realm[i] == realm) w = Math.max(w, smooth(1 - (at.far[i] - least) / BLEND));
            if (w <= 0) continue;
            double own = ContinentShape.land(realm, x + ox, z + oz);
            // Los lagos de lava de las Fraguas no llegan a la frontera: se derramarían.
            if (realm == Realm.FRAGUAS) own = lerp(realm == at.realm() ? smooth((margin - BLEND) / 70) : 0, Math.max(own, 87), own);
            total += w;
            ground += w * own;
        }
        ground /= total;
        double ridge = smooth(1 - margin / 80) * smooth((noise((x + ox) / 240, (z + oz) / 240, 715) + 0.05) / 0.3);
        return ridge <= 0 ? ground : ground + ridge * (30 + 16 * noise((x + ox) / 46, (z + oz) / 46, 716));
    }

    // ── Lo que cuelga y la lava ───────────────────────────────────────────────

    @Override
    public Slab sky(double x, double z) {
        Spot at = new Spot(x, z);
        if (at.realm() != Realm.GRIETA && at.realm() != Realm.MAR_COLGANTE) return ContinentShape.hanging(Realm.MAR, x, z, 1);
        // Nada encima de una grieta: su luz tiene que verse desde lejos.
        Rift r = riftNear(x, z, RIFT + 12);
        double squeeze = r != null ? 1 : 1 - smooth(at.margin() / BLEND);
        return ContinentShape.hanging(at.realm(), x + ox, z + oz, squeeze);
    }

    @Override
    public double lava(Realm realm, double x, double z, double ground) {
        if (realm != Realm.TIERRA_ROJA && realm != Realm.FRAGUAS || occupied((int) x, (int) z, RIFT_SLOPE)) return ContinentShape.NONE;
        if (new Spot(x, z).margin() < BLEND) return ContinentShape.NONE;
        double[] crater = ContinentShape.crater(realm, x + ox, z + oz);
        if (crater != null) { // el borde entero tiene que ser suyo, o la lava quedaría en el aire
            for (int i = 0; i < 4; i++) {
                double px = crater[0] - ox + (i == 0 ? 1.4 : i == 1 ? -1.4 : 0) * crater[2], pz = crater[1] - oz + (i == 2 ? 1.4 : i == 3 ? -1.4 : 0) * crater[2];
                Spot edge = new Spot(px, pz);
                if (edge.realm() != realm || edge.margin() < BLEND) return ContinentShape.NONE;
            }
        }
        return ContinentShape.lava(realm, x + ox, z + oz, ground);
    }

    // ── Grietas ───────────────────────────────────────────────────────────────

    /** La grieta de una comarca, o null: la de la llegada no tiene. */
    public Rift rift(int cellX, int cellZ) {
        Rift r = rifts.computeIfAbsent(Rift.id(cellX, cellZ), id -> open(cellX, cellZ));
        return r.realm == Realm.MAR ? null : r;
    }

    private Rift open(int cellX, int cellZ) {
        int x = 0, z = 0;
        for (int i = 0; i < 8; i++) { // el primer sitio que valga: ni en un volcán ni junto a la llegada
            x = (int) Math.floor((cellX + 0.2 + 0.6 * chance(cellX, cellZ, salt + 10 + i)) * GRID);
            z = (int) Math.floor((cellZ + 0.2 + 0.6 * chance(cellX, cellZ, salt + 30 + i)) * GRID);
            if (Math.hypot(x, z) < 330) continue;
            Spot at = new Spot(x, z);
            if (ContinentShape.onVolcano(at.realm(), x + ox, z + oz)) continue;
            return new Rift(cellX, cellZ, x, z, (int) Math.round(Math.max(natural(x, z), ContinentShape.SEA + 5)), at.realm());
        }
        return new Rift(cellX, cellZ, x, z, 0, Realm.MAR);
    }

    /** La grieta que está a menos de {@code reach} bloques, o null. */
    public Rift riftNear(double x, double z, double reach) {
        int cx = (int) Math.floor(x / GRID), cz = (int) Math.floor(z / GRID);
        // Ninguna está pegada al borde de su comarca: para una distancia corta basta con mirar la propia.
        int around = reach > 0.19 * GRID ? (int) Math.ceil(reach / GRID) : 0;
        Rift best = null;
        double least = reach;
        for (int i = -around; i <= around; i++) {
            for (int j = -around; j <= around; j++) {
                Rift r = rift(cx + i, cz + j);
                double d = r == null ? 1e9 : Math.hypot(x - r.x, z - r.z);
                if (d > least) continue;
                least = d;
                best = r;
            }
        }
        return best;
    }

    // ── Lo construido ─────────────────────────────────────────────────────────

    @Override
    public boolean occupied(int x, int z, int margin) {
        return Math.hypot(x, z) <= HUB + margin || riftNear(x, z, RIFT + margin) != null;
    }

    @Override
    public boolean holdsLandmark(int x, int z) { return !occupied(x, z, Landmark.REACH + 10); }

    /** Donde se aparece al llegar por primera vez. */
    public static final double[] ARRIVAL = {0.5, HUB_FLOOR, 7.5};
}
