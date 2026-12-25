package com.myhunterxh.story.underworld;

import com.myhunterxh.nen.capability.INenCapability;

/** A quién se entrega el Ojo de Aura al final del arco 2. En los tres casos lo sigue llevando el jugador. */
public enum UnderworldEnding {

    ASOCIACION("asociacion", "Entregarlo a la Asociación", "Contárselo a Netero",
            "El Ojo vuelve sellado. Más reputación, contratos de élite siempre y más XP por contrato.",
            "Netero estudió el Ojo y te lo devolvió sellado. La Asociación te reserva sus contratos de élite."),
    FAMILIAS("familias", "Entregarlo a las familias", "Contárselo a los Sorède",
            "El Ojo vuelve sellado. El mercado negro por teléfono y más Jenny por cada trabajo.",
            "El puerto bajo es tuyo. El Corredor te abre el mercado negro cuando lo llames."),
    PROPIO("propio", "Quedármelo", "No contárselo a nadie",
            "El Ojo, sin sellar: abre más y castiga más. Los criminales con Nen te buscarán.",
            "El Ojo late sin sellar en tu bolsillo. Hay quien te busca por él.");

    public final String id;
    public final String label;
    /** Lo mismo en la vuelta de la semilla. */
    public final String seedLabel;
    /** Lo que se lee bajo el botón al elegir. */
    public final String detail;
    /** Lo que se lee en el Teléfono después. */
    public final String summary;

    UnderworldEnding(String id, String label, String seedLabel, String detail, String summary) {
        this.id = id;
        this.label = label;
        this.seedLabel = seedLabel;
        this.detail = detail;
        this.summary = summary;
    }

    /** Final elegido, o null si aún no hay. */
    public static UnderworldEnding of(INenCapability cap) {
        return byId(cap.getStoryChoice());
    }

    public static UnderworldEnding byId(String id) {
        for (UnderworldEnding e : values()) if (e.id.equals(id)) return e;
        return null;
    }
}
