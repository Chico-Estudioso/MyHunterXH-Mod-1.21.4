package com.myhunterxh.dimension.island;

/**
 * La forma de Pórpora: una isla fija, igual en todos los mundos, con seis zonas en círculo y el Palacio en el centro.
 * De aquí salen el terreno, los biomas, las fronteras y el mapa, así que todos dicen lo mismo.
 *
 * <p>Sin clases de Minecraft y sin estado: se puede llamar desde los hilos del generador y desde el cliente.</p>
 */
public final class IslandShape {

    /** Centro de la isla. Lejos del origen: allí están las arenas de los jefes y los restos de la Pórpora antigua. */
    public static final int CENTER_X = 10_000;
    public static final int CENTER_Z = 10_000;
    /** Radio medio de la costa. */
    public static final int RADIUS = 1_000;
    /** Radio de la montaña del Palacio. */
    public static final int CENTER_RADIUS = 190;
    /** Nivel del mar: primer bloque con aire. Igual que {@code sea_level} en noise_settings/porpora.json. */
    public static final int SEA = 63;

    private static final double SEABED = 34;
    /** Media anchura de la mezcla entre dos zonas, en bloques. */
    private static final double BLEND = 42;

    private IslandShape() {}

    // ── Zonas ─────────────────────────────────────────────────────────────────

    /** Zona de un punto. También en el mar: cada sector se queda con su trozo de agua. */
    public static IslandZone zoneAt(double x, double z) {
        double dx = warpX(x, z), dz = warpZ(x, z);
        double r = Math.hypot(dx, dz);
        if (r < CENTER_RADIUS) return IslandZone.CENTRO;
        IslandZone best = IslandZone.PRADERA;
        double bestDist = 999;
        double a = Math.toDegrees(Math.atan2(dz, dx));
        for (IslandZone zone : IslandZone.sectors()) {
            double d = angleDist(a, zone.angle);
            if (d < bestDist) {
                bestDist = d;
                best = zone;
            }
        }
        return best;
    }

    public static double distanceToCenter(double x, double z) {
        return Math.hypot(x - CENTER_X, z - CENTER_Z);
    }

    /** True si el punto es tierra firme. */
    public static boolean isLand(double x, double z) {
        return height(x, z) > SEA;
    }

    /** Tierra sin nada construido: aquí pueden ir campamentos y minas. */
    public static boolean isWild(double x, double z) {
        return height(x, z) > SEA + 1 && zoneAt(x, z) != IslandZone.CENTRO && IslandSite.near(x, z, 34) == null;
    }

    /** True si el punto está en la isla o en el agua de alrededor. */
    public static boolean isNear(double x, double z) {
        return distanceToCenter(x, z) < RADIUS * 1.45;
    }

    /** Fronteras algo torcidas, para que no parezcan cortes de tarta. */
    private static double warpX(double x, double z) {
        return x - CENTER_X + 120 * noise(x / 340, z / 340, 11) + 34 * noise(x / 95, z / 95, 13);
    }

    private static double warpZ(double x, double z) {
        return z - CENTER_Z + 120 * noise(x / 340, z / 340, 12) + 34 * noise(x / 95, z / 95, 14);
    }

    private static double angleDist(double a, double b) {
        double d = Math.abs(a - b) % 360;
        return d > 180 ? 360 - d : d;
    }

    // ── Altura ────────────────────────────────────────────────────────────────

    /** Altura del terreno: el bloque más alto es el que queda justo por debajo. */
    public static double height(double x, double z) {
        double h = natural(x, z);
        for (IslandSite s : IslandSite.values()) {
            double d = s.distance(x, z);
            double edge = s.radius + s.slope;
            if (d >= edge) continue;
            double t = d <= s.radius ? 0 : smooth((d - s.radius) / (edge - s.radius));
            h = lerp(t, s.floor, h);
        }
        return h;
    }

    private static double natural(double x, double z) {
        double dx = warpX(x, z), dz = warpZ(x, z);
        double r = Math.hypot(dx, dz);
        double a = Math.toDegrees(Math.atan2(dz, dx));
        double total = 0, ground = 0, shore = 0;
        for (IslandZone zone : IslandZone.sectors()) {
            double toBorder = (30 - angleDist(a, zone.angle)) * Math.PI / 180 * Math.max(r, 60);
            double w = smooth((toBorder + BLEND) / (2 * BLEND));
            if (w <= 0) continue;
            total += w;
            ground += w * land(zone, x, z);
            shore += w * zone.shore;
        }
        ground /= total;
        shore /= total;

        // Costa: la tierra baja hasta el mar en la anchura de cada zona y sigue bajando hasta el fondo.
        double e = r + 150 * fbm(x / 300, z / 300, 4, 21);
        double inland = RADIUS - e;
        double h = inland >= 0
                ? SEA + 0.6 + (ground - SEA - 0.6) * smooth(inland / shore)
                : Math.max(SEABED, SEA + 0.6 + inland * 0.28);

        // La montaña del centro se ve desde toda la isla.
        double peak = smooth((CENTER_RADIUS + 60 - r) / 130);
        return lerp(peak, h, IslandZone.CENTRO.base);
    }

    /** Suelo de cada zona, sin contar la costa. */
    private static double land(IslandZone zone, double x, double z) {
        return switch (zone) {
            case PRADERA -> {
                double hills = zone.base + zone.relief * fbm(x / 150, z / 150, 3, 31);
                // Ríos: donde este ruido cruza el cero.
                double river = Math.abs(noise(x / 230, z / 230, 32));
                yield river < 0.055 ? lerp(smooth(river / 0.055), SEA - 3.5, hills) : hills;
            }
            case BOSQUE -> zone.base + zone.relief * fbm(x / 110, z / 110, 4, 41);
            case SIERRA -> {
                double ridge = 1 - Math.abs(fbm(x / 210, z / 210, 4, 51)) * 2.1;
                yield zone.base - 14 + zone.relief * ridge * Math.max(0, ridge) + 5 * noise(x / 24, z / 24, 52);
            }
            case COSTA -> {
                // Playa abajo y acantilado arriba, con el corte marcado.
                double n = fbm(x / 170, z / 170, 3, 61);
                yield zone.base - 3 + zone.relief * 2.2 * smooth((n - 0.02) / 0.10) + 1.5 * noise(x / 40, z / 40, 62);
            }
            case PANTANO -> zone.base + 0.3 + zone.relief * fbm(x / 42, z / 42, 2, 71);
            case ALTIPLANO -> {
                // Meseta con barrancos: llano arriba, paredes a pico.
                double cut = Math.abs(noise(x / 160, z / 160, 81));
                double top = zone.base + zone.relief * noise(x / 90, z / 90, 82);
                yield lerp(smooth((cut - 0.04) / 0.06), top - 34, top);
            }
            case CENTRO -> zone.base;
        };
    }

    // ── Mapa ──────────────────────────────────────────────────────────────────

    /** Color de un punto en el mapa (0xRRGGBB): zona, altura y sombra. */
    public static int mapColor(double x, double z, double step) {
        double h = height(x, z);
        if (h <= SEA) {
            double depth = Math.min(1, (SEA - h) / 22);
            return mix(0x5B8FC7, 0x23365F, depth);
        }
        IslandZone zone = zoneAt(x, z);
        int color = switch (zone) {
            case PRADERA -> 0x9C7BD0;
            case BOSQUE -> 0x5F3F96;
            case SIERRA -> h > 138 ? 0xF1ECFA : 0x8D84A3;
            case COSTA -> h < 72 ? 0xE6D3B0 : 0xB08CC4;
            case PANTANO -> 0x5E6B58;
            case ALTIPLANO -> 0xC98A6B;
            case CENTRO -> 0xD9C46A;
        };
        double slope = (h - height(x - step, z - step)) / step;
        double light = Math.max(-0.45, Math.min(0.35, slope * 0.5));
        return light >= 0 ? mix(color, 0xFFFFFF, light) : mix(color, 0x140A24, -light);
    }

    private static int mix(int a, int b, double t) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int ca = a >> shift & 0xFF, cb = b >> shift & 0xFF;
            out |= (int) Math.round(ca + (cb - ca) * t) << shift;
        }
        return out;
    }

    // ── Ruido ─────────────────────────────────────────────────────────────────

    private static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }

    /** 0 hasta 0, 1 desde 1 y curva suave entre medias. */
    private static double smooth(double t) {
        if (t <= 0) return 0;
        if (t >= 1) return 1;
        return t * t * (3 - 2 * t);
    }

    /** Varias capas de ruido, cada una el doble de fina y la mitad de fuerte. Aproximadamente de -1 a 1. */
    private static double fbm(double x, double z, int octaves, int seed) {
        double sum = 0, amp = 1, norm = 0;
        for (int i = 0; i < octaves; i++) {
            sum += amp * noise(x, z, seed + i * 101);
            norm += amp;
            amp *= 0.5;
            x *= 2;
            z *= 2;
        }
        return sum / norm * 1.5;
    }

    /** Ruido de gradiente 2D, con semilla fija. */
    private static double noise(double x, double z, int seed) {
        int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
        double xf = x - xi, zf = z - zi;
        double u = xf * xf * xf * (xf * (xf * 6 - 15) + 10), v = zf * zf * zf * (zf * (zf * 6 - 15) + 10);
        double n = lerp(v,
                lerp(u, grad(xi, zi, seed, xf, zf), grad(xi + 1, zi, seed, xf - 1, zf)),
                lerp(u, grad(xi, zi + 1, seed, xf, zf - 1), grad(xi + 1, zi + 1, seed, xf - 1, zf - 1)));
        return n * 1.4;
    }

    private static double grad(int x, int z, int seed, double dx, double dz) {
        int h = x * 374761393 + z * 668265263 + seed * 1274126177;
        h = (h ^ h >>> 13) * 1103515245;
        h ^= h >>> 16;
        double a = (h & 1023) * (Math.PI * 2 / 1024);
        return Math.cos(a) * dx + Math.sin(a) * dz;
    }
}
