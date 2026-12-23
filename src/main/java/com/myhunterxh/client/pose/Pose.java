package com.myhunterxh.client.pose;

/**
 * Una postura: giro (grados) y desplazamiento (píxeles, +y hacia arriba) de cada hueso, con el mismo convenio que
 * Blockbench. {@code weight} dice cuánto manda la postura sobre la del juego (0 = el hueso no se toca).
 */
public final class Pose {

    public static final int BONES = PoseBone.values().length;

    /** rx, ry, rz, px, py, pz de cada hueso. */
    public final float[][] v = new float[BONES][6];
    public final float[] weight = new float[BONES];

    public float[] of(PoseBone bone) { return v[bone.ordinal()]; }
    public float weight(PoseBone bone) { return weight[bone.ordinal()]; }

    /** Mezcla hacia {@code to}: 0 deja esta postura, 1 la sustituye. Un hueso que solo está en una entra o sale poco a poco. */
    public Pose blend(Pose to, float t) {
        Pose out = new Pose();
        for (int b = 0; b < BONES; b++) {
            float wa = weight[b], wb = to.weight[b];
            for (int k = 0; k < 6; k++) {
                float a = wa > 0.0F ? v[b][k] : to.v[b][k];
                float c = wb > 0.0F ? to.v[b][k] : v[b][k];
                out.v[b][k] = a + (c - a) * t;
            }
            out.weight[b] = wa + (wb - wa) * t;
        }
        return out;
    }

    /** La misma postura vista en un espejo. */
    public Pose mirrored() {
        Pose out = new Pose();
        for (PoseBone bone : PoseBone.values()) {
            float[] from = of(bone), to = out.of(bone.mirrored());
            to[0] = from[0];
            to[1] = -from[1];
            to[2] = -from[2];
            to[3] = -from[3];
            to[4] = from[4];
            to[5] = from[5];
            out.weight[bone.mirrored().ordinal()] = weight(bone);
        }
        return out;
    }
}
