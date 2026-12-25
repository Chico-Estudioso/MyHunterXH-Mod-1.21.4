package com.myhunterxh.dimension.continent;

import com.myhunterxh.dimension.island.IslandShape;

import static com.myhunterxh.dimension.ShapeNoise.angleDist;
import static com.myhunterxh.dimension.ShapeNoise.chance;
import static com.myhunterxh.dimension.ShapeNoise.fbm;
import static com.myhunterxh.dimension.ShapeNoise.lerp;
import static com.myhunterxh.dimension.ShapeNoise.mix;
import static com.myhunterxh.dimension.ShapeNoise.noise;
import static com.myhunterxh.dimension.ShapeNoise.smooth;

/**
 * La forma del mundo exterior, igual en todos los mundos: el mar de Moebius alrededor de Pórpora, el Confín con sus
 * Puertas y el Continente Oscuro en dos anillos. De aquí salen el terreno, los biomas, las fronteras y el mapa.
 *
 * <p>Sin clases de Minecraft y sin estado: se puede llamar desde los hilos del generador y desde el cliente.</p>
 */
public final class ContinentShape {

    public static final int SEA = IslandShape.SEA;

    /** Distancias desde el centro de Pórpora. */
    public static final int RIM_IN = 3_400;
    public static final int RIM_OUT = 3_800;
    public static final int WALL_IN = 6_500;
    public static final int WALL_OUT = 6_760;
    /** Radio medio de la costa de fuera, que entra y sale mucho. */
    public static final int COAST = 9_020;
    /** Más allá no se pasa. Las arenas de los jefes empiezan a 10.000. */
    public static final int LIMIT = 9_700;

    /** ¿Cae dentro del mundo? Más allá solo están las arenas de los jefes. */
    public static boolean inWorld(double x, double z) { return Math.hypot(x - IslandShape.CENTER_X, z - IslandShape.CENTER_Z) <= LIMIT; }


    /** Media anchura del canal que cruza el Confín, y dónde están las Puertas (hacia el sur). */
    public static final int CANAL = 24;
    public static final int GATE = 3_490;
    /** Bahía al otro lado de las Puertas. */
    public static final int BAY = 3_990;
    public static final int BAY_RADIUS = 190;

    /** Hasta aquí manda la isla; el mar se mezcla en los siguientes bloques. */
    private static final double ISLAND_END = 1_900;
    private static final double SEABED = 34;
    /** Media anchura de la mezcla entre dos distritos. */
    private static final double BLEND = 150;
    /** No hay suelo colgante. */
    public static final double NONE = -100;

    private ContinentShape() {}

    // ── Dónde estás ───────────────────────────────────────────────────────────

    private static double dx(double x) { return x - IslandShape.CENTER_X; }
    private static double dz(double z) { return z - IslandShape.CENTER_Z; }

    /** Cuánto se tuercen las fronteras: nada junto a las Puertas, para que todo encaje. */
    private static double calm(double dx, double dz) {
        return smooth((Math.hypot(dx, dz - (RIM_IN + RIM_OUT) / 2.0) - 260) / 800);
    }

    private static double warpX(double x, double z, double calm) {
        return dx(x) + calm * (560 * noise(x / 2700, z / 2700, 211) + 230 * noise(x / 880, z / 880, 213) + 60 * noise(x / 290, z / 290, 215));
    }

    private static double warpZ(double x, double z, double calm) {
        return dz(z) + calm * (560 * noise(x / 2700, z / 2700, 212) + 230 * noise(x / 880, z / 880, 214) + 60 * noise(x / 290, z / 290, 216));
    }

    /** Hacia dónde queda un punto, en grados, con las fronteras serpenteando. */
    private static double bearing(double x, double z, double wx, double wz) {
        return Math.toDegrees(Math.atan2(wz, wx)) + 7 * noise(x / 760, z / 760, 241) + 2.5 * noise(x / 210, z / 210, 243);
    }

    /** Cuánto falta para la costa de fuera; negativo, ya es mar. */
    private static double toCoast(double x, double z) {
        return COAST - Math.hypot(dx(x), dz(z)) + 330 * noise(x / 1500, z / 1500, 217) + 170 * fbm(x / 420, z / 420, 4, 219);
    }

    public static Realm realmAt(double x, double z) {
        if (IslandShape.isNear(x, z)) return Realm.ISLA;
        double calm = calm(dx(x), dz(z));
        double wx = warpX(x, z, calm), wz = warpZ(x, z, calm);
        double r = Math.hypot(wx, wz);
        if (r < RIM_IN) return Realm.MAR;
        if (r < RIM_OUT) return Realm.CONFIN;
        if (r >= WALL_IN && toCoast(x, z) < 0) return Realm.BORDE;
        if (r >= WALL_IN && r < WALL_OUT) return Realm.MURALLA;
        double a = bearing(x, z, wx, wz);
        Realm best = null;
        double nearest = 999;
        for (Realm realm : r < WALL_IN ? Realm.inner() : Realm.outer()) {
            double d = angleDist(a, realm.angle);
            if (d < nearest) {
                nearest = d;
                best = realm;
            }
        }
        return best;
    }

    // ── Altura ────────────────────────────────────────────────────────────────

    /** La altura que de verdad queda en el mundo. Ver {@link Terrain#surface}. */
    public static double surface(int x, int z) { return Terrain.CONTINENT.surface(x, z); }

    /** Altura del terreno en toda la dimensión, isla incluida. */
    public static double height(double x, double z) {
        double far = Math.hypot(dx(x), dz(z));
        if (far < ISLAND_END) return IslandShape.height(x, z);
        double h = natural(x, z);
        if (far < ISLAND_END + 400) h = lerp(smooth((far - ISLAND_END) / 400), SEABED, h);
        for (ContinentSite s : ContinentSite.array()) {
            double sx = x - s.x, sz = z - s.z, edge = s.radius + s.slope;
            if (Math.abs(sx) >= edge || Math.abs(sz) >= edge || s.radius == 0) continue;
            double d = Math.hypot(sx, sz);
            if (d < edge) h = lerp(d <= s.radius ? 0 : smooth((d - s.radius) / s.slope), s.floor, h);
        }
        return h;
    }

    /** Sin contar los lugares fijos. */
    static double natural(double x, double z) { return natural(x, z, true); }

    private static double natural(double x, double z, boolean passes) {
        double dx = dx(x), dz = dz(z), calm = calm(dx, dz);
        double wx = warpX(x, z, calm), wz = warpZ(x, z, calm);
        double r = Math.hypot(wx, wz);
        if (r < RIM_IN - 60) return seabed(x, z, r);

        double h;
        if (r < WALL_IN + 90) {
            h = belt(Realm.inner(), x, z, r, wx, wz);
        } else {
            h = belt(Realm.outer(), x, z, r, wx, wz);
            // La costa de fuera cae a pico a un mar sin fondo.
            double coast = toCoast(x, z);
            if (coast < 110) h = lerp(smooth((110 - coast) / 120), h, 12);
        }
        // Segunda Muralla: una cordillera cerrada, partida solo detrás de sus tres puertas.
        double wall = smooth(1 - Math.abs(r - (WALL_IN + WALL_OUT) / 2.0) / 235);
        if (wall > 0) {
            double top = Math.max(h, 222 + 20 * fbm(x / 90, z / 90, 3, 221));
            h = lerp(wall, h, top);
            if (passes) h = gorge(dx, dz, h, wall, x, z, r, wx, wz);
        }

        // El Confín: por dentro, un acantilado; por fuera, una ladera larga.
        if (r < RIM_OUT + 160) {
            double top = 204 + 26 * fbm(x / 150, z / 150, 3, 223);
            double back = smooth((r - RIM_OUT + 130) / 280);
            h = lerp(back, top, h);
            double face = (r - RIM_IN + 16 * noise(x / 26, z / 26, 225) + 9 * noise(x / 9, z / 9, 227)) / 46;
            // Tres escalones en la pared: se lee como roca y no como una rampa.
            double t = Math.max(0, Math.min(0.9999, face)) * 3, step = Math.floor(t);
            double cliff = face >= 1 ? 1 : face <= 0 ? 0 : (step + smooth((t - step) * 2.4)) / 3;
            h = lerp(cliff, seabed(x, z, r), h);
        }
        return passage(dx, dz, h, x, z);
    }

    /** Hacia dónde miran las tres puertas de la Segunda Muralla, en el orden de {@link Realm#outer()}. */
    static final int[] GATE_ANGLES = {120, 240, 0};
    /** Media anchura del desfiladero, y lo que se allana delante de la puerta. */
    private static final double GORGE = 17, PORCH = 46;

    /** Aparte: la muralla serpentea, así que las puertas se buscan andando hacia fuera hasta dar con ella. */
    private static final class Passes {
        static final double[] DISTANCE = new double[GATE_ANGLES.length], FLOOR = new double[GATE_ANGLES.length];

        static {
            for (int i = 0; i < GATE_ANGLES.length; i++) {
                double c = Math.cos(Math.toRadians(GATE_ANGLES[i])), s = Math.sin(Math.toRadians(GATE_ANGLES[i]));
                int d = 5_600;
                while (d < 7_600 && realmAt(IslandShape.CENTER_X + c * d, IslandShape.CENTER_Z + s * d) != Realm.MURALLA) d += 4;
                DISTANCE[i] = d - 20;
                FLOOR[i] = Math.ceil(natural(IslandShape.CENTER_X + c * (d - 20), IslandShape.CENTER_Z + s * (d - 20), false));
            }
        }
    }

    /** A qué distancia del centro está la puerta de un distrito de fuera, y a qué altura se pisa. */
    static double gateDistance(int i) { return Passes.DISTANCE[i]; }
    static int gateFloor(int i) { return (int) Passes.FLOOR[i]; }

    /** El desfiladero que hay detrás de cada puerta sellada: de su umbral al suelo del distrito de fuera. */
    private static double gorge(double dx, double dz, double h, double wall, double x, double z, double r, double wx, double wz) {
        for (int i = 0; i < GATE_ANGLES.length; i++) {
            double c = Math.cos(Math.toRadians(GATE_ANGLES[i])), s = Math.sin(Math.toRadians(GATE_ANGLES[i]));
            double along = dx * c + dz * s, side = Math.abs(dz * c - dx * s);
            if (along < 5_400 || side > 60) continue;
            double t = along - Passes.DISTANCE[i];
            if (t < -PORCH) return h;
            double wide = t < 30 ? GORGE : GORGE + 7 * noise(along / 34, i * 9.1, 251);
            double open = (1 - smooth((side - wide) / 11)) * smooth((t + PORCH) / 26);
            if (open <= 0) return h;
            double out = belt(Realm.outer(), x, z, r, wx, wz);
            // El del Mar Colgante acaba en una playa, no bajo el agua.
            if (out < SEA + 5) out = lerp(smooth(wall * 4), out, SEA + 5);
            double floor = lerp(smooth((t - 24) / 330), Passes.FLOOR[i], out) + (t < 30 ? 0 : 1.5 * noise(x / 14, z / 14, 253));
            return lerp(open, h, floor);
        }
        return h;
    }

    /** El canal que cruza el Confín y la bahía donde desemboca. */
    private static double passage(double dx, double dz, double h, double x, double z) {
        if (dz < RIM_IN - 180 || dz > BAY + BAY_RADIUS + 120 || Math.abs(dx) > BAY_RADIUS + 120) return h;
        double bay = Math.hypot(dx, dz - BAY) + 22 * noise(x / 60, z / 60, 229);
        h = lerp(smooth((bay - BAY_RADIUS + 20) / 90), Math.min(h, SEA - 15), h);
        // Ensenada delante de las Puertas: se ven enteras desde mar abierto.
        if (dz < GATE + 4) h = lerp(smooth((Math.hypot(dx * 0.86, dz - GATE + 40) - 112 + 9 * noise(x / 17, z / 17, 228)) / 22), Math.min(h, SEA - 17), h);
        if (dz < BAY) h = lerp(smooth((Math.abs(dx) - CANAL) / 5), Math.min(h, SEA - 17), h);
        return h;
    }

    private static double seabed(double x, double z, double r) {
        double floor = SEABED + 13 * fbm(x / 420, z / 420, 3, 231);
        // Agujas de roca que asoman: lo único que rompe el horizonte. Ninguna en la ruta a las Puertas.
        if (Math.abs(dx(x)) > 160 || dz(z) < 0) {
            double d = spire(x, z, 620, 0.4, 233);
            if (d < 1) floor = lerp(smooth((1 - d) * 2.2), floor, SEA + 30 + 26 * noise(x / 40, z / 40, 235));
        }
        return floor;
    }

    /** Distancia al pitón más cercano, contada en radios suyos: menos de 1 es dentro. */
    private static double spire(double x, double z, double grid, double odds, int seed) {
        int cx = (int) Math.floor(x / grid), cz = (int) Math.floor(z / grid);
        double best = 9;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                int gx = cx + i, gz = cz + j;
                if (chance(gx, gz, seed) > odds) continue;
                double px = (gx + 0.2 + 0.6 * chance(gx, gz, seed + 1)) * grid, pz = (gz + 0.2 + 0.6 * chance(gx, gz, seed + 2)) * grid;
                double radius = grid * (0.03 + 0.05 * chance(gx, gz, seed + 3));
                best = Math.min(best, Math.hypot(x - px, z - pz) / radius + 0.3 * noise(x / 18, z / 18, seed + 4));
            }
        }
        return best;
    }

    /** Suelo de un anillo: cada distrito el suyo, mezclados en las fronteras y con una sierra rota entre ellos. */
    private static double belt(Realm[] realms, double x, double z, double r, double wx, double wz) {
        double a = bearing(x, z, wx, wz), half = 180.0 / realms.length;
        double total = 0, ground = 0, edge = 1e9;
        for (Realm realm : realms) {
            double toBorder = (half - angleDist(a, realm.angle)) * Math.PI / 180 * r;
            double w = smooth((toBorder + BLEND) / (2 * BLEND));
            if (w <= 0) continue;
            edge = Math.min(edge, Math.abs(toBorder));
            total += w;
            ground += w * land(realm, x, z);
        }
        ground /= total;
        double ridge = smooth(1 - edge / 190) * smooth((noise(x / 260, z / 260, 237) + 0.42) / 0.3);
        return ridge <= 0 ? ground : ground + ridge * (46 + 22 * fbm(x / 60, z / 60, 3, 239));
    }

    /** El suelo de una región, sin mirar dónde acaba. */
    public static double land(Realm realm, double x, double z) {
        return switch (realm) {
            case UMBRAL -> {
                // Lomas negras con aletas de roca.
                double fin = 1 - Math.abs(noise(x / 190, z / 190, 303)) * 3.2;
                double tarn = smooth((noise(x / 520, z / 520, 307) - 0.36) / 0.12);
                yield lerp(tarn, 82 + 15 * fbm(x / 230, z / 230, 4, 301), SEA - 7) + (fin > 0 ? 34 * fin * fin * fin * smooth((noise(x / 400, z / 400, 305) + 0.1) / 0.4) : 0);
            }
            case TIERRA_ROJA -> {
                double plain = terraces(x, z);
                yield volcano(x, z, plain, RED_VOLCANOES);
            }
            case DUNAS -> 74 + dune(x, z, 210, 24, 321) + dune(x + 900, z - 400, 74, 6, 323) + 5 * noise(x / 500, z / 500, 325);
            case SELVA -> {
                double hills = 92 + 27 * fbm(x / 250, z / 250, 4, 331);
                double river = Math.abs(noise(x / 1300, z / 1300, 335) + 0.13 * noise(x / 260, z / 260, 336));
                if (river < 0.075) hills = lerp(smooth((0.075 - river) / 0.05), hills, SEA - 8);
                double pit = spire(x, z, 330, 0.55, 333);
                yield pit < 1.6 ? lerp(smooth((1.6 - pit) / 0.7), hills, SEA - 9) : hills;
            }
            case GRIETA -> rift(x, z);
            case BLANCO -> {
                double flat = 76 + 1.6 * noise(x / 210, z / 210, 351);
                double crack = Math.abs(noise(x / 330, z / 330, 353) + 0.15 * noise(x / 60, z / 60, 354));
                if (crack < 0.016) flat = lerp(smooth(crack / 0.016), SEA - 12, flat);
                double needle = spire(x, z, 760, 0.6, 355);
                yield needle < 1 ? lerp(smooth((1 - needle) * 1.5), flat, 168 + 24 * noise(x / 30, z / 30, 357)) : flat;
            }
            case FRAGUAS -> volcano(x, z, 92 + 34 * fbm(x / 210, z / 210, 5, 361), ASH_VOLCANOES);
            case MAR_COLGANTE -> 22 + 16 * fbm(x / 240, z / 240, 4, 371);
            case TIERRA_VIVA -> flesh(x, z);
            default -> 80;
        };
    }

    /** Mesetas escalonadas de tierra roja. */
    private static double terraces(double x, double z) {
        double h = 98 + 44 * fbm(x / 430, z / 430, 4, 311), step = 10;
        double base = Math.floor(h / step), part = h / step - base;
        return (base + smooth((part - 0.62) / 0.3)) * step + 1.4 * noise(x / 30, z / 30, 313);
    }

    /** Dunas con una cara larga y otra a pico, todas mirando al mismo viento. */
    private static double dune(double x, double z, double width, double tall, int seed) {
        double along = (x * 0.8 + z * 0.6) / width + 1.1 * noise(x / (width * 2.4), z / (width * 2.4), seed);
        double part = along - Math.floor(along);
        double profile = part < 0.76 ? smooth(part / 0.76) : 1 - smooth((part - 0.76) / 0.24);
        return tall * profile * (0.45 + 0.55 * smooth(noise(x / (width * 3), z / (width * 3), seed + 1) + 0.6));
    }

    /** Altiplano partido por gargantas que bajan casi hasta el mar. */
    private static double rift(double x, double z) {
        double top = 184 + 11 * fbm(x / 160, z / 160, 3, 341);
        double deep = canyon(x, z);
        if (deep <= 0) return top;
        double floor = 70 + 5 * noise(x / 50, z / 50, 343);
        // Una repisa a media pared: por ahí se camina.
        double h = deep < 0.42 ? lerp(smooth(deep / 0.36), top, 128) : lerp(smooth((deep - 0.5) / 0.3), 128, floor);
        return deep > 0.93 ? lerp(smooth((deep - 0.93) / 0.07), h, SEA - 5) : h;
    }

    /** 0 fuera de las gargantas y 1 en su centro. */
    private static double canyon(double x, double z) {
        double wide = 1 - Math.abs(noise(x / 760, z / 760, 345) + 0.1 * noise(x / 120, z / 120, 346)) / 0.13;
        double thin = 1 - Math.abs(noise(x / 420, z / 420, 347) + 0.08 * noise(x / 90, z / 90, 348)) / 0.055;
        return Math.max(0, Math.max(wide, thin * 0.9));
    }

    /** Bultos blandos y poros por los que se ve el fondo. */
    private static double flesh(double x, double z) {
        double grid = 92;
        int cx = (int) Math.floor(x / grid), cz = (int) Math.floor(z / grid);
        double nearest = 9;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                double px = (cx + i + 0.15 + 0.7 * chance(cx + i, cz + j, 381)) * grid, pz = (cz + j + 0.15 + 0.7 * chance(cx + i, cz + j, 382)) * grid;
                nearest = Math.min(nearest, Math.hypot(x - px, z - pz) / grid);
            }
        }
        double artery = 1 - Math.abs(noise(x / 480, z / 480, 387) + 0.1 * noise(x / 110, z / 110, 388)) / 0.045;
        double h = 92 + 30 * fbm(x / 520, z / 520, 3, 383) + 19 * Math.sqrt(Math.max(0, 1 - nearest * nearest * 1.7))
                + (artery > 0 ? 26 * Math.sqrt(artery) : 0);
        double pore = spire(x, z, 620, 0.7, 385);
        return pore < 1.35 ? lerp(smooth((1.35 - pore) / 0.4), h + 9 * smooth((1.35 - pore) / 0.12), SEA - 20) : h;
    }

    // ── Volcanes ──────────────────────────────────────────────────────────────

    /** @param grid separación, @param odds cuántas casillas tienen uno */
    private record Range(double grid, double odds, double minRadius, double maxRadius, double minTall, double maxTall, int seed) {}

    private static final Range RED_VOLCANOES = new Range(1_150, 0.75, 270, 410, 92, 126, 411);
    private static final Range ASH_VOLCANOES = new Range(1_250, 0.92, 330, 470, 104, 136, 421);
    /** Parte del radio que ocupa el cráter. */
    private static final double CRATER = 0.17;

    /** Un volcán: dónde está y cómo es. */
    private record Volcano(double x, double z, double radius, double tall, int gx, int gz, int seed) {
        /** Distancia al centro en radios, con el borde irregular. */
        double at(double px, double pz) {
            return Math.hypot(px - x, pz - z) / radius * (1 + 0.13 * noise(px / 90, pz / 90, seed + 5));
        }
    }

    private static Volcano volcanoAt(double x, double z, Range range) {
        int cx = (int) Math.floor(x / range.grid), cz = (int) Math.floor(z / range.grid);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                int gx = cx + i, gz = cz + j, s = range.seed;
                if (chance(gx, gz, s) > range.odds) continue;
                double radius = lerp(chance(gx, gz, s + 1), range.minRadius, range.maxRadius);
                double px = (gx + 0.5 + 0.3 * (chance(gx, gz, s + 2) - 0.5)) * range.grid, pz = (gz + 0.5 + 0.3 * (chance(gx, gz, s + 3) - 0.5)) * range.grid;
                if (Math.hypot(x - px, z - pz) > radius * 1.2) continue;
                return new Volcano(px, pz, radius, lerp(chance(gx, gz, s + 4), range.minTall, range.maxTall), gx, gz, s);
            }
        }
        return null;
    }

    private static final double VOLCANO_BASE = 98;

    private static double volcano(double x, double z, double ground, Range range) {
        Volcano v = volcanoAt(x, z, range);
        if (v == null) return ground;
        double t = v.at(x, z);
        if (t >= 1) return ground;
        double base = lerp(smooth((1 - t) / 0.35), ground, VOLCANO_BASE);
        double h = base + v.tall * Math.pow(1 - Math.max(t, CRATER), 1.75) + 3 * noise(x / 22, z / 22, v.seed + 6) * (1 - t);
        if (t < CRATER) h -= v.tall * 0.42 * smooth((CRATER - t) / (CRATER * 0.45));
        return stream(v, x, z, t) ? h - 2 : h;
    }

    /** Tres ríos de lava bajan de cada cráter. */
    private static boolean stream(Volcano v, double x, double z, double t) {
        if (t < CRATER * 0.9 || t > 0.93) return false;
        double a = Math.toDegrees(Math.atan2(z - v.z, x - v.x)), d = t * v.radius;
        for (int i = 0; i < 3; i++) {
            double way = i * 120 + 90 * chance(v.gx, v.gz, v.seed + 10 + i) + 16 * noise(d / 55, i * 7.3, v.seed + 13);
            if (angleDist(a, way) * Math.PI / 180 * d < 3.4 + 2.2 * t) return true;
        }
        return false;
    }

    private static Range range(Realm realm) {
        return realm == Realm.TIERRA_ROJA ? RED_VOLCANOES : realm == Realm.FRAGUAS ? ASH_VOLCANOES : null;
    }

    /** Si ese punto de la región está en la falda de un volcán. */
    public static boolean onVolcano(Realm realm, double x, double z) {
        Volcano v = range(realm) == null ? null : volcanoAt(x, z, range(realm));
        return v != null && v.at(x, z) < 1;
    }

    /** El cráter en el que cae un punto: centro y radio, o null. */
    public static double[] crater(Realm realm, double x, double z) {
        Volcano v = range(realm) == null ? null : volcanoAt(x, z, range(realm));
        return v == null || v.at(x, z) >= CRATER ? null : new double[] {v.x, v.z, v.radius * CRATER};
    }

    /**
     * Nivel de la lava en un punto: el bloque más alto de lava es el de justo debajo. {@link #NONE} si ahí no hay.
     * En los cráteres llena hasta su nivel; en los ríos, solo la zanja.
     */
    public static double lava(Realm realm, double x, double z, double ground) {
        Range range = range(realm);
        if (range == null) return NONE;
        Volcano v = volcanoAt(x, z, range);
        double t = v == null ? 9 : v.at(x, z);
        if (t < 1 && stream(v, x, z, t)) return Math.ceil(ground) + 1;
        double level = t < CRATER ? VOLCANO_BASE + v.tall * (Math.pow(1 - CRATER, 1.75) - 0.2)
                : realm == Realm.FRAGUAS && t > 1 ? 82 : NONE; // lagos de lava entre las montañas de ceniza
        return ground < level && ground > SEA + 3 ? Math.floor(level) : NONE;
    }

    // ── Suelo colgante ────────────────────────────────────────────────────────

    /** Un trozo de tierra en el aire: de {@code bottom} a {@code top}. */
    public record Slab(double top, double bottom) {
        static final Slab EMPTY = new Slab(NONE, NONE + 50);

        public boolean exists() { return top > bottom; }
    }

    /** Las islas del Mar Colgante y los puentes de roca de la Grieta. */
    public static Slab sky(double x, double z) {
        double far = Math.hypot(dx(x), dz(z));
        if (far < RIM_OUT || far > LIMIT) return Slab.EMPTY;
        Realm realm = realmAt(x, z);
        if (realm == Realm.MAR_COLGANTE) {
            Slab home = isle(x, z);
            if (home.exists()) return home;
        }
        return hanging(realm, x, z, 0);
    }

    /** La isla que sostiene un lugar del Mar Colgante: llana por arriba y siempre del mismo tamaño. */
    private static Slab isle(double x, double z) {
        for (ContinentSite s : Home.ISLES) {
            double d = s.distance(x, z), radius = s.isle();
            if (d > radius * 1.2) continue;
            double t = d / radius + 0.12 * fbm(x / 21, z / 21, 3, 451) - 0.04;
            if (t >= 1) continue;
            double top = s.floor - 3 * smooth((t - 0.86) / 0.14);
            return new Slab(top, s.floor - 4 - Math.min(radius * 0.95, 54) * Math.pow(1 - t, 0.75) * (0.72 + 0.5 * Math.abs(noise(x / 13, z / 13, 452))));
        }
        return Slab.EMPTY;
    }

    /** Lo que cuelga en una región. {@code squeeze}: de 0 a 1, cuánto encoge, para que nada quede cortado en la frontera. */
    public static Slab hanging(Realm realm, double x, double z, double squeeze) {
        if (squeeze >= 1) return Slab.EMPTY;
        return realm == Realm.GRIETA ? bridge(x, z, squeeze) : realm == Realm.MAR_COLGANTE ? floating(x, z, squeeze) : Slab.EMPTY;
    }

    private static Slab bridge(double x, double z, double squeeze) {
        double deep = canyon(x, z);
        if (deep <= 0.05) return Slab.EMPTY;
        // Donde este ruido pasa cerca de cero cruza un puente; en el medio es más fino, como un arco.
        double off = Math.abs(noise(x / 210, z / 210, 347 + 60) + 0.05 * noise(x / 30, z / 30, 408));
        double wide = 0.05 * (1 - squeeze);
        if (off > wide) return Slab.EMPTY;
        double top = 176 - 9 * smooth(deep) + 3 * noise(x / 40, z / 40, 409);
        double thick = (7 + 26 * (1 - smooth(deep * 1.5))) * Math.sqrt(1 - off / wide);
        return new Slab(top, top - thick);
    }

    /** Aparte y sin prisa: si esto se leyera al cargar la clase, dos hilos del generador podrían esperarse entre sí. */
    private static final class Home {
        static final ContinentSite[] ISLES = ContinentSite.all().stream().filter(s -> s.isle() > 0).toArray(ContinentSite[]::new);
        static final ContinentSite WHALE = ContinentSite.of(Realm.MAR_COLGANTE, ContinentSite.Kind.WONDER);

        /** ¿Estorba ahí una isla suelta de ese radio? La Ballena y los lugares flotan solos. */
        static boolean crowds(double x, double z, double radius) {
            if (WHALE.distance(x, z) < radius + 150) return true;
            for (ContinentSite s : ISLES) if (s.distance(x, z) < radius * 1.3 + s.isle() + 26) return true;
            return false;
        }
    }

    private static Slab floating(double x, double z, double squeeze) {
        Slab big = floating(x, z, squeeze, 640, 0.62, 110, 215, 128, 176, 441);
        return big.exists() ? big : floating(x, z, squeeze, 215, 0.6, 20, 72, 112, 206, 431);
    }

    private static Slab floating(double x, double z, double squeeze, double grid, double odds, double small, double large, double low, double high, int seed) {
        int cx = (int) Math.floor(x / grid), cz = (int) Math.floor(z / grid);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                int gx = cx + i, gz = cz + j;
                if (chance(gx, gz, seed) > odds) continue;
                double px = (gx + 0.2 + 0.6 * chance(gx, gz, seed + 1)) * grid, pz = (gz + 0.2 + 0.6 * chance(gx, gz, seed + 2)) * grid;
                double size = chance(gx, gz, seed + 3), radius = lerp(size * size, small, large);
                if (Home.crowds(px, pz, radius)) continue;
                double t = squeeze + Math.hypot(x - px, z - pz) / radius + 0.3 * fbm(x / (radius * 0.9), z / (radius * 0.9), 4, seed + 4);
                if (t >= 1) continue;
                double y = lerp(chance(gx, gz, seed + 5), low, high);
                double top = y + 7 * smooth((1 - t) * 2) + 7 * fbm(x / 50, z / 50, 3, seed + 6);
                double bottom = y - (4 + Math.min(radius * 0.95, 78) * Math.pow(1 - t, 0.75) * (0.72 + 0.5 * Math.abs(noise(x / 13, z / 13, seed + 7))));
                return new Slab(top, bottom);
            }
        }
        return Slab.EMPTY;
    }

    // ── Mapa ──────────────────────────────────────────────────────────────────

    /** Color de un punto en el mapa (0xRRGGBB), sin sombra. */
    public static int color(Realm realm, double x, double z, double h) {
        if (realm == Realm.MAR_COLGANTE && sky(x, z).exists()) return mix(0x7FC9A8, 0xD8F3E4, 0.35 + 0.35 * noise(x / 60, z / 60, 7));
        if (lava(realm, x, z, h) != NONE) return 0xFF8A2A;
        if (h <= SEA) {
            int shallow = realm == Realm.MAR_COLGANTE ? 0x3FA6BE : realm == Realm.BORDE ? 0x16202F : 0x4F83B8;
            int deep = realm == Realm.MAR_COLGANTE ? 0x123A52 : realm == Realm.BORDE ? 0x070A12 : 0x1C3358;
            return mix(shallow, deep, Math.min(1, (SEA - h) / 34));
        }
        return switch (realm) {
            case CONFIN, MURALLA -> mix(realm.color, 0xD9D6E4, smooth((h - 170) / 90));
            case UMBRAL -> mix(0x33453F, 0x6B8A7E, smooth((h - 72) / 46));
            case TIERRA_ROJA -> h > 168 ? mix(0x5A2A22, 0x2E1C1C, smooth((h - 168) / 40)) : mix(0x8E3524, 0xD9764A, smooth((h - 72) / 74));
            case DUNAS -> mix(0xC9BE9E, 0xF6F0DC, smooth((h - 72) / 28));
            case SELVA -> mix(0x0F4A38, 0x3E9A68, smooth((h - 70) / 56));
            case GRIETA -> mix(0x2B2140, 0xA486B4, smooth((h - 74) / 108));
            case BLANCO -> mix(0xDCEAF2, 0xFFFFFF, smooth((h - 72) / 8));
            case FRAGUAS -> mix(0x231F22, 0x6E6263, smooth((h - 82) / 90));
            case TIERRA_VIVA -> mix(0x5E1F33, 0xD07A7C, smooth((h - 74) / 76));
            default -> realm.color;
        };
    }
}
