package com.myhunterxh.dimension.continent;

import com.myhunterxh.dimension.ShapeNoise;

import java.util.function.IntBinaryOperator;

/**
 * Pincel para construcciones enormes. Las coordenadas son las del lugar: {@code y = 0} es donde se pisa en su centro.
 * Cada chunk pide el plano entero, así que cada figura solo recorre la parte que cae dentro de su recorte. Sin clases de
 * Minecraft, para poder dibujar los planos fuera del juego.
 */
public final class Brush {

    /** Dónde acaba cada bloque. {@code block}: id con sus propiedades, como en {@code /setblock}. */
    @FunctionalInterface
    public interface Out {
        void set(int x, int y, int z, String block);
    }

    /** Qué bloque va en cada punto; {@code null} lo deja como estaba. */
    @FunctionalInterface
    public interface Paint {
        String at(int x, int y, int z);
    }

    private final Out out;
    /** Altura del último bloque del terreno en cada columna. */
    private final IntBinaryOperator ground;
    private final int minX, maxX, minZ, maxZ;

    public Brush(Out out, IntBinaryOperator ground, int minX, int maxX, int minZ, int maxZ) {
        this.out = out;
        this.ground = ground;
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;
    }

    // ── Pinturas ──────────────────────────────────────────────────────────────

    /** Uno de estos bloques al azar, siempre el mismo en cada punto. Repetir uno lo hace más frecuente. */
    public static Paint of(String... blocks) {
        if (blocks.length == 1) return (x, y, z) -> blocks[0];
        return (x, y, z) -> blocks[(int) (ShapeNoise.chance(x + y * 57, z - y * 31, 77) * blocks.length)];
    }

    static double chance(int x, int y, int z, int seed) {
        return ShapeNoise.chance(x + y * 57, z - y * 31, seed);
    }

    // ── Figuras ───────────────────────────────────────────────────────────────

    public int ground(int x, int z) { return ground.applyAsInt(x, z); }

    private boolean clips(double x1, double x2, double z1, double z2) {
        return x2 < minX || x1 > maxX || z2 < minZ || z1 > maxZ;
    }

    public void set(int x, int y, int z, String block) {
        if (block != null && x >= minX && x <= maxX && z >= minZ && z <= maxZ) out.set(x, y, z, block);
    }

    public void box(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) {
        for (int x = Math.max(x1, minX); x <= Math.min(x2, maxX); x++) {
            for (int z = Math.max(z1, minZ); z <= Math.min(z2, maxZ); z++) {
                for (int y = y1; y <= y2; y++) set(x, y, z, paint.at(x, y, z));
            }
        }
    }

    public void box(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        box(x1, y1, z1, x2, y2, z2, (x, y, z) -> block);
    }

    /** Elipsoide. {@code hollow} es el grosor de la cáscara, o 0 para que sea maciza. */
    public void ball(double cx, double cy, double cz, double rx, double ry, double rz, double hollow, Paint paint) {
        if (clips(cx - rx, cx + rx, cz - rz, cz + rz)) return;
        for (int x = Math.max((int) Math.ceil(cx - rx), minX); x <= Math.min((int) Math.floor(cx + rx), maxX); x++) {
            for (int z = Math.max((int) Math.ceil(cz - rz), minZ); z <= Math.min((int) Math.floor(cz + rz), maxZ); z++) {
                double flat = sq((x - cx) / rx) + sq((z - cz) / rz);
                if (flat > 1) continue;
                for (int y = (int) Math.ceil(cy - ry); y <= Math.floor(cy + ry); y++) {
                    if (flat + sq((y - cy) / ry) > 1) continue;
                    if (hollow > 0 && rx > hollow && ry > hollow && rz > hollow
                            && sq((x - cx) / (rx - hollow)) + sq((y - cy) / (ry - hollow)) + sq((z - cz) / (rz - hollow)) < 1) continue;
                    set(x, y, z, paint.at(x, y, z));
                }
            }
        }
    }

    public void ball(double cx, double cy, double cz, double r, Paint paint) {
        ball(cx, cy, cz, r, r, r, 0, paint);
    }

    /** Tubo de un punto a otro que cambia de grosor, con las puntas redondas. {@code inner} vacía el centro (0 = macizo). */
    public void tube(double x1, double y1, double z1, double r1, double x2, double y2, double z2, double r2, double inner, Paint paint) {
        double big = Math.max(r1, r2);
        if (clips(Math.min(x1, x2) - big, Math.max(x1, x2) + big, Math.min(z1, z2) - big, Math.max(z1, z2) + big)) return;
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1, length = Math.max(1e-6, dx * dx + dy * dy + dz * dz);
        int low = (int) Math.ceil(Math.min(y1 - r1, y2 - r2)), high = (int) Math.floor(Math.max(y1 + r1, y2 + r2));
        for (int x = Math.max((int) Math.ceil(Math.min(x1, x2) - big), minX); x <= Math.min((int) Math.floor(Math.max(x1, x2) + big), maxX); x++) {
            for (int z = Math.max((int) Math.ceil(Math.min(z1, z2) - big), minZ); z <= Math.min((int) Math.floor(Math.max(z1, z2) + big), maxZ); z++) {
                for (int y = low; y <= high; y++) {
                    double t = Math.max(0, Math.min(1, ((x - x1) * dx + (y - y1) * dy + (z - z1) * dz) / length));
                    double d = sq(x - x1 - dx * t) + sq(y - y1 - dy * t) + sq(z - z1 - dz * t), r = r1 + (r2 - r1) * t;
                    if (d <= r * r && (inner <= 0 || d >= sq(r * inner))) set(x, y, z, paint.at(x, y, z));
                }
            }
        }
    }

    public void tube(double x1, double y1, double z1, double r1, double x2, double y2, double z2, double r2, Paint paint) {
        tube(x1, y1, z1, r1, x2, y2, z2, r2, 0, paint);
    }

    /** Disco de una capa o cilindro de pie, de {@code from} a {@code to}; {@code inner} deja un hueco (0 = macizo). */
    public void disc(double cx, double cz, double inner, double outer, int from, int to, Paint paint) {
        if (clips(cx - outer, cx + outer, cz - outer, cz + outer)) return;
        for (int x = Math.max((int) Math.ceil(cx - outer), minX); x <= Math.min((int) Math.floor(cx + outer), maxX); x++) {
            for (int z = Math.max((int) Math.ceil(cz - outer), minZ); z <= Math.min((int) Math.floor(cz + outer), maxZ); z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d > outer || d < inner) continue;
                for (int y = from; y <= to; y++) set(x, y, z, paint.at(x, y, z));
            }
        }
    }

    /** Pinta la piel del terreno en un círculo. */
    public void skin(double cx, double cz, double radius, Paint paint) {
        if (clips(cx - radius, cx + radius, cz - radius, cz + radius)) return;
        for (int x = Math.max((int) Math.ceil(cx - radius), minX); x <= Math.min((int) Math.floor(cx + radius), maxX); x++) {
            for (int z = Math.max((int) Math.ceil(cz - radius), minZ); z <= Math.min((int) Math.floor(cz + radius), maxZ); z++) {
                if (Math.hypot(x - cx, z - cz) > radius) continue;
                int y = ground(x, z);
                set(x, y, z, paint.at(x, y, z));
            }
        }
    }

    /** Arco en un plano: puntos sucesivos unidos por tubos. {@code points}: x, y, z, radio. */
    public void path(Paint paint, double... points) {
        for (int i = 0; i + 7 < points.length; i += 4) {
            tube(points[i], points[i + 1], points[i + 2], points[i + 3], points[i + 4], points[i + 5], points[i + 6], points[i + 7], paint);
        }
    }

    static double sq(double v) { return v * v; }
}
