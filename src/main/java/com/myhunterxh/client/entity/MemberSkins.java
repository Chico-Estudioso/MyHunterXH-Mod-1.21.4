package com.myhunterxh.client.entity;

import com.mojang.blaze3d.platform.NativeImage;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.render.Pixels;
import com.myhunterxh.company.Huntmaster;
import com.myhunterxh.company.Job;
import com.myhunterxh.company.Look;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Las caras de la gente del clan, pintadas aquí con su semilla y su oficio. El mapa es el de {@code nen_npc.geo.json}: una skin clásica de
 * 64×64 en la que los dos brazos comparten dibujo, y las dos piernas también.
 */
public final class MemberSkins {

    private record Key(long seed, Job job) {}

    private static final Map<Key, ResourceLocation> DONE = new HashMap<>();

    private MemberSkins() {}

    public static ResourceLocation texture(long seed, Job job) {
        return DONE.computeIfAbsent(new Key(seed, job), k -> {
            ResourceLocation id = MyHunterXH.id("clan/" + Long.toHexString(seed) + job.id);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(paint(seed, job)));
            return id;
        });
    }

    /** Al salir del mundo: la próxima vez se pintan solo las que hagan falta. */
    public static void clear() {
        DONE.values().forEach(id -> Minecraft.getInstance().getTextureManager().release(id));
        DONE.clear();
    }

    // ── Pintar ────────────────────────────────────────────────────────────────

    private enum Face { TOP, BOTTOM, RIGHT, FRONT, LEFT, BACK }

    /** Color de un píxel de una cara, contando desde su esquina de arriba a la izquierda; 0 lo deja transparente. */
    @FunctionalInterface
    private interface Painter { int color(Face face, int x, int y); }

    /** Pinta una caja del modelo en su sitio del mapa. */
    private static void box(NativeImage image, Random noise, int u, int v, int w, int h, int d, Painter p) {
        face(image, noise, u + d, v, w, d, Face.TOP, p);
        face(image, noise, u + d + w, v, w, d, Face.BOTTOM, p);
        face(image, noise, u, v + d, d, h, Face.RIGHT, p);
        face(image, noise, u + d, v + d, w, h, Face.FRONT, p);
        face(image, noise, u + d + w, v + d, d, h, Face.LEFT, p);
        face(image, noise, u + d + w + d, v + d, w, h, Face.BACK, p);
    }

    private static void face(NativeImage image, Random noise, int x0, int y0, int w, int h, Face face, Painter p) {
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = p.color(face, x, y);
            if (c == 0) continue;
            float f = 0.94F + noise.nextFloat() * 0.12F; // un poco de grano para que no quede plano
            Pixels.set(image, x0 + x, y0 + y, 0xFF000000 | shade(c >> 16, f) << 16 | shade(c >> 8, f) << 8 | shade(c, f));
        }
    }

    private static int shade(int channel, float f) { return Math.min(255, (int) ((channel & 0xFF) * f)); }

    private static int mix(int a, int b, float t) {
        int out = 0xFF000000;
        for (int s = 0; s <= 16; s += 8) out |= (int) ((a >> s & 0xFF) + ((b >> s & 0xFF) - (a >> s & 0xFF)) * t) << s;
        return out;
    }

    private static NativeImage paint(long seed, Job job) {
        Look look = Look.of(seed);
        NativeImage image = new NativeImage(64, 64, true);
        Random noise = new Random(seed * 31 + 7);
        int skin = look.skinColor(), hair = look.hairColor(), shirt = look.shirtColor(job), pants = look.pantsColor(job), shoes = look.shoeColor();
        int style = look.hairStyle();
        boolean stripes = job == Job.NINGUNO && new Random(seed ^ 0x5DEECE66DL).nextBoolean();
        int[] down = {0, 2, 3, 5, 8, 4}; // hasta dónde baja el pelo por los lados

        box(image, noise, 0, 0, 8, 8, 8, (face, x, y) -> switch (face) {
            case TOP -> style == 0 ? mix(skin, hair, 0.55F) : hair;
            case BOTTOM -> skin;
            case BACK -> style == 0 ? y == 0 ? mix(skin, hair, 0.5F) : skin : y < Math.min(8, down[style] + 2) ? hair : skin;
            case RIGHT, LEFT -> style > 0 && (y < down[style] || y < down[style] + 2 && (face == Face.RIGHT ? x <= 2 : x >= 5)) ? hair : skin;
            case FRONT -> head(look, style, x, y, skin, hair);
        });
        int hat = switch (job) {
            case LABRIEGO -> 0xFFE2C275;
            case MINERO -> 0xFFF4A300;
            case CONSTRUCTOR -> 0xFFF2D13C;
            default -> 0;
        };
        int band = switch (job) {
            case ALUMNO -> 0xFF5FC8FF;
            case INSTRUCTOR -> 0xFFB07CFF;
            case SANADOR -> 0xFFFFFFFF;
            case HERRERO -> 0xFF8A3A20;
            default -> 0;
        };
        // Por encima: casco o sombrero, cinta, o el volumen del pelo de punta y de la melena.
        box(image, noise, 32, 0, 8, 8, 8, (face, x, y) -> {
            if (hat != 0) return face == Face.TOP || face != Face.BOTTOM && y < 2 ? face == Face.FRONT && job == Job.MINERO && y == 1 && (x == 3 || x == 4) ? 0xFFFFF4B0 : hat
                    : face != Face.BOTTOM && y == 2 ? mix(hat, 0xFF5A3A1A, 0.6F) : 0;
            if (band != 0 && face != Face.TOP && face != Face.BOTTOM && y == 2) return band;
            if (style == 2) return face == Face.TOP ? (x * 7 + y * 5) % 3 == 0 ? hair : 0 : face != Face.BOTTOM && y == 0 && x % 2 == 0 ? hair : 0;
            return style == 4 && (face == Face.BACK || (face == Face.RIGHT ? x <= 4 : face == Face.LEFT && x >= 3)) && y > 1 ? mix(hair, 0xFF000000, 0.1F) : 0;
        });

        box(image, noise, 16, 16, 8, 12, 4, (face, x, y) -> body(job, face, x, y, skin, shirt, pants, stripes));
        // La melena o la coleta, por la espalda.
        boolean mauro = seed == Huntmaster.SEED;
        box(image, noise, 16, 32, 8, 12, 4, (face, x, y) -> mauro ? vest(face, x, y) : face != Face.BACK ? 0
                : style == 4 && y < 5 - (x == 0 || x == 7 ? 1 : 0) || style == 5 && y < 7 && (x == 3 || x == 4) ? hair : 0);

        int sleeve = switch (job) {
            case LENADOR, MERCADER, SANADOR -> 11;
            case INSTRUCTOR, ALUMNO -> 8;
            default -> 4;
        };
        box(image, noise, 40, 16, 4, 12, 4, (face, x, y) -> switch (face) {
            case TOP -> cloth(job, shirt, x, y, stripes);
            case BOTTOM -> skin;
            default -> y < sleeve ? cloth(job, shirt, x, y, stripes) : job == Job.HERRERO && y > 8 ? 0xFF6B4426 : y == sleeve ? mix(skin, 0xFF000000, 0.12F) : skin;
        });
        box(image, noise, 0, 16, 4, 12, 4, (face, x, y) -> switch (face) {
            case TOP -> pants;
            case BOTTOM -> shoes;
            default -> y >= 10 ? shoes : y == 9 ? mix(shoes, pants, 0.5F) : pants;
        });
        return image;
    }

    /** El chaleco de piel de Mauro, con su cuello claro. */
    private static int vest(Face face, int x, int y) {
        if (face == Face.TOP) return 0xFFCDB894;
        if (face == Face.BOTTOM || y > 9) return 0;
        if (y < 2) return (x + y) % 2 == 0 ? 0xFFE3D3B4 : 0xFFCDB894;
        return face == Face.FRONT && x >= 2 && x <= 5 ? 0 : (x * 3 + y) % 7 == 0 ? 0xFF5A3C24 : 0xFF6B4A2E;
    }

    private static int head(Look look, int style, int x, int y, int skin, int hair) {
        if (style > 0 && y == 0) return hair;
        if (style >= 2 && y == 1 && (x <= 1 || x >= 6 || x == 3)) return hair;
        if ((style == 3 || style == 4) && (x == 0 || x == 7) && y <= 5) return hair;
        if (y == 3 && (x == 1 || x == 2 || x == 5 || x == 6)) return mix(hair, 0xFF000000, 0.25F);
        if (y == 4 && (x == 1 || x == 6)) return 0xFFF4F4F4;
        if (y == 4 && (x == 2 || x == 5)) return look.eyeColor();
        if (y == 5 && look.freckles() && (x == 1 || x == 6)) return mix(skin, 0xFF8B4513, 0.25F);
        if (y == 5 && (x == 3 || x == 4)) return mix(skin, 0xFF000000, 0.12F);
        return y == 6 && (x == 3 || x == 4) ? mix(skin, 0xFF8E3B3B, 0.45F) : skin;
    }

    /** La tela de la camisa, igual en el cuerpo que en las mangas. */
    private static int cloth(Job job, int shirt, int x, int y, boolean stripes) {
        return switch (job) {
            case LENADOR -> x % 4 == 0 || y % 4 == 0 ? mix(shirt, 0xFF000000, 0.45F) : shirt;
            case MINERO -> y % 5 == 4 ? mix(shirt, 0xFF000000, 0.3F) : shirt;
            case MERCADER -> y == 10 ? 0xFFD4AF37 : shirt;
            default -> stripes && y % 3 == 0 ? mix(shirt, 0xFFFFFFFF, 0.35F) : shirt;
        };
    }

    private static int body(Job job, Face face, int x, int y, int skin, int shirt, int pants, boolean stripes) {
        if (face == Face.TOP) return shirt;
        if (face == Face.BOTTOM) return pants;
        boolean gi = job == Job.INSTRUCTOR || job == Job.ALUMNO;
        if (gi && (y == 9 || y == 10 && face == Face.FRONT && (x == 3 || x == 4))) return job == Job.INSTRUCTOR ? 0xFFB07CFF : 0xFF5FC8FF; // el cinturón
        if (y == 11) return mix(pants, 0xFF000000, 0.35F);
        boolean front = face == Face.FRONT, back = face == Face.BACK;
        if (front && y == 0 && (x == 3 || x == 4)) return skin;
        switch (job) {
            case LABRIEGO -> {
                if ((front || back) && (y >= 4 || x == 1 || x == 6)) return pants; // peto
            }
            case HERRERO -> {
                if (front && x >= 1 && x <= 6 && y >= 2) return (x + y) % 6 == 0 ? 0xFF5E3B21 : 0xFF6B4426; // delantal de cuero
            }
            case MINERO -> {
                if ((front || back) && (x == 2 || x == 5)) return 0xFF6D4C2F; // tirantes
            }
            case MERCADER -> {
                if (front && (x == 3 || x == 4)) return 0xFFD4AF37;
                if (y == 6) return 0xFF5B3A1A;
            }
            case CONSTRUCTOR -> {
                if ((front || back) && (y == 5 || y == 8)) return 0xFFF4F1D0; // bandas claras del chaleco
                if (front && (x == 3 || x == 4)) return 0xFF4A4A52;
            }
            case SANADOR -> {
                if (front && x == 5 && y >= 3 && y <= 5 || front && y == 4 && x >= 4 && x <= 6) return 0xFFD0453A; // la cruz
            }
            case INSTRUCTOR, ALUMNO -> {
                if (front && y < 8 && (x == 3 + y / 2 || y < 4 && x == 4 - y)) return mix(shirt, 0xFF000000, job == Job.ALUMNO ? 0.25F : 0.5F); // el cruce del kimono
            }
            default -> { }
        }
        return cloth(job, shirt, x, y, stripes);
    }
}
