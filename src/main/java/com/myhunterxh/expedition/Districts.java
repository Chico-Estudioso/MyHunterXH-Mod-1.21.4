package com.myhunterxh.expedition;

import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.innate.InnateOath;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;

/**
 * Las reglas del Continente: en qué orden se abren los distritos, qué técnica aguanta la presión de cada uno y cuándo queda
 * liberado. Sirven igual en el servidor y en el cliente.
 */
public final class Districts {

    /** Veces que hay que haber renacido para que empiece el tercer acto. */
    public static final int ACT_THREE = 2;
    /** Y para el cuarto, detrás de la Segunda Muralla. */
    public static final int ACT_FOUR = 3;
    public static final int SEALS = 3;
    /** Recuerdos, de los siete que hay, que abren una guarida de fuera. */
    public static final int MEMORIES = 5;
    /** Alientos de Calamidad que pide el Primero. */
    public static final int BREATHS = 5;

    /**
     * Lo que aguanta la presión de un distrito. Gyo y En no son posturas: conviven con cualquiera de ellas. Las dos últimas no son una
     * técnica, sino una manera de usarlas, y lo que cuenta es el rato que se lleva: eso lo mira {@link Pressure}.
     */
    public enum Answer {
        TEN, REN, ZETSU, GYO, KEN, RYU, EN, CHANGE, PULSE;

        public boolean isTechnique() { return this != CHANGE && this != PULSE; }

        private static boolean noZetsu(INenCapability cap) { return cap.innate().has(InnateOath.SIN_ZETSU); }

        /** Cómo se le pide a este jugador. */
        public Component label(INenCapability cap) {
            return Component.translatable(this == ZETSU && noZetsu(cap) ? "expedition.myhunterxh.aura_off" : key());
        }

        public String key() {
            String id = name().toLowerCase(java.util.Locale.ROOT);
            return (isTechnique() ? "nen.myhunterxh.technique." : "expedition.myhunterxh.answer.") + id;
        }

        public boolean isHeld(INenCapability cap) {
            if (!isTechnique()) return false;
            if (this == GYO) return cap.getGyoActiveTicks() > 0;
            if (this == EN) return cap.isEnActive();
            // Quien juró no usar Zetsu puede apagar el aura: la campana tampoco lo oye.
            if (this == ZETSU && noZetsu(cap)) return !cap.isNenActivated();
            return cap.getActiveTechnique() == NenTechnique.valueOf(name());
        }

        /** Se ha apagado sola y aún no se puede volver a encender: solo le pasa al Gyo. */
        public boolean rests(INenCapability cap) { return this == GYO && cap.getGyoActiveTicks() <= 0 && cap.getGyoCooldownTicks() > 0; }
    }

    private Districts() {}

    /** ¿Está en el tercer acto (o ya lo ha pasado)? */
    public static boolean isActThree(INenCapability cap) { return cap.innate().rebirths() >= ACT_THREE; }

    /** ¿Le toca reunir los Alientos para volver a renacer? */
    public static boolean needsBreaths(INenCapability cap) { return cap.innate().rebirths() == ACT_THREE; }

    /** ¿Está en el cuarto acto (o ya lo ha pasado)? */
    public static boolean isActFour(INenCapability cap) { return cap.innate().rebirths() >= ACT_FOUR; }

    /** ¿Le toca llevarle su nombre al Primero para volver a renacer? */
    public static boolean needsName(INenCapability cap) { return cap.innate().rebirths() == ACT_FOUR; }

    public static boolean isOuter(Realm realm) { return realm.isDistrict() && realm.belt == Realm.Belt.OUTER; }

    public static Answer answer(Realm realm) {
        return switch (realm) {
            case UMBRAL -> Answer.TEN;
            case TIERRA_ROJA -> Answer.REN;
            case DUNAS -> Answer.ZETSU;
            case SELVA -> Answer.GYO;
            case GRIETA -> Answer.KEN;
            case BLANCO -> Answer.RYU;
            case FRAGUAS -> Answer.CHANGE;
            case MAR_COLGANTE -> Answer.EN;
            case TIERRA_VIVA -> Answer.PULSE;
            default -> null;
        };
    }

    /** Lo que abre la guarida de un distrito, en orden: sus sellos o, tras la Segunda Muralla, los recuerdos de quienes se quedaron. */
    public static List<ContinentSite> seals(Realm realm) {
        ContinentSite.Kind kind = isOuter(realm) ? ContinentSite.Kind.MEMORY : ContinentSite.Kind.SEAL;
        return ContinentSite.all().stream().filter(s -> s.realm == realm && s.kind == kind).toList();
    }

    /** Cuántos hacen falta. */
    public static int needed(Realm realm) { return isOuter(realm) ? MEMORIES : SEALS; }

    /** El faro de un distrito: el del Umbral es el del campamento, y los de fuera, las hogueras de Beyra. */
    public static ContinentSite beacon(Realm realm) {
        return realm == Realm.UMBRAL ? ContinentSite.CAMP : ContinentSite.of(realm, isOuter(realm) ? ContinentSite.Kind.BONFIRE : ContinentSite.Kind.BEACON);
    }

    /** La puerta de la Segunda Muralla que da a un distrito de fuera. */
    public static ContinentSite door(Realm realm) { return ContinentSite.byId("puerta_" + realm.id); }

    /** A qué distrito da una puerta de la Segunda Muralla, o null. */
    public static Realm behind(ContinentSite door) {
        return Arrays.stream(Realm.outer()).filter(r -> door(r) == door).findFirst().orElse(null);
    }

    public static int sealsLit(ExpeditionState s, Realm realm) { return (int) seals(realm).stream().filter(s::hasSeal).count(); }

    /** Liberado: sin presión y con las cartas de Pórpora. El Umbral no tiene Calamidad, así que le bastan sus sellos. */
    public static boolean isFree(ExpeditionState s, Realm realm) {
        if (!realm.isDistrict()) return false;
        return realm == Realm.UMBRAL ? sealsLit(s, realm) >= SEALS : s.hasBreath(realm);
    }

    /** Las cartas de Pórpora no sirven en el Continente hasta liberar el distrito en el que estás. */
    public static boolean allowsCards(ExpeditionState s, Realm realm) { return !realm.isContinent() || isFree(s, realm); }

    /** ¿Se puede entrar? El primero, con las Puertas abiertas; los demás, al liberar el anterior; y los de fuera, si le han abierto su puerta. */
    public static boolean isReached(ExpeditionState s, Realm realm) {
        if (!s.isOpen() || !realm.isDistrict()) return false;
        if (isOuter(realm)) return s.hasDoor(realm);
        int order = realm.order();
        return order <= 1 || isFree(s, Realm.inner()[order - 2]);
    }

    /** ¿Le contestan si llama a la puerta de ese distrito? De una en una, y con todo lo de dentro liberado. */
    public static boolean canCall(INenCapability cap, Realm realm) {
        return isActFour(cap) && cap.expedition().isOpen() && !cap.expedition().hasDoor(realm) && now(cap) == realm;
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
        for (Realm each : Realm.outer()) {
            s.openDoor(each);
            if (each == realm) return;
            finish(s, each);
        }
    }

    /** Un distrito de fuera, de la puerta a la guarida. */
    public static void finish(ExpeditionState s, Realm outer) {
        s.openDoor(outer);
        seals(outer).forEach(s::light);
        s.light(beacon(outer));
        s.addBreath(outer);
    }

    /** Como {@link #reach}, pero se queda delante de la puerta de uno de fuera, sin haber llamado todavía. */
    public static void reachDoor(ExpeditionState s, Realm outer) {
        Realm before = null;
        for (Realm each : Realm.outer()) if (each.order() < outer.order()) before = each;
        reach(s, before == null ? Realm.BLANCO : before);
        if (before != null) {
            finish(s, before);
            return;
        }
        seals(Realm.BLANCO).forEach(s::light);
        s.light(beacon(Realm.BLANCO));
        s.addBreath(Realm.BLANCO);
    }

    /** El distrito de dentro en el que está ahora, o null si ya los ha liberado todos. */
    public static Realm current(ExpeditionState s) { return first(s, Realm.inner()); }

    /** El distrito que le toca, contando los de fuera si ya está en el cuarto acto. Null si no le queda ninguno. */
    public static Realm now(INenCapability cap) {
        Realm inner = current(cap.expedition());
        return inner != null || !isActFour(cap) ? inner : first(cap.expedition(), Realm.outer());
    }

    private static Realm first(ExpeditionState s, Realm[] all) {
        for (Realm realm : all) if (!isFree(s, realm)) return realm;
        return null;
    }

    public static boolean isLairOpen(ExpeditionState s, Realm realm) {
        return isReached(s, realm) && sealsLit(s, realm) >= needed(realm) && !realm.calamity.isEmpty();
    }
}
