package com.myhunterxh.nen;

/**
 * Los seis tipos de Nen (Hatsu). El hexagono de adyacencia (independiente del orden
 * de declaracion) es: ENHANCER -> TRANSMUTER -> EMITTER -> SPECIALIST -> MANIPULATOR
 * -> CONJURER -> (ENHANCER). Los tipos adyacentes son mas compatibles; los opuestos,
 * menos (y mas caros de aprender).
 */
public enum NenType {
    ENHANCER("enhancer", 0xFFD700, "Potenciador", "Dominas el Nen de refuerzo. Tu aura fortalece tu cuerpo más allá de sus límites."),
    TRANSMUTER("transmuter", 0x1E90FF, "Transmutador", "Tu aura adopta propiedades de otros elementos. La velocidad y el engaño son tus aliados."),
    EMITTER("emitter", 0xFF2020, "Emisor", "Puedes separar tu aura de tu cuerpo. Tus ataques a distancia son devastadores."),
    CONJURER("conjurer", 0x32CD32, "Conjurador", "Manifiestas objetos reales con tu Nen. Los contratos que impones son inquebrantables."),
    MANIPULATOR("manipulator", 0x9B30FF, "Manipulador", "Controlas a los que te rodean. Tu voluntad se convierte en la de los demás."),
    SPECIALIST("specialist", 0xFF69B4, "Especialista", "Tu Nen es único. Eres impredecible, y eso te hace peligroso."),
    /**
     * Estado previo a la revelacion: tras el examen el jugador tiene Nen desbloqueado
     * pero su tipo aun no se ha desvelado (la Copa con Hoja lo determina). El HUD lo
     * muestra en blanco con "???". No participa en el hexagono ni en la asignacion
     * aleatoria.
     */
    UNKNOWN("unknown", 0xFFFFFF, "Desconocido", "Tu tipo de Nen aún no se ha revelado. Usa la Copa con Hoja.");

    private final String serialName;
    private final int color;
    private final String displayName;
    private final String flavor;

    NenType(String serialName, int color, String displayName, String flavor) {
        this.serialName = serialName;
        this.color = color;
        this.displayName = displayName;
        this.flavor = flavor;
    }

    /** Nombre estable para serializacion NBT (no usar ordinal()). */
    public String getSerialName() {
        return serialName;
    }

    /** Color RGB del tipo (sin alfa), usado por HUD y particulas. */
    public int getColor() {
        return color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getFlavor() {
        return flavor;
    }

    /** Clave de traduccion del tipo, p.ej. "nen.myhunterxh.type.enhancer". */
    public String getTranslationKey() {
        return "nen.myhunterxh.type." + serialName;
    }

    public static NenType byName(String name) {
        if (name == null) return ENHANCER;
        for (NenType type : values()) {
            if (type.serialName.equalsIgnoreCase(name) || type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return ENHANCER;
    }

    /**
     * Orden del hexagono de adyacencia del Nen (distinto del orden de declaracion).
     * La distancia circular en este array determina la compatibilidad entre tipos.
     */
    private static final NenType[] HEXAGON = {
            ENHANCER, TRANSMUTER, EMITTER, SPECIALIST, MANIPULATOR, CONJURER
    };

    /** Los seis tipos en el orden del hexágono. */
    public static java.util.List<NenType> hexagon() { return java.util.List.of(HEXAGON); }

    private int hexIndex() {
        for (int i = 0; i < HEXAGON.length; i++) {
            if (HEXAGON[i] == this) return i;
        }
        return 0;
    }

    /** Distancia circular en el hexagono: 0 (mismo) a 3 (opuesto). */
    public int hexDistance(NenType other) {
        int n = HEXAGON.length;
        int diff = Math.floorMod(other.hexIndex() - this.hexIndex(), n);
        return Math.min(diff, n - diff);
    }

    /** Lo que sube el coste cada paso en el hexágono. */
    public static final float STEP_COST = 0.5F;

    /**
     * Multiplicador de coste por aprender/usar una tecnica de {@code other} segun la
     * adyacencia en el hexagono: mismo 1.0, adyacente 1.5, dos pasos 2.0, opuesto 2.5.
     */
    public float costMultiplier(NenType other) {
        return 1.0F + STEP_COST * hexDistance(other);
    }

    public boolean isAdjacentTo(NenType other) {
        return hexDistance(other) == 1;
    }

    public boolean isOpposite(NenType other) {
        return hexDistance(other) == 3;
    }

    public NenType opposite() {
        int n = HEXAGON.length;
        return HEXAGON[(hexIndex() + n / 2) % n];
    }
}
