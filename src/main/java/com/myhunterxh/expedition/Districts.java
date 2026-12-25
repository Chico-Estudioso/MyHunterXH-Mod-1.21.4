package com.myhunterxh.expedition;

import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.innate.InnateOath;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Las reglas del Continente: en qué orden se abren los distritos, qué técnica aguanta la presión de cada uno y cuándo queda
 * liberado. Sirven igual en el servidor y en el cliente.
 */
public final class Districts {

    /** Veces que hay que haber renacido para que empiece el tercer acto. */
    public static final int ACT_THREE = 2;
    public static final int SEALS = 3;
    /** Alientos de Calamidad que pide el Primero. */
    public static final int BREATHS = 5;

    /** Lo que aguanta la presión de un distrito. Gyo no es una postura: convive con cualquiera de ellas. */
    public enum Answer {
        TEN, REN, ZETSU, GYO, KEN, RYU;

        private static boolean noZetsu(INenCapability cap) { return cap.innate().has(InnateOath.SIN_ZETSU); }

        /** Cómo se le pide a este jugador. */
        public Component label(INenCapability cap) {
            return Component.translatable(this == ZETSU && noZetsu(cap) ? "expedition.myhunterxh.aura_off" : key());
        }

        public String key() { return "nen.myhunterxh.technique." + name().toLowerCase(java.util.Locale.ROOT); }

        public boolean isHeld(INenCapability cap) {
            if (this == GYO) return cap.getGyoActiveTicks() > 0;
            // Quien juró no usar Zetsu puede apagar el aura: la campana tampoco lo oye.
            if (this == ZETSU && noZetsu(cap)) return !cap.isNenActivated();
            return cap.getActiveTechnique() == NenTechnique.valueOf(name());
        }
    }

    private Districts() {}

    /** ¿Está en el tercer acto (o ya lo ha pasado)? */
    public static boolean isActThree(INenCapability cap) { return cap.innate().rebirths() >= ACT_THREE; }

    /** ¿Le toca reunir los Alientos para volver a renacer? */
    public static boolean needsBreaths(INenCapability cap) { return cap.innate().rebirths() == ACT_THREE; }

    public static Answer answer(Realm realm) {
        return switch (realm) {
            case UMBRAL -> Answer.TEN;
            case TIERRA_ROJA -> Answer.REN;
            case DUNAS -> Answer.ZETSU;
            case SELVA -> Answer.GYO;
            case GRIETA -> Answer.KEN;
            case BLANCO -> Answer.RYU;
            default -> null;
        };
    }

    /** Los sellos de un distrito, en orden. */
    public static List<ContinentSite> seals(Realm realm) {
        return ContinentSite.all().stream().filter(s -> s.realm == realm && s.kind == ContinentSite.Kind.SEAL).toList();
    }

    /** El faro de un distrito: el del Umbral es el del campamento. */
    public static ContinentSite beacon(Realm realm) {
        return realm == Realm.UMBRAL ? ContinentSite.CAMP : ContinentSite.of(realm, ContinentSite.Kind.BEACON);
    }

    public static int sealsLit(ExpeditionState s, Realm realm) { return (int) seals(realm).stream().filter(s::hasSeal).count(); }

    /** Liberado: sin presión y con las cartas de Pórpora. El Umbral no tiene Calamidad, así que le bastan sus sellos. */
    public static boolean isFree(ExpeditionState s, Realm realm) {
        if (!realm.isDistrict() || realm.belt != Realm.Belt.INNER) return false;
        return realm == Realm.UMBRAL ? sealsLit(s, realm) >= SEALS : s.hasBreath(realm);
    }

    /** Las cartas de Pórpora no sirven en el Continente hasta liberar el distrito en el que estás. */
    public static boolean allowsCards(ExpeditionState s, Realm realm) { return !realm.isContinent() || isFree(s, realm); }

    /** ¿Se puede entrar? El primero, con las Puertas abiertas; los demás, al liberar el anterior. */
    public static boolean isReached(ExpeditionState s, Realm realm) {
        if (!s.isOpen() || realm.belt != Realm.Belt.INNER || !realm.isDistrict()) return false;
        int order = realm.order();
        return order <= 1 || isFree(s, Realm.inner()[order - 2]);
    }

    /** Da por hecho todo lo que hay antes de un distrito. Para probar: comandos, pruebas y fotos. */
    public static void reach(ExpeditionState s, Realm realm) {
        s.setSeedFound(true);
        s.setLungs(true);
        s.setOpen(true);
        s.see(ExpeditionState.SEEN_THREAT | ExpeditionState.SEEN_GATE);
        s.light(ContinentSite.CAMP);
        for (Realm each : Realm.inner()) {
            if (each == realm) return;
            if (!each.isDistrict()) continue;
            seals(each).forEach(s::light);
            s.light(beacon(each));
            if (!each.calamity.isEmpty()) s.addBreath(each);
        }
    }

    /** El distrito en el que está ahora, o null si ya los ha liberado todos. */
    public static Realm current(ExpeditionState s) {
        for (Realm realm : Realm.inner()) if (!isFree(s, realm)) return realm;
        return null;
    }

    public static boolean isLairOpen(ExpeditionState s, Realm realm) {
        return isReached(s, realm) && sealsLit(s, realm) >= SEALS && !realm.calamity.isEmpty();
    }
}
