package com.myhunterxh.dimension;

/** Ruido y curvas con las que se dibujan Pórpora y el mundo exterior. Sin clases de Minecraft y sin estado. */
public final class ShapeNoise {

    private ShapeNoise() {}

    public static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }

    /** 0 hasta 0, 1 desde 1 y curva suave entre medias. */
    public static double smooth(double t) {
        if (t <= 0) return 0;
        if (t >= 1) return 1;
        return t * t * (3 - 2 * t);
    }

    /** Varias capas de ruido, cada una el doble de fina y la mitad de fuerte. Aproximadamente de -1 a 1. */
    public static double fbm(double x, double z, int octaves, int seed) {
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
    public static double noise(double x, double z, int seed) {
        int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
        double xf = x - xi, zf = z - zi;
        double u = xf * xf * xf * (xf * (xf * 6 - 15) + 10), v = zf * zf * zf * (zf * (zf * 6 - 15) + 10);
        double n = lerp(v,
                lerp(u, grad(xi, zi, seed, xf, zf), grad(xi + 1, zi, seed, xf - 1, zf)),
                lerp(u, grad(xi, zi + 1, seed, xf, zf - 1), grad(xi + 1, zi + 1, seed, xf - 1, zf - 1)));
        return n * 1.4;
    }

    private static double grad(int x, int z, int seed, double dx, double dz) {
        double a = (hash(x, z, seed) & 1023) * (Math.PI * 2 / 1024);
        return Math.cos(a) * dx + Math.sin(a) * dz;
    }

    private static int hash(int x, int z, int seed) {
        int h = x * 374761393 + z * 668265263 + seed * 1274126177;
        h = (h ^ h >>> 13) * 1103515245;
        return h ^ h >>> 16;
    }

    /** Un número fijo entre 0 y 1 para una casilla. */
    public static double chance(int x, int z, int seed) {
        int h = hash(x, z, seed);
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        return ((h ^ h >>> 12) >>> 8) / (double) (1 << 24);
    }

    /** Distancia en grados entre dos ángulos, de 0 a 180. */
    public static double angleDist(double a, double b) {
        double d = Math.abs(a - b) % 360;
        return d > 180 ? 360 - d : d;
    }

    /** Mezcla de dos colores 0xRRGGBB. */
    public static int mix(int a, int b, double t) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int ca = a >> shift & 0xFF, cb = b >> shift & 0xFF;
            out |= (int) Math.round(ca + (cb - ca) * t) << shift;
        }
        return out;
    }
}
