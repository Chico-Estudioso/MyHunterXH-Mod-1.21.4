package com.myhunterxh.company;

import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.nen.HunterAttribute;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static com.myhunterxh.nen.HunterAttribute.*;

/**
 * Los encargos a los que se puede mandar gente. Piden dos atributos y que quien dirige tenga su rango. Los últimos son expediciones al
 * Continente Oscuro: hace falta el embarcadero y haber encendido tú el faro del distrito.
 */
public enum Errand {
    PAQUETE(-1, AGILIDAD, RESISTENCIA, 14, 10, 150),
    COLA(-1, CONTROL, RESISTENCIA, 14, 10, 150),
    GATO(-1, PERCEPCION, AGILIDAD, 16, 12, 180),
    MUDANZA(-1, FUERZA, RESISTENCIA, 16, 12, 180),
    CARAVANA(0, FUERZA, PERCEPCION, 26, 18, 400),
    DESAPARECIDO(0, PERCEPCION, CONTROL, 26, 18, 400),
    MENSAJERO(1, AGILIDAD, CONTROL, 42, 24, 700),
    ESCOLTA(1, RESISTENCIA, PERCEPCION, 42, 24, 700),
    GUARIDA(2, FUERZA, RESISTENCIA, 58, 32, 1_100),
    BESTIA(2, FUERZA, AGILIDAD, 58, 32, 1_100),
    SUBASTA(3, CONTROL, PERCEPCION, 76, 40, 1_700),
    RUINAS(3, AGILIDAD, AURA, 76, 40, 1_700),
    ALFA(4, FUERZA, AURA, 94, 50, 2_600),
    TALLER(4, CONTROL, AURA, 94, 50, 2_600),

    VIAJE_UMBRAL(3, PERCEPCION, RESISTENCIA, 84, 60, 2_800, Realm.UMBRAL),
    VIAJE_TIERRA_ROJA(4, FUERZA, RESISTENCIA, 96, 70, 3_600, Realm.TIERRA_ROJA),
    VIAJE_DUNAS(4, PERCEPCION, CONTROL, 102, 80, 4_200, Realm.DUNAS),
    VIAJE_SELVA(4, AGILIDAD, CONTROL, 108, 90, 5_000, Realm.SELVA),
    VIAJE_GRIETA(5, AURA, PERCEPCION, 118, 105, 6_500, Realm.GRIETA),
    VIAJE_BLANCO(5, AURA, RESISTENCIA, 126, 120, 8_000, Realm.BLANCO);

    public final String id = name().toLowerCase(Locale.ROOT);
    /** Estrellas que tiene que tener alguien del grupo; -1 si vale cualquiera. */
    public final int stars;
    public final HunterAttribute first, second;
    /** Lo que tiene que sumar el grupo para ir justo. */
    public final int need;
    public final int minutes;
    public final int jenny;
    /** El distrito, si es una expedición. */
    public final Realm realm;

    Errand(int stars, HunterAttribute first, HunterAttribute second, int need, int minutes, int jenny) {
        this(stars, first, second, need, minutes, jenny, null);
    }

    Errand(int stars, HunterAttribute first, HunterAttribute second, int need, int minutes, int jenny, Realm realm) {
        this.stars = stars;
        this.first = first;
        this.second = second;
        this.need = need;
        this.minutes = minutes;
        this.jenny = jenny;
        this.realm = realm;
    }

    /** Fama que da si sale bien. */
    public int fame() { return realm != null ? 40 + 10 * (stars - 3) + realm.order() * 5 : new int[] {5, 9, 14, 20, 28, 40}[stars + 1]; }

    public Component label() {
        return realm == null ? Component.translatable("clan.myhunterxh.errand." + id)
                : Component.translatable("clan.myhunterxh.errand.viaje", Component.translatable(realm.key()));
    }
    public Component what() { return Component.translatable("clan.myhunterxh.errand." + id + ".what"); }
    /** Nombre para el libro del clan. */
    String key() { return realm == null ? "@clan.myhunterxh.errand." + id : "@" + realm.key(); }

    static List<Errand> plain(int stars) {
        return Arrays.stream(values()).filter(e -> e.realm == null && e.stars == stars).toList();
    }

    static Errand byId(String id) {
        for (Errand e : values()) if (e.id.equals(id)) return e;
        return null;
    }
}
