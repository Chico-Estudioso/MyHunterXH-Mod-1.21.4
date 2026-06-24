package com.myhunterxh.hatsu.umbrella;

import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <b>Hatsus-paraguas</b> (rework del aprendizaje de Hatsus). Cada mentor tiene UN Hatsu-paraguas
 * (p. ej. Killua → "Electricidad de los Zoldyck") que agrupa sus técnicas en un pequeño <b>sub-árbol</b>
 * ramificado: una técnica raíz y varias ramas que escalan. El paraguas se desbloquea completando una
 * misión de confianza del mentor; dentro, cada rama nueva se aprende cumpliendo varios requisitos a la
 * vez (usar la técnica previa, materiales, lealtad con el mentor y rango de Cazador según lo avanzada).
 *
 * <p>Esta clase es solo el <b>modelo de datos y la lógica de requisitos</b> (fase 1). Las GUIs de mentor
 * y del árbol anidado, el popup épico y las misiones se construyen en fases posteriores.
 */
public final class HatsuUmbrellas {

    private HatsuUmbrellas() {}

    /** Un nodo del sub-árbol: una técnica, su técnica padre (vacío si es la raíz) y su profundidad. */
    public record Node(String techniqueId, String parentTechniqueId, int depth) {
        public boolean isRoot() {
            return parentTechniqueId == null || parentTechniqueId.isEmpty();
        }
    }

    /** Un Hatsu-paraguas de un mentor: nombre, mentor, tipo, rango y sus nodos (raíz en el índice 0). */
    public record Umbrella(String id, String display, String mentorId, NenType type, MentorRank rank,
                           List<Node> nodes) {
        public Node root() { return nodes.get(0); }
        public String rootTechniqueId() { return nodes.get(0).techniqueId(); }
        /** Clave de traducción del nombre del paraguas (lang). {@link #display()} es el literal de respaldo. */
        public String nameKey() { return "hatsu_umbrella.myhunterxh." + id; }
    }

    /** Requisitos para aprender una rama: usos de la técnica previa, materiales, lealtad y rango. */
    public record Requirement(int parentUses, int nenGems, int starFragments, int loyalty, HunterRank minRank) {}

    private static final List<Umbrella> ALL = new ArrayList<>();
    private static final Map<String, Umbrella> BY_ID = new HashMap<>();
    private static final Map<String, Umbrella> BY_MENTOR = new HashMap<>();
    private static final Map<String, Umbrella> BY_TECHNIQUE = new HashMap<>();

    static { build(); }

    private static void def(String id, String display, String mentorId, NenType type, MentorRank rank,
                            String... techniqueIds) {
        List<Node> nodes = new ArrayList<>();
        String root = techniqueIds[0];
        nodes.add(new Node(root, "", 0));
        for (int i = 1; i < techniqueIds.length; i++) {
            // Por ahora todas las ramas cuelgan de la raíz; la profundidad (índice) escala sus requisitos.
            nodes.add(new Node(techniqueIds[i], root, i));
        }
        Umbrella u = new Umbrella(id, display, mentorId, type, rank, nodes);
        ALL.add(u);
        BY_ID.put(id, u);
        BY_MENTOR.put(mentorId, u);
        for (Node n : nodes) BY_TECHNIQUE.put(n.techniqueId(), u);
    }

    /**
     * Añade una <b>rama afín</b> a un paraguas: una técnica de otro mentor del mismo tipo, como nodo
     * avanzado que cuelga de {@code parentTechniqueId}. NO cambia el dueño primario de la técnica
     * (sigue perteneciendo a su propio paraguas); aquí solo aparece como rama extra para aprenderla
     * también desde este árbol. La profundidad (alta) hace que sus requisitos escalen.
     */
    private static void affine(String umbrellaId, String parentTechniqueId, String affineTechniqueId) {
        Umbrella u = BY_ID.get(umbrellaId);
        if (u == null) return;
        u.nodes().add(new Node(affineTechniqueId, parentTechniqueId, u.nodes().size()));
    }

    private static void build() {
        // PRINCIPIANTE
        def("gon_jajanken", "Jajanken", "gon", NenType.ENHANCER, MentorRank.PRINCIPIANTE,
                "jajanken_rock", "aura_burst", "jajanken_scissors");
        def("killua_lightning", "Electricidad de los Zoldyck", "killua", NenType.TRANSMUTER, MentorRank.PRINCIPIANTE,
                "lightning_palm", "speed_burst", "electric_dash");
        def("leorio_medic", "Nen Médico", "leorio", NenType.EMITTER, MentorRank.PRINCIPIANTE,
                "nen_punch_ranged", "medical_nen", "nen_wave");
        def("kurapika_chains", "Cadenas del Clan Kurta", "kurapika", NenType.CONJURER, MentorRank.PRINCIPIANTE,
                "nen_chain", "dowsing_chain", "judgment_chain");
        def("illumi_needles", "Agujas de Illumi", "illumi", NenType.MANIPULATOR, MentorRank.PRINCIPIANTE,
                "needle_curse", "hypnotic_needle", "pin_needle");
        def("pairo_senses", "Sentidos de Pairo", "pairo", NenType.SPECIALIST, MentorRank.PRINCIPIANTE,
                "nen_vision", "nen_whisper", "aura_sense");
        // AVANZADO
        def("biscuit_training", "Entrenamiento de Bisky", "biscuit", NenType.ENHANCER, MentorRank.AVANZADO,
                "muscle_reinforce", "nen_regen_boost", "cookie_heal");
        def("hisoka_bungee", "Bungee Gum", "hisoka", NenType.TRANSMUTER, MentorRank.AVANZADO,
                "bungee_gum", "texture_surprise", "bungee_pull");
        def("razor_demons", "Demonios de Razor", "razor", NenType.EMITTER, MentorRank.AVANZADO,
                "nen_ball", "devils_gallery", "nen_volley");
        def("shizuku_demechan", "Deme-chan", "shizuku", NenType.CONJURER, MentorRank.AVANZADO,
                "deme_chan", "nen_shield", "nen_barrier");
        def("kortopi_gallery", "Galería de Kortopi", "kortopi", NenType.CONJURER, MentorRank.AVANZADO,
                "gallery_fake", "copy_object", "fake_double");
        def("pouf_powder", "Polvo de Pouf", "pouf", NenType.MANIPULATOR, MentorRank.AVANZADO,
                "scale_powder", "spiritual_message", "spore_cloud");
        // MAESTRO
        def("uvogin_bigbang", "Big Bang", "uvogin", NenType.ENHANCER, MentorRank.MAESTRO,
                "big_bang_impact", "skin_fortification", "nen_roar");
        def("silva_orbs", "Esferas de Silva", "silva", NenType.TRANSMUTER, MentorRank.MAESTRO,
                "double_orb", "rhythm_echo", "ripper_cyclotron");
        def("meruem_king", "Aura del Rey", "meruem", NenType.EMITTER, MentorRank.MAESTRO,
                "aura_radiation", "nen_absorption", "rose_bomb");
        def("pitou_puppets", "Marionetas de Pitou", "neferpitou", NenType.CONJURER, MentorRank.MAESTRO,
                "doctor_blythe", "terpsichora", "puppeteer_dance");
        def("morel_smoke", "Humo de Morel", "morel", NenType.MANIPULATOR, MentorRank.MAESTRO,
                "deep_purple", "smoky_jail", "smoke_clone");
        def("ging_nen", "Nen de Ging", "ging", NenType.SPECIALIST, MentorRank.MAESTRO,
                "nen_copy", "aura_reading", "nen_insight");

        // Ramas afines: una técnica de otro mentor del MISMO tipo como rama avanzada (cruce de estilos).
        // Cuelga de la raíz del paraguas y exige bastante (profundidad alta + materiales + rango).
        affine("gon_jajanken", "jajanken_rock", "muscle_reinforce");      // ENHANCER
        affine("biscuit_training", "muscle_reinforce", "big_bang_impact");
        affine("uvogin_bigbang", "big_bang_impact", "jajanken_rock");
        affine("killua_lightning", "lightning_palm", "bungee_gum");       // TRANSMUTER
        affine("hisoka_bungee", "bungee_gum", "double_orb");
        affine("silva_orbs", "double_orb", "lightning_palm");
        affine("leorio_medic", "nen_punch_ranged", "nen_ball");           // EMITTER
        affine("razor_demons", "nen_ball", "aura_radiation");
        affine("meruem_king", "aura_radiation", "nen_punch_ranged");
        affine("kurapika_chains", "nen_chain", "deme_chan");              // CONJURER
        affine("shizuku_demechan", "deme_chan", "doctor_blythe");
        affine("kortopi_gallery", "gallery_fake", "nen_chain");
        affine("pitou_puppets", "doctor_blythe", "gallery_fake");
        affine("illumi_needles", "needle_curse", "scale_powder");         // MANIPULATOR
        affine("pouf_powder", "scale_powder", "deep_purple");
        affine("morel_smoke", "deep_purple", "needle_curse");
        affine("pairo_senses", "nen_vision", "nen_copy");                 // SPECIALIST
        affine("ging_nen", "nen_copy", "nen_vision");
    }

    // ── Consulta ────────────────────────────────────────────────────────────────

    public static Collection<Umbrella> all() { return ALL; }
    public static Umbrella byId(String id) { return BY_ID.get(id); }
    public static Umbrella forMentor(String mentorId) { return BY_MENTOR.get(mentorId); }
    public static Umbrella forTechnique(String techniqueId) { return BY_TECHNIQUE.get(techniqueId); }

    /** Paraguas de un tipo de Nen concreto (puede haber varios por tipo: distintos mentores). */
    public static List<Umbrella> forType(NenType type) {
        List<Umbrella> out = new ArrayList<>();
        for (Umbrella u : ALL) if (u.type() == type) out.add(u);
        return out;
    }

    /** Busca el nodo de una técnica dentro de su paraguas (null si no pertenece a ninguno). */
    public static Node nodeOf(String techniqueId) {
        Umbrella u = BY_TECHNIQUE.get(techniqueId);
        if (u == null) return null;
        for (Node n : u.nodes()) if (n.techniqueId().equals(techniqueId)) return n;
        return null;
    }

    // ── Requisitos y elegibilidad ────────────────────────────────────────────────

    /** Requisitos de un nodo, derivados de su profundidad y del rango de su técnica. */
    public static Requirement requirementFor(Node node) {
        HatsuTechnique t = HatsuRegistry.get(node.techniqueId());
        MentorRank r = t != null ? t.rank() : MentorRank.PRINCIPIANTE;
        HunterRank minRank = r.getMinHunterRank();
        if (node.isRoot()) {
            return new Requirement(0, 0, 0, 0, minRank);
        }
        int uses = 20 * node.depth();
        int gems = switch (r) {
            case PRINCIPIANTE -> 0;
            case AVANZADO -> 2;
            case MAESTRO -> 3;
        };
        int frags = r == MentorRank.MAESTRO ? 1 : 0;
        int loyalty = 15 * node.depth();
        return new Requirement(uses, gems, frags, loyalty, minRank);
    }

    /** ¿Está desbloqueada la raíz del paraguas (se completó la misión de confianza del mentor)? */
    public static boolean isUmbrellaUnlocked(INenCapability cap, Umbrella u) {
        return cap.hasUnlockedUmbrella(u.id());
    }

    /**
     * ¿Cumple el jugador los requisitos basados en la capability para aprender este nodo? Comprueba el
     * paraguas desbloqueado, rango de Cazador, técnica previa aprendida y usada lo suficiente, y lealtad
     * con el mentor. (Los materiales se comprueban y consumen en el momento de aprender, sobre el
     * inventario, en fases posteriores.)
     */
    public static boolean meetsGates(INenCapability cap, Node node) {
        return meetsGates(cap, forTechnique(node.techniqueId()), node);
    }

    /** Variante con el paraguas explícito (necesaria para ramas afines, que no son su dueño primario). */
    public static boolean meetsGates(INenCapability cap, Umbrella u, Node node) {
        if (u == null) return false;
        if (!isUmbrellaUnlocked(cap, u)) return false;
        Requirement req = requirementFor(node);
        if (cap.getHunterRank().ordinal() < req.minRank().ordinal()) return false;
        if (!node.isRoot()) {
            if (!cap.hasLearnedHatsu(node.parentTechniqueId())) return false;
            if (cap.getAbilityUsage(node.parentTechniqueId()) < req.parentUses()) return false;
        }
        return cap.getMentorLoyalty(u.mentorId()) >= req.loyalty();
    }

    /**
     * Versión para el cliente: igual que {@link #meetsGates} pero <b>sin</b> la comprobación de lealtad
     * (que no se sincroniza al cliente y la valida el servidor al aprender). Sirve para pintar el estado
     * "disponible" en el árbol; el servidor sigue siendo la autoridad.
     */
    public static boolean clientAvailable(INenCapability cap, Node node) {
        return clientAvailable(cap, forTechnique(node.techniqueId()), node);
    }

    /** Variante con el paraguas explícito (necesaria para ramas afines). */
    public static boolean clientAvailable(INenCapability cap, Umbrella u, Node node) {
        if (u == null) return false;
        if (!isUmbrellaUnlocked(cap, u)) return false;
        Requirement req = requirementFor(node);
        if (cap.getHunterRank().ordinal() < req.minRank().ordinal()) return false;
        if (!node.isRoot()) {
            if (!cap.hasLearnedHatsu(node.parentTechniqueId())) return false;
            if (cap.getAbilityUsage(node.parentTechniqueId()) < req.parentUses()) return false;
        }
        return true;
    }
}
