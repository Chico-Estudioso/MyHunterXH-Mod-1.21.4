package com.myhunterxh.hatsu.umbrella;

import java.util.HashMap;
import java.util.Map;

/**
 * Misiones de confianza por mentor (rework de aprendizaje). Cada mentor pide algo temático
 * ("mixto por mentor") que hay que cumplir para que te enseñe su Hatsu-paraguas:
 * <ul>
 *   <li>{@link Kind#HUNT}: derrotar {@code required} enemigos (target "any" = cualquiera).</li>
 *   <li>{@link Kind#DELIVER}: entregarle {@code required} unidades del item {@code target}.</li>
 *   <li>{@link Kind#SPAR}: vencerle en un sparring a KO.</li>
 * </ul>
 */
public final class MentorMissions {

    private MentorMissions() {}

    public enum Kind { HUNT, DELIVER, SPAR }

    public record Spec(Kind kind, String target, int required, String desc) {}

    private static final Map<String, Spec> BY_MENTOR = new HashMap<>();

    static { build(); }

    private static void def(String mentorId, Kind kind, String target, int required, String desc) {
        BY_MENTOR.put(mentorId, new Spec(kind, target, required, desc));
    }

    private static void build() {
        def("gon", Kind.SPAR, "", 1, "Demuéstrale tu valía: vence a Gon en un sparring a KO.");
        def("killua", Kind.HUNT, "any", 10, "Cazador nato: derrota a 10 enemigos.");
        def("leorio", Kind.DELIVER, "minecraft:gold_ingot", 8, "Tráele 8 lingotes de oro.");
        def("kurapika", Kind.DELIVER, "minecraft:ender_eye", 4, "Reúne 4 Ojos de Ender para él.");
        def("illumi", Kind.HUNT, "any", 12, "Trabajo de asesino: elimina a 12 enemigos.");
        def("pairo", Kind.DELIVER, "myhunterxh:nen_gem", 2, "Tráele 2 Gemas de Nen.");
        def("biscuit", Kind.SPAR, "", 1, "Supera su entrenamiento: vence a Bisky en un sparring.");
        def("hisoka", Kind.SPAR, "", 1, "Diviértele: vence a Hisoka en un sparring.");
        def("razor", Kind.SPAR, "", 1, "Gánale un asalto: vence a Razor en un sparring.");
        def("shizuku", Kind.DELIVER, "myhunterxh:nen_gem", 2, "Tráele 2 Gemas de Nen.");
        def("kortopi", Kind.DELIVER, "minecraft:diamond", 2, "Tráele 2 diamantes para copiar.");
        def("pouf", Kind.HUNT, "any", 12, "Limpia la colmena: elimina a 12 enemigos.");
        def("uvogin", Kind.SPAR, "", 1, "Choca de frente: vence a Uvogin en un sparring.");
        def("silva", Kind.SPAR, "", 1, "Gánate su respeto: vence a Silva en un sparring.");
        def("meruem", Kind.SPAR, "", 1, "Desafía al Rey: vence a Meruem en un sparring.");
        def("neferpitou", Kind.HUNT, "any", 16, "Caza mayor: derrota a 16 enemigos.");
        def("morel", Kind.HUNT, "any", 16, "Despeja la zona: derrota a 16 enemigos.");
        def("ging", Kind.DELIVER, "minecraft:diamond", 3, "Tráele 3 diamantes (a Ging le va el tesoro).");
    }

    /** Spec de la misión de confianza del mentor (null si el mentor no tiene paraguas). */
    public static Spec spec(String mentorId) {
        return BY_MENTOR.get(mentorId);
    }
}
