package com.myhunterxh.nen;

/**
 * Tecnicas basicas de Nen que pueden estar activas. HATSU se modela aparte
 * (habilidades unicas del tipo); aqui solo se representan los estados de aura
 * que afectan a regeneracion y combate de forma directa.
 */
public enum NenTechnique {
    /** Sin tecnica activa. El aura base puede seguir encendida (nenActivated). */
    NONE("none"),
    /** Ten: mantiene el aura como capa defensiva estable. */
    TEN("ten"),
    /** Ren: concentra y carga el aura intensamente (requiere quietud). */
    REN("ren"),
    /** Zetsu: suprime por completo el aura propia. */
    ZETSU("zetsu"),
    /** Ken: cubre el cuerpo con aura como defensa total sostenida. */
    KEN("ken"),
    /** Ryu: redistribucion en tiempo real del aura (ataque y defensa equilibrados). */
    RYU("ryu");

    private final String serialName;

    NenTechnique(String serialName) {
        this.serialName = serialName;
    }

    public String getSerialName() {
        return serialName;
    }

    public String getTranslationKey() {
        return "nen.myhunterxh.technique." + serialName;
    }

    /** Etiqueta corta para el HUD (TEN / REN / ZETSU / OFF). */
    public String getHudLabel() {
        return this == NONE ? "OFF" : name();
    }

    public static NenTechnique byName(String name) {
        if (name == null) return NONE;
        for (NenTechnique t : values()) {
            if (t.serialName.equalsIgnoreCase(name) || t.name().equalsIgnoreCase(name)) {
                return t;
            }
        }
        return NONE;
    }
}
