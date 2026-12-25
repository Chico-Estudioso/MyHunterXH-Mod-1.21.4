package com.myhunterxh.hatsu.custom;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Paleta de efectos base para el <b>Creador de Hatsus</b>. Cada valor mapea a una primitiva de efecto
 * ya existente ({@code NenProjectile}, {@code NenBeam}, {@code NenZone}, {@code NenImpact},
 * {@code NenControl}, {@code NenChain}, {@code NenDash}, {@code NenSeed}). Una técnica custom combina uno o varios.
 */
public enum CustomEffect {
    /** Proyectil de aura (daño, velocidad, perforación, autoguiado, robo de vida). */
    PROJECTILE,
    /** Rayo/cono frontal (ideal canalizado). */
    BEAM,
    /** Zona de área persistente (según {@code NenZone.Kind}). */
    ZONE,
    /** Impacto con la firma de tu tipo de Nen en el punto al que miras. */
    IMPACT,
    /** Atracción de los seres cercanos al punto de impacto. */
    PULL,
    /** Enraíza (ralentiza) a los seres del área. */
    ENSNARE,
    /** Cadena de rayo que salta entre enemigos. */
    CHAIN,
    /** Parpadeo/dash en la dirección de tu mirada. */
    DASH,
    /** Aura plantada en el suelo: estalla cuando alguien se acerca. */
    SEED(Teaching.SEMILLA);

    /** Los que hacen daño. Con varios, se lo reparten: ver {@link HatsuBalance#share}. */
    public static final Set<CustomEffect> HARMFUL = Collections.unmodifiableSet(EnumSet.of(PROJECTILE, BEAM, ZONE, IMPACT, CHAIN, SEED));

    /** Quién lo enseña, o null si lo sabe todo el mundo. */
    public final Teaching teaching;

    CustomEffect() { this(null); }
    CustomEffect(Teaching teaching) { this.teaching = teaching; }

    public String key() { return name().toLowerCase(Locale.ROOT); }

    public String displayKey() { return "hatsu.myhunterxh.custom.effect." + key(); }

    public static CustomEffect byKey(String key) {
        for (CustomEffect e : values()) if (e.key().equals(key)) return e;
        return null;
    }
}
