package com.myhunterxh.nen.innate;

/**
 * Contrapartes de una habilidad nata. Dan puntos para los diales a cambio de algo que se nota siempre, no solo al usarla.
 */
public enum InnateOath {
    /** Menos vida máxima. */
    FRAGIL("fragil", 4),
    /** La habilidad solo responde con poca vida. */
    AL_LIMITE("al_limite", 4),
    /** El aura vuelve más despacio. */
    AURA_LENTA("aura_lenta", 3),
    /** La habilidad solo responde sin nada en la mano. */
    MANOS_VACIAS("manos_vacias", 3),
    /** No puede entrar en Zetsu. */
    SIN_ZETSU("sin_zetsu", 2);

    private final String id;
    private final int points;

    InnateOath(String id, int points) {
        this.id = id;
        this.points = points;
    }

    public String id() { return id; }
    public int points() { return points; }
    public String key() { return "innate.myhunterxh.oath." + id; }

    public static InnateOath byId(String id) {
        for (InnateOath o : values()) if (o.id.equals(id)) return o;
        return null;
    }
}
