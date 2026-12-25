package com.myhunterxh.robe;

import com.myhunterxh.company.Clans;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.underworld.UnderworldChapter;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * Lo que se cose en la túnica por cada hazaña. Una pegatina nueva es una línea aquí, su dibujo en {@code textures/gui/robe_stickers.png}
 * (doce píxeles más a la derecha) y sus textos. Se guardan por su nombre y se dibujan por su orden: añadir siempre al final.
 */
public enum Sticker {
    ILLUMI(boss("illumi")), HISOKA(boss("hisoka")), RAZOR(boss("razor")), POUF(boss("pouf")), UVOGIN(boss("uvogin")),
    NEFERPITOU(boss("neferpitou")), MERUEM(boss("meruem")),
    BRION(calamity(Realm.TIERRA_ROJA)), HELLBELL(calamity(Realm.DUNAS)), AI(calamity(Realm.SELVA)), PAP(calamity(Realm.GRIETA)),
    ZOBAE(calamity(Realm.BLANCO)),
    /** El Corazón Escarlata, al acabar el arco de Pórpora. */
    CORAZON(p -> UnderworldChapter.of(cap(p)) == UnderworldChapter.FIN),
    /** La primera presa grande estudiada entera. */
    ALFA(p -> cap(p).hunt().studied(true) > 0),
    /** Llegar a los pisos de Nen del Coliseo. */
    TORRE(p -> cap(p).getArenaFloor() >= 200),
    /** Cinco honduras del Sin Nombre. */
    HONDURA(p -> cap(p).nameless().best() >= 5),
    /** Fundar un clan. */
    CLAN(p -> Clans.of(p.getServer()).owned(p) != null),
    TIZNE(calamity(Realm.FRAGUAS)), NUMA(calamity(Realm.MAR_COLGANTE)), NANA(calamity(Realm.TIERRA_VIVA)),
    /** Las tres primeras estrellas. */
    ESTRELLA(star(HunterRank.STAR_1)), HUELLA(star(HunterRank.STAR_2)), PUNO(star(HunterRank.STAR_3));

    /** Lado de una pegatina, en píxeles del patrón, y cuántas caben en una túnica. */
    public static final int SIZE = 12, MAX = 3;

    private final Predicate<ServerPlayer> won;

    Sticker(Predicate<ServerPlayer> won) { this.won = won; }

    private static Predicate<ServerPlayer> boss(String id) { return p -> cap(p).hasDefeatedBoss(id); }
    private static Predicate<ServerPlayer> calamity(Realm realm) { return p -> cap(p).expedition().hasBreath(realm); }
    private static Predicate<ServerPlayer> star(HunterRank rank) { return p -> cap(p).getHunterRank().ordinal() >= rank.ordinal(); }
    private static INenCapability cap(ServerPlayer p) { return NenCapabilityProvider.get(p); }

    public boolean isWonBy(ServerPlayer p) { return won.test(p); }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public String key() { return "sticker.myhunterxh." + id(); }

    public static Sticker byId(String id) {
        for (Sticker s : values()) if (s.id().equals(id)) return s;
        return null;
    }
}
