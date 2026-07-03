package com.myhunterxh.hatsu.custom;

import java.util.Locale;

/**
 * Estilo de <b>animación</b> de un Hatsu propio: la forma/patrón de las partículas (coloreadas por el
 * acento/tipo). Es un preset compartible que viaja con la técnica (export/import). Añadir un estilo
 * nuevo es <b>una sola entrada</b> aquí (más su preview 2D en la GUI y su fx 3D en {@code AnimStyleFx}).
 */
public enum AnimStyle {
    SPIRAL,   // remolino
    BURST,    // explosión radial
    RAY,      // rayo/haz hacia delante
    ORBIT,    // anillos orbitando
    DOME,     // cúpula
    RAIN,     // lluvia cayendo
    WAVE,     // onda expansiva
    PULSE;    // pulso concéntrico

    public String key() { return name().toLowerCase(Locale.ROOT); }

    public String displayKey() { return "hatsu.myhunterxh.custom.anim." + key(); }

    public static AnimStyle byKey(String key) {
        for (AnimStyle s : values()) if (s.key().equals(key)) return s;
        return SPIRAL;
    }
}
