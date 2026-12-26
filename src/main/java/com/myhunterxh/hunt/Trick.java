package com.myhunterxh.hunt;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;

/**
 * Lo que enseña Mauro, el maestro de bestias del clan. Cada truco es una lección: dice qué hacer, se hace y se aprende. Ninguno pega
 * más fuerte. Uno nuevo es una entrada aquí, lo que hace donde toque y sus textos.
 */
public enum Trick {
    /** Zonas buenas más anchas al despiezar. */
    PULSO(0, Feat.GOOD, 2),
    /** Agachándote y usando el cuchillo se iluminan las presas que te faltan. */
    RASTRO(0, Feat.SPECIES, 3),
    /** La sorpresa de salir del Zetsu dura más. */
    SOMBRA(1, Feat.SURPRISE, 2),
    /** Tus golpes estropean menos la pieza. */
    LIMPIO(1, Feat.CLEAN, 3),
    /** La receta del Cebo. */
    CEBO(1, Feat.SPECIES, 6),
    /** La primera parte que pierdas de cada cuerpo sale como D. */
    TODO(2, Feat.SPECIES, 10),
    /** La marca de caza se pone también a las de su especie que haya cerca. */
    MANADA(2, Feat.GOOD, 15),
    /** La receta de un vial de aura hecho con piezas. */
    DESTILAR(2, Feat.FINE, 5),
    /** A veces, dos piezas por una. */
    DOBLE(3, Feat.ALPHA, 1);

    /** Lo que hay que hacer. Se cuenta desde siempre, se conozca ya el truco o no. */
    public enum Feat {
        /** Piezas C o mejores, y piezas B o mejores. */
        GOOD, FINE,
        SPECIES,
        /** Presas vencidas sin que te vieran venir. */
        SURPRISE,
        /** Cuerpos aprovechados enteros. */
        CLEAN,
        ALPHA;

        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    /** Lo que ensancha Pulso firme las zonas buenas. */
    public static final double STEADY = 0.10;
    /** Lo que queda del destrozo con Corte limpio. */
    public static final double CLEANER = 0.7;
    /** Una de cada cuántas piezas sale doble. */
    public static final int TWICE = 4;

    /** Nivel del Pabellón de Caza que hace falta. */
    public final int lodge;
    public final Feat feat;
    public final int times;

    Trick(int lodge, Feat feat, int times) {
        this.lodge = lodge;
        this.feat = feat;
        this.times = times;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public static Trick byId(String id) {
        for (Trick t : values()) if (t.id().equals(id)) return t;
        return null;
    }

    public Component label() { return Component.translatable("trick.myhunterxh." + id()); }
    public Component gives() { return Component.translatable("trick.myhunterxh." + id() + ".gives"); }
    public Component asks() { return Component.translatable("trick.myhunterxh.feat." + feat.id(), times); }

    /** Cuánto lleva hecho de lo que pide. */
    public int done(HuntState s) { return Math.min(times, s.feat(feat)); }

    /** Ya puede aprenderlo, con un pabellón de ese nivel. */
    public boolean isReady(HuntState s, int lodge) { return !s.knows(this) && lodge >= this.lodge && done(s) >= times; }

    public static boolean has(Player p, Trick t) {
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        return cap != null && cap.hunt().knows(t);
    }

    /** Lo que se estropea una pieza al vencer a su presa: menos con Corte limpio. */
    public static double spoil(Player p, double normal) { return has(p, LIMPIO) ? normal * CLEANER : normal; }
}
