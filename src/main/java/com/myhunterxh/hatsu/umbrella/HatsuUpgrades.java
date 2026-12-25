package com.myhunterxh.hatsu.umbrella;

import com.myhunterxh.nen.capability.INenCapability;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Nodos de <b>mejora</b> del árbol estilo skill-tree (rework de aprendizaje). Entre los nodos de técnica
 * hay nodos de mejora que dan un bonus a TODAS las técnicas de ese Hatsu-paraguas (daño, coste de aura o
 * cooldown). Se pagan con <b>puntos de habilidad</b> derivados: total = nivel de Cazador, gastados = suma
 * de costes de las mejoras compradas. (Los nodos de técnica siguen con sus requisitos en {@link HatsuUmbrellas}.)
 */
public final class HatsuUpgrades {

    private HatsuUpgrades() {}

    public enum Kind { DAMAGE, AURA, COOLDOWN, MAX_AURA, REGEN }

    /**
     * Un nodo de mejora: su id, paraguas, nodo padre (técnica o mejora), tipo, magnitud, coste, etiqueta
     * y {@code targetTech} (vacío = afecta a todas las técnicas del paraguas; si no, solo a esa técnica).
     * {@code MAX_AURA}/{@code REGEN} son bonus globales (su {@code targetTech} se ignora).
     */
    public record Upgrade(String id, String umbrellaId, String parentId, Kind kind,
                          float magnitude, int cost, String label, String targetTech) {}

    private static final List<Upgrade> ALL = new ArrayList<>();
    private static final Map<String, Upgrade> BY_ID = new HashMap<>();
    private static final Map<String, List<Upgrade>> BY_UMBRELLA = new HashMap<>();

    static { build(); }

    private static void add(String umbrellaId, String suffix, String parentId, Kind kind,
                            float mag, int cost, String label) {
        add(umbrellaId, suffix, parentId, kind, mag, cost, label, "");
    }

    private static void add(String umbrellaId, String suffix, String parentId, Kind kind,
                            float mag, int cost, String label, String targetTech) {
        String id = umbrellaId + ":" + suffix;
        Upgrade u = new Upgrade(id, umbrellaId, parentId, kind, mag, cost, label, targetTech);
        ALL.add(u);
        BY_ID.put(id, u);
        BY_UMBRELLA.computeIfAbsent(umbrellaId, k -> new ArrayList<>()).add(u);
    }

    private static void build() {
        // Cadena estándar por paraguas: mejoras encadenadas desde la raíz, hasta un capstone potente.
        for (HatsuUmbrellas.Umbrella um : HatsuUmbrellas.all()) {
            String id = um.id();
            String root = um.rootTechniqueId();
            add(id, "dmg1", root, Kind.DAMAGE, 0.06f, 1, "Potencia I");
            add(id, "cost1", id + ":dmg1", Kind.AURA, 0.06f, 1, "Eficiencia I");
            add(id, "cd1", id + ":cost1", Kind.COOLDOWN, 0.06f, 1, "Reflejos I");
            add(id, "dmg2", id + ":cd1", Kind.DAMAGE, 0.10f, 2, "Potencia II");
            add(id, "cost2", id + ":dmg2", Kind.AURA, 0.08f, 2, "Eficiencia II");
            add(id, "cd2", id + ":cost2", Kind.COOLDOWN, 0.08f, 2, "Reflejos II");
            // Nuevos tipos: reserva de aura y regeneración (bonus globales del jugador).
            add(id, "aura1", id + ":cd2", Kind.MAX_AURA, 15f, 2, "Reserva de Aura");
            add(id, "regen1", id + ":aura1", Kind.REGEN, 0.15f, 2, "Flujo de Aura");
            // Mejora de técnica específica: potencia SOLO la técnica raíz del paraguas.
            add(id, "rootboost", root, Kind.DAMAGE, 0.15f, 2, "Perfección (técnica raíz)", root);
            // Capstone: gran bonus de daño a todas las técnicas del paraguas.
            add(id, "capstone", id + ":regen1", Kind.DAMAGE, 0.20f, 4, "Maestría del Hatsu");
        }
    }

    public static Upgrade byId(String id) { return BY_ID.get(id); }

    public static List<Upgrade> forUmbrella(String umbrellaId) {
        return BY_UMBRELLA.getOrDefault(umbrellaId, List.of());
    }

    // ── Puntos de habilidad (derivados) ──────────────────────────────────────────

    public static int pointsTotal(INenCapability cap) { return cap.getHunterLevel(); }

    public static int pointsSpent(INenCapability cap) {
        int s = 0;
        for (String id : cap.getLearnedUpgrades()) {
            Upgrade u = BY_ID.get(id);
            if (u != null) s += u.cost();
        }
        return s;
    }

    public static int pointsAvailable(INenCapability cap) {
        return Math.max(0, pointsTotal(cap) - pointsSpent(cap));
    }

    // ── Elegibilidad ─────────────────────────────────────────────────────────────

    /** El nodo padre (técnica o mejora) debe estar ya poseído. */
    public static boolean parentMet(INenCapability cap, Upgrade u) {
        String p = u.parentId();
        if (p == null || p.isEmpty()) return true;
        return cap.hasLearnedHatsu(p) || cap.hasLearnedUpgrade(p);
    }

    public static boolean canBuy(INenCapability cap, Upgrade u) {
        if (u == null || cap.hasLearnedUpgrade(u.id())) return false;
        HatsuUmbrellas.Umbrella um = HatsuUmbrellas.byId(u.umbrellaId());
        if (um == null || !cap.hasUnlockedUmbrella(um.id())) return false;
        if (!parentMet(cap, u)) return false;
        return pointsAvailable(cap) >= u.cost();
    }

    // ── Multiplicadores aplicados a las técnicas del paraguas dueño de techId ─────

    private static float sumKind(INenCapability cap, String techId, Kind kind) {
        HatsuUmbrellas.Umbrella um = HatsuUmbrellas.forTechnique(techId);
        if (um == null) return 0f;
        float s = 0f;
        for (Upgrade u : forUmbrella(um.id())) {
            if (u.kind() != kind || !cap.hasLearnedUpgrade(u.id())) continue;
            // Mejoras de técnica específica: solo cuentan para SU técnica objetivo.
            if (!u.targetTech().isEmpty() && !u.targetTech().equals(techId)) continue;
            s += u.magnitude();
        }
        return s;
    }

    public static float damageMult(INenCapability cap, String techId) {
        return 1f + sumKind(cap, techId, Kind.DAMAGE);
    }

    public static float auraMult(INenCapability cap, String techId) {
        return Math.max(0.5f, 1f - sumKind(cap, techId, Kind.AURA)) * com.myhunterxh.mentor.Bonds.costMult(cap, techId);
    }

    public static float cooldownMult(INenCapability cap, String techId) {
        return Math.max(0.5f, 1f - sumKind(cap, techId, Kind.COOLDOWN)) * com.myhunterxh.mentor.Bonds.cooldownMult(cap, techId);
    }

    // ── Bonus globales del jugador (suma de TODAS las mejoras compradas) ──────────

    /** Aura máxima extra (plana) por mejoras de Reserva de Aura compradas en cualquier paraguas. */
    public static float bonusMaxAura(INenCapability cap) {
        float s = 0f;
        for (String id : cap.getLearnedUpgrades()) {
            Upgrade u = BY_ID.get(id);
            if (u != null && u.kind() == Kind.MAX_AURA) s += u.magnitude();
        }
        return s;
    }

    /** Multiplicador de regeneración de aura (1 + suma de mejoras de Flujo de Aura). */
    public static float regenMult(INenCapability cap) {
        float s = 0f;
        for (String id : cap.getLearnedUpgrades()) {
            Upgrade u = BY_ID.get(id);
            if (u != null && u.kind() == Kind.REGEN) s += u.magnitude();
        }
        return 1f + s;
    }
}
