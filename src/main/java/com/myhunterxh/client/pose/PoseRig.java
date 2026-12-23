package com.myhunterxh.client.pose;

/**
 * Pasa una {@link Pose} a las seis piezas del modelo del jugador. Solo números, sin clases de Minecraft: cada pieza son
 * {@code x, y, z} (píxeles del modelo, +y hacia abajo) y {@code xRot, yRot, zRot} (radianes).
 */
public final class PoseRig {

    /** Orden de las piezas en {@link #solve}. */
    public static final PoseBone[] PARTS = {PoseBone.HEAD, PoseBone.BODY, PoseBone.RIGHT_ARM, PoseBone.LEFT_ARM,
            PoseBone.RIGHT_LEG, PoseBone.LEFT_LEG};

    private static final float[] WAIST_PIVOT = {0.0F, 12.0F, 0.0F};
    private static final float[] FEET_PIVOT = {0.0F, 24.0F, 0.0F};
    private static final float RAD = (float) (Math.PI / 180.0);

    private PoseRig() {}

    /**
     * Aplica la postura sobre las piezas ya colocadas por el juego. La cabeza suma su giro al de la mirada; el resto
     * de huesos sustituyen al del juego según su peso.
     *
     * @param legs cuánto mandan las piernas de la postura (0 si va andando, para que siga andando)
     * @param aim  grados que los brazos acompañan a la mirada
     */
    public static void solve(float[][] parts, Pose pose, float weight, float legs, float aim) {
        for (int i = 0; i < PARTS.length; i++) {
            PoseBone bone = PARTS[i];
            float[] part = parts[i], v = pose.of(bone);
            boolean leg = bone == PoseBone.RIGHT_LEG || bone == PoseBone.LEFT_LEG;
            float w = pose.weight(bone) * weight * (leg ? legs : 1.0F);
            if (w <= 0.0F) continue;
            if (bone == PoseBone.HEAD) {
                for (int k = 0; k < 3; k++) part[3 + k] += v[k] * RAD * w;
            } else {
                float extra = bone == PoseBone.RIGHT_ARM || bone == PoseBone.LEFT_ARM ? aim : 0.0F;
                part[3] += ((v[0] + extra) * RAD - part[3]) * w;
                part[4] += (v[1] * RAD - part[4]) * w;
                part[5] += (v[2] * RAD - part[5]) * w;
            }
            part[0] += v[3] * w;
            part[1] -= v[4] * w;
            part[2] += v[5] * w;
        }
        group(parts, 0, 4, pose, PoseBone.WAIST, weight, WAIST_PIVOT);
        group(parts, 0, 6, pose, PoseBone.ROOT, weight * legs, FEET_PIVOT);
    }

    /** Gira y desplaza juntas las piezas {@code from..to} alrededor de {@code pivot}. */
    private static void group(float[][] parts, int from, int to, Pose pose, PoseBone bone, float weight, float[] pivot) {
        float w = pose.weight(bone) * weight;
        if (w <= 0.0F) return;
        float[] v = pose.of(bone);
        float[] m = matrix(v[0] * RAD * w, v[1] * RAD * w, v[2] * RAD * w);
        for (int i = from; i < to; i++) {
            float[] p = parts[i];
            float dx = p[0] - pivot[0], dy = p[1] - pivot[1], dz = p[2] - pivot[2];
            p[0] = m[0] * dx + m[1] * dy + m[2] * dz + pivot[0] + v[3] * w;
            p[1] = m[3] * dx + m[4] * dy + m[5] * dz + pivot[1] - v[4] * w;
            p[2] = m[6] * dx + m[7] * dy + m[8] * dz + pivot[2] + v[5] * w;
            if (i == 0) continue; // la cabeza se mueve con el cuerpo pero sigue mirando adonde mira el jugador
            float[] r = multiply(m, matrix(p[3], p[4], p[5]));
            float sy = Math.max(-1.0F, Math.min(1.0F, -r[6]));
            p[4] = (float) Math.asin(sy);
            p[3] = (float) Math.atan2(r[7], r[8]);
            p[5] = (float) Math.atan2(r[3], r[0]);
        }
    }

    /** Matriz de giro Z·Y·X, el orden de las piezas de Minecraft. Por filas. */
    public static float[] matrix(float x, float y, float z) {
        float cx = (float) Math.cos(x), sx = (float) Math.sin(x);
        float cy = (float) Math.cos(y), sy = (float) Math.sin(y);
        float cz = (float) Math.cos(z), sz = (float) Math.sin(z);
        return new float[] {
                cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx,
                sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx,
                -sy, cy * sx, cy * cx};
    }

    private static float[] multiply(float[] a, float[] b) {
        float[] o = new float[9];
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                o[r * 3 + c] = a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c];
            }
        }
        return o;
    }
}
