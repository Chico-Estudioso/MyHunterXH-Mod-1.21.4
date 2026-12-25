package com.myhunterxh.nen.innate;

/**
 * Habilidades natas: lo único que queda dentro al renacer. Cada una es un núcleo con tres diales (0 a 3) que se pagan con
 * puntos, igual que las ventajas del Creador de Hatsus; las cifras de cada dial están en {@code NenConfig.innateDial}.
 */
public enum InnateAbility {
    /** Absorbe a los enemigos de Nen que vence: entrena su mejor atributo y guarda una técnica suya. */
    DEVORADOR("devorador", 0xD8345F, new Dial("sustancia", 8, 8), new Dial("memoria", 1, 1), new Dial("hambre", 6, 6)),
    /** Un elemento propio: técnicas más baratas, que dejan huella, y un estallido. */
    ELEMENTO("elemento", 0x5FC8FF, new Dial("dominio", 10, 5), new Dial("huella", 1.5, 1), new Dial("estallido", 6, 4)),
    /** Un compás interior: la técnica que sale justo en el latido no cuesta aura. */
    PULSO("pulso", 0xFFD23C, new Dial("compas", 2, 1), new Dial("impulso", 8, 8), new Dial("aliento", 14, -3)),
    /** Un rato con los seis tipos como propios, a cambio de vida máxima hasta que amanezca. */
    OJOS("ojos", 0xFF3B30, new Dial("llama", 12, 5), new Dial("filo", 5, 5), new Dial("ceniza", 18, -4)),
    /** Le quita una técnica a un rival tocado y la usa hasta robar otra. */
    LADRONA("ladrona", 0x9A7BFF, new Dial("mano", 25, 10), new Dial("pagina", 150, -15), new Dial("vacio", 4, 2)),
    /** Cose a los suyos y, de vez en cuando, sujeta a quien cae. */
    HILO("hilo", 0x5FE0A0, new Dial("puntada", 10, 5), new Dial("alcance", 6, 2), new Dial("nudo", 12, -2)),
    /** Ni venenos ni rayos, y el golpe que nadie ve venir. */
    SANGRE("sangre", 0x9FB4D8, new Dial("acecho", 40, 20), new Dial("temple", 25, 15), new Dial("sombra", 3, 1));

    /** Nivel máximo de un dial. */
    public static final int MAX_LEVEL = 3;
    public static final int DIALS = 3;

    /** Un ajuste. El valor en el nivel n es {@code base + n * step}; son los valores por defecto de la configuración. */
    public record Dial(String id, double base, double step) {}

    private final String id;
    private final int color;
    private final Dial[] dials;

    InnateAbility(String id, int color, Dial... dials) {
        this.id = id;
        this.color = color;
        this.dials = dials;
    }

    public String id() { return id; }
    public int color() { return 0xFF000000 | color; }
    public Dial dial(int i) { return dials[i]; }

    public String key() { return "innate.myhunterxh." + id; }
    public String dialKey(int i) { return key() + "." + dials[i].id; }

    public static InnateAbility byId(String id) {
        for (InnateAbility a : values()) if (a.id.equals(id)) return a;
        return null;
    }
}
