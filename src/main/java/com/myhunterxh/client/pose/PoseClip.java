package com.myhunterxh.client.pose;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Una animación del jugador leída del JSON que exporta Blockbench (formato Bedrock o GeckoLib). Admite giros y
 * posiciones con números, fotogramas con {@code vector}/{@code post} y las curvas {@code easing} más comunes; no
 * admite fórmulas Molang.
 */
public final class PoseClip {

    private record Key(float time, float[] value, String easing) {}

    private final Map<PoseBone, List<Key>> rotation = new HashMap<>();
    private final Map<PoseBone, List<Key>> position = new HashMap<>();
    private final float length;
    private final boolean loop;

    private PoseClip(float length, boolean loop) {
        this.length = length;
        this.loop = loop;
    }

    /** Duración en segundos. */
    public float length() { return length; }

    /** Lee todas las animaciones de un archivo. */
    public static Map<String, PoseClip> parseAll(JsonObject file) {
        Map<String, PoseClip> out = new HashMap<>();
        JsonObject animations = file.getAsJsonObject("animations");
        for (Map.Entry<String, JsonElement> e : animations.entrySet()) {
            out.put(e.getKey(), parse(e.getValue().getAsJsonObject()));
        }
        return out;
    }

    private static PoseClip parse(JsonObject json) {
        Map<PoseBone, List<Key>> rot = new HashMap<>(), pos = new HashMap<>();
        float last = 0.0F;
        JsonObject bones = json.has("bones") ? json.getAsJsonObject("bones") : new JsonObject();
        for (PoseBone bone : PoseBone.values()) {
            if (!bones.has(bone.id)) continue;
            JsonObject b = bones.getAsJsonObject(bone.id);
            if (b.has("rotation")) rot.put(bone, keys(b.get("rotation")));
            if (b.has("position")) pos.put(bone, keys(b.get("position")));
        }
        for (Map<PoseBone, List<Key>> tracks : List.of(rot, pos)) {
            for (List<Key> keys : tracks.values()) last = Math.max(last, keys.get(keys.size() - 1).time);
        }
        boolean loop = json.has("loop") && json.get("loop").isJsonPrimitive()
                && json.getAsJsonPrimitive("loop").isBoolean() && json.get("loop").getAsBoolean();
        PoseClip clip = new PoseClip(json.has("animation_length") ? json.get("animation_length").getAsFloat() : last, loop);
        clip.rotation.putAll(rot);
        clip.position.putAll(pos);
        return clip;
    }

    private static List<Key> keys(JsonElement track) {
        List<Key> out = new ArrayList<>();
        if (track.isJsonObject() && !track.getAsJsonObject().has("vector")) {
            for (Map.Entry<String, JsonElement> e : track.getAsJsonObject().entrySet()) {
                out.add(key(Float.parseFloat(e.getKey()), e.getValue()));
            }
            out.sort(Comparator.comparingDouble(k -> k.time));
        } else {
            out.add(key(0.0F, track));
        }
        return out;
    }

    private static Key key(float time, JsonElement value) {
        String easing = "linear";
        JsonElement vec = value;
        if (value.isJsonObject()) {
            JsonObject o = value.getAsJsonObject();
            if (o.has("easing")) easing = o.get("easing").getAsString();
            else if (o.has("lerp_mode") && "catmullrom".equals(o.get("lerp_mode").getAsString())) easing = "easeInOutSine";
            vec = o.has("vector") ? o.get("vector") : o.get("post");
            if (vec.isJsonObject()) vec = vec.getAsJsonObject().get("vector");
        }
        float[] v = new float[3];
        if (vec.isJsonArray()) {
            JsonArray a = vec.getAsJsonArray();
            for (int i = 0; i < 3; i++) v[i] = a.get(i).getAsFloat();
        } else {
            v[0] = v[1] = v[2] = vec.getAsFloat();
        }
        return new Key(time, v, easing);
    }

    /** La postura a los {@code seconds}. Pasado el final, repite si es un bucle o se queda en el último fotograma. */
    public Pose sample(float seconds) {
        float t = loop && length > 0.0F ? seconds % length : Math.min(seconds, length);
        Pose out = new Pose();
        for (PoseBone bone : PoseBone.values()) {
            List<Key> r = rotation.get(bone), p = position.get(bone);
            if (r == null && p == null) continue;
            if (r != null) at(r, t, out.of(bone), 0);
            if (p != null) at(p, t, out.of(bone), 3);
            out.weight[bone.ordinal()] = 1.0F;
        }
        return out;
    }

    private static void at(List<Key> keys, float t, float[] out, int offset) {
        Key prev = keys.get(0), next = prev;
        for (Key k : keys) {
            next = k;
            if (k.time >= t) break;
            prev = k;
        }
        float span = next.time - prev.time;
        float f = span <= 0.0F ? (t >= next.time ? 1.0F : 0.0F) : Math.max(0.0F, Math.min(1.0F, (t - prev.time) / span));
        f = ease(next.easing, f);
        for (int i = 0; i < 3; i++) out[offset + i] = prev.value[i] + (next.value[i] - prev.value[i]) * f;
    }

    /** Las curvas de GeckoLib. Una desconocida se trata como línea recta. */
    static float ease(String name, float t) {
        return switch (name) {
            case "step" -> t >= 1.0F ? 1.0F : 0.0F;
            case "easeInSine" -> 1.0F - (float) Math.cos(t * Math.PI / 2);
            case "easeOutSine" -> (float) Math.sin(t * Math.PI / 2);
            case "easeInOutSine" -> 0.5F - 0.5F * (float) Math.cos(t * Math.PI);
            case "easeInQuad" -> t * t;
            case "easeOutQuad" -> 1.0F - (1.0F - t) * (1.0F - t);
            case "easeInOutQuad" -> t < 0.5F ? 2.0F * t * t : 1.0F - 2.0F * (1.0F - t) * (1.0F - t);
            case "easeInCubic" -> t * t * t;
            case "easeOutCubic" -> 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
            case "easeInOutCubic" -> t < 0.5F ? 4.0F * t * t * t : 1.0F - 4.0F * (1.0F - t) * (1.0F - t) * (1.0F - t);
            case "easeOutBack" -> {
                float u = t - 1.0F;
                yield 1.0F + 2.70158F * u * u * u + 1.70158F * u * u;
            }
            case "easeInBack" -> 2.70158F * t * t * t - 1.70158F * t * t;
            case "easeOutElastic" -> t <= 0.0F || t >= 1.0F ? t
                    : (float) (Math.pow(2, -10 * t) * Math.sin((t * 10 - 0.75) * 2 * Math.PI / 3) + 1);
            default -> t;
        };
    }
}
