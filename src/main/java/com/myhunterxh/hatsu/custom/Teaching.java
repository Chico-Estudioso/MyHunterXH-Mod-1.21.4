package com.myhunterxh.hatsu.custom;

import com.myhunterxh.dimension.continent.Realm;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Lo que cada Calamidad superada le enseña al Creador de Hatsus: una cosa distinta por cada una, y ninguna existe en las
 * técnicas de los instructores. Quién sabe qué lo dice {@link Craft}. Una nueva es una entrada aquí y lo que abra
 * ({@link CustomEffect}, {@link HatsuDial} o {@link Counterpart}).
 */
public enum Teaching {
    /** Brion siembra lo que mata: un Hatsu que se queda en el suelo esperando. */
    SEMILLA(Realm.TIERRA_ROJA),
    /** Hellbell suena dos veces: la técnica también. */
    ECO(Realm.DUNAS),
    /** Ai señala a quien le toca. */
    MARCA(Realm.SELVA),
    /** Pap se cierra sobre lo que quiere. */
    CORAZA(Realm.GRIETA),
    /** Zobae no deja morir a cambio de no dejar vivir. */
    SANGRE(Realm.BLANCO);

    public final Realm realm;

    Teaching(Realm realm) { this.realm = realm; }

    /** Lo que enseña quien duerme ahí, o null. */
    public static Teaching of(Realm realm) {
        for (Teaching t : values()) if (t.realm == realm) return t;
        return null;
    }

    private String key() { return "hatsu.myhunterxh.custom.teaching." + name().toLowerCase(Locale.ROOT); }

    public Component label() { return Component.translatable(key()); }

    /** Qué abre en el Creador. */
    public Component what() { return Component.translatable(key() + ".what"); }
}
