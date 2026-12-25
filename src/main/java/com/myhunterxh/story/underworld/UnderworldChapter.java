package com.myhunterxh.story.underworld;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.StarTrials;

/**
 * Los capítulos del arco 2, en orden. El que toca se guarda en la capability ({@code storyChapter}); aquí solo está
 * lo que se puede leer en cualquier lado, también en el cliente. Lo que pasa en cada uno está en
 * {@link UnderworldStory}.
 */
public enum UnderworldChapter {

    ENCARGO("El encargo", HunterRank.STAR_1, "Llama al Corredor desde el Teléfono."),
    PUERTO("Un nombre en el puerto", HunterRank.STAR_1, "Cumple encargos del Jefe Mafioso o de la Asociación"),
    CUERPO_VACIO("El cuerpo vacío", HunterRank.STAR_1, "Entra en la guarida que te marca el Corredor."),
    SOREDE("La Familia Sorède", HunterRank.STAR_1, "Llama al Corredor: Kurapika quiere hablar contigo."),
    CARAVANA("La caravana", HunterRank.STAR_1, "Llama a la Familia Sorède a cielo abierto y protege el convoy."),
    VENA("La Vena", HunterRank.STAR_2, "Llama al Corredor cuando quieras un duelo."),
    TALLER("El taller", HunterRank.STAR_2, "Entra en el taller que te marca el Corredor y rompe las máquinas."),
    SUBASTA("La subasta", HunterRank.STAR_2, "Ve a la casa de subastas que te marca el Corredor."),
    NODOS("Nodos abiertos", HunterRank.STAR_3, "Llama al Corredor. Ven con el aura llena y con el Ojo encima."),
    CORAZON("El corazón deja de latir", HunterRank.STAR_3, "Vuelve a la casa de subastas y acaba con el Corazón Escarlata."),
    FIN("Fin del arco", HunterRank.STAR_3, "Llama al Corredor y decide qué hacer con el Ojo de Aura.");

    /** Capítulos que se juegan ({@link #FIN} no cuenta). */
    public static final int COUNT = 10;

    public final String title;
    public final HunterRank rank;
    private final String objective;

    UnderworldChapter(String title, HunterRank rank, String objective) {
        this.title = title;
        this.rank = rank;
        this.objective = objective;
    }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    public int number() { return ordinal() + 1; }

    public UnderworldChapter next() { return values()[Math.min(ordinal() + 1, values().length - 1)]; }

    public boolean rankReached(INenCapability cap) {
        return cap.getHunterRank().ordinal() >= rank.ordinal();
    }

    public static UnderworldChapter byId(String id) {
        for (UnderworldChapter c : values()) if (c.id().equals(id)) return c;
        return null;
    }

    /**
     * Capítulo en el que está el jugador, o null si el arco no ha empezado. Las partidas guardadas antes de que
     * hubiera capítulos no lo tienen escrito: se deduce del paso por el que iban, sin quitarles nada.
     */
    public static UnderworldChapter of(INenCapability cap) {
        int stage = cap.getStoryStage();
        if (stage < UnderworldStory.START_STAGE) return null;
        UnderworldChapter saved = byId(cap.getStoryChapter());
        if (saved != null) return saved;
        return switch (stage) {
            case 5 -> ENCARGO;
            case 6 -> CUERPO_VACIO; // ya se habían ganado un nombre
            case 7 -> CARAVANA;     // Kurapika ya les había hablado del Ojo
            case 8 -> NODOS;        // la Arteria ya había caído
            default -> FIN;
        };
    }

    /** ¿Va ya por este capítulo o más allá? */
    public static boolean reached(INenCapability cap, UnderworldChapter chapter) {
        UnderworldChapter now = of(cap);
        return now != null && now.ordinal() >= chapter.ordinal();
    }

    /** Qué hay que hacer ahora, en una frase. */
    public String objective(INenCapability cap) {
        if (this == FIN && UnderworldEnding.of(cap) != null) return UnderworldEnding.of(cap).summary;
        if (!rankReached(cap)) {
            String trial = StarTrials.next(cap) == rank ? StarTrials.summary(cap, rank) : "";
            return "Alcanza el rango " + rank.getDisplayName() + (trial.isEmpty() ? "." : ". Te falta: " + trial + ". Lo tienes en tu Tarjeta de Cazador.");
        }
        if (this == PUERTO) {
            return objective + " (" + cap.getStoryProgress() + "/" + NenConfig.COMMON.storyJobs.get() + ").";
        }
        if (Lap.of(cap) == Lap.SEED) {
            return switch (this) {
                case TALLER -> "Entra en el taller que te marca el Corredor: tienen allí la semilla.";
                case NODOS -> "Llama al Corredor. Ven con el aura llena y con la semilla encima.";
                case FIN -> "Llama al Corredor y decide quién se entera de lo de la semilla.";
                default -> objective;
            };
        }
        return objective;
    }
}
