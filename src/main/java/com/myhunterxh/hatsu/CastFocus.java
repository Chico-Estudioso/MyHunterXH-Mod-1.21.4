package com.myhunterxh.hatsu;

import com.myhunterxh.hatsu.custom.CustomEffect;
import com.myhunterxh.hatsu.custom.CustomHatsuTechnique;
import com.myhunterxh.nen.NenType;

import java.util.HashMap;
import java.util.Map;

/**
 * Dónde concentra la energía cada técnica: decide la postura del cuerpo y el punto en el que se junta el aura.
 * Una técnica nueva que no esté en la tabla usa el punto propio de su tipo de Nen.
 */
public enum CastFocus {
    /** El puño, atrás en la cadera. Sale en un directo. */
    FIST("fist"),
    /** Entre las dos manos, al costado. Sale con las dos palmas. */
    PALMS("palms"),
    /** Una palma al frente, con la otra mano sujetando el brazo. */
    PALM("palm"),
    /** La punta de los dedos, de perfil. */
    FINGER("finger"),
    /** Sobre la mano en alto. Cae de golpe. */
    SKY("sky"),
    /** Todo el cuerpo. Revienta hacia fuera. */
    BODY("body"),
    /** Entre las palmas, delante del pecho. */
    CLASP("clasp"),
    /** La frente, con dos dedos en la sien. */
    MIND("mind"),
    /** El suelo, con una rodilla en tierra. */
    GROUND("ground"),
    /** La mano atrás, como una jabalina. */
    THROW("throw"),

    // Gestos rápidos: no se cargan, solo se sueltan. El número es cuándo sale el golpe, en ticks.
    /** Los brazos de atrás hacia arriba, con todo el cuerpo. */
    LEAP("leap", 3),
    /** De la otra cadera al frente, en arco. */
    DRAW("draw", 4),
    /** Las dos manos en alto, tirando de algo. */
    STRINGS("strings", 4),
    /** Las palmas suben desde el suelo. */
    RAISE("raise", 5),
    /** Los brazos se cruzan delante del pecho y se abren. */
    GUARD("guard", 5),
    /** Shu: la palma recorre el arma, de la empuñadura a la punta. */
    EDGE("edge", 8);

    /** Cuándo empieza la palma a recorrer el arma, en ticks. Acaba en {@code EDGE.peak}. */
    public static final float EDGE_FROM = 2.4F;

    private static final Map<String, CastFocus> BY_TECHNIQUE = new HashMap<>();
    private static final Map<String, CastFocus> BY_MAU = new HashMap<>();

    static {
        put(FIST, "jajanken_rock", "big_bang_impact", "nen_punch_ranged", "ripper_cyclotron");
        put(PALMS, "nen_ball", "nen_wave", "double_orb", "nen_barrier");
        put(PALM, "lightning_palm", "chain_lightning", "texture_surprise", "bungee_pull", "nen_chain", "dowsing_chain",
                "nen_shield", "scale_powder");
        put(FINGER, "nen_volley", "jajanken_scissors", "puppeteer_dance", "devils_gallery");
        put(SKY, "star_rain", "gravity_well", "terpsichora");
        put(BODY, "aura_burst", "muscle_reinforce", "skin_fortification", "aura_ward", "speed_burst", "electric_dash",
                "blink_step", "nen_roar", "aura_radiation", "smoke_clone");
        put(CLASP, "medical_nen", "nen_regen_boost", "cookie_heal", "nen_absorption", "rhythm_echo", "deme_chan",
                "gallery_fake", "copy_object", "fake_double", "doctor_blythe", "deep_purple");
        put(MIND, "nen_vision", "nen_whisper", "aura_sense", "nen_insight", "nen_copy", "aura_reading",
                "spiritual_message");
        put(GROUND, "frost_nova", "flame_field", "spore_cloud", "smoky_jail");
        mau(LEAP, "enhancer", "enhancer_quimera");
        mau(BODY, "enhancer_furia", "aura_nova");
        mau(FIST, "enhancer_puno_certero");
        mau(PALM, "transmuter", "manipulator_fundir");
        mau(PALMS, "transmuter_quimera", "emitter", "emitter_quimera");
        mau(GROUND, "transmuter_terreno");
        mau(GUARD, "transmuter_manto", "vacuum_step");
        mau(THROW, "emitter_granada");
        mau(FINGER, "emitter_perforante", "manipulator_aguja");
        mau(DRAW, "conjurer", "conjurer_quimera", "conjurer_hoja");
        mau(RAISE, "conjurer_muro", "specialist_cupula");
        mau(STRINGS, "manipulator", "manipulator_quimera");
        mau(CLASP, "specialist", "specialist_quimera");
        mau(MIND, "specialist_campo");
        put(THROW, "bungee_gum", "blood_lance", "rose_bomb", "judgment_chain", "needle_curse", "hypnotic_needle",
                "pin_needle");
    }

    /** Nombre de sus animaciones en {@code player_animations/}: {@code <id>.charge}, {@code .release} y {@code .channel}. */
    public final String id;

    /** En un gesto rápido, en qué tick sale el golpe. 0 en los que se cargan. */
    public final int peak;

    CastFocus(String id) { this(id, 0); }

    CastFocus(String id, int peak) {
        this.id = id;
        this.peak = peak;
    }

    /** No se carga: solo tiene {@code .release}. */
    public boolean isQuick() { return peak > 0; }

    private static void put(CastFocus focus, String... techniques) {
        for (String t : techniques) BY_TECHNIQUE.put(t, focus);
    }

    private static void mau(CastFocus focus, String... ids) {
        for (String id : ids) BY_MAU.put(id, focus);
    }

    /** El gesto de una Mau. */
    public static CastFocus ofMau(String mau, NenType type) { return BY_MAU.getOrDefault(mau, of(type)); }

    public static boolean isMauMapped(String mau) { return BY_MAU.containsKey(mau); }

    /** True si la técnica tiene su punto elegido a mano. */
    public static boolean isMapped(String techniqueId) { return BY_TECHNIQUE.containsKey(techniqueId); }

    public static CastFocus of(HatsuTechnique tech) {
        if (tech instanceof CustomHatsuTechnique custom && !custom.data().effects().isEmpty()) {
            return of(custom.data().effects().get(0));
        }
        return BY_TECHNIQUE.getOrDefault(tech.id(), of(tech.type()));
    }

    /** El punto natural de cada tipo, para lo que no tenga uno propio. */
    public static CastFocus of(NenType type) {
        return switch (type) {
            case ENHANCER -> FIST;
            case TRANSMUTER -> PALM;
            case EMITTER -> PALMS;
            case CONJURER -> CLASP;
            case MANIPULATOR -> FINGER;
            case SPECIALIST -> MIND;
            default -> BODY;
        };
    }

    private static CastFocus of(CustomEffect effect) {
        return switch (effect) {
            case PROJECTILE, BEAM -> PALMS;
            case ZONE, SEED -> GROUND;
            case IMPACT -> FIST;
            case PULL, ENSNARE -> PALM;
            case CHAIN -> FINGER;
            case DASH -> BODY;
        };
    }

    public static CastFocus byOrdinal(int i) {
        CastFocus[] all = values();
        return all[Math.floorMod(i, all.length)];
    }
}
