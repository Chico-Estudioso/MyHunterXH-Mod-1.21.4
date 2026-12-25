package com.myhunterxh.company;

import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/**
 * Que venga gente. Quien busca sitio espera junto a la hoguera y dice lo que pide: si el clan lo tiene, se queda sin más; si le falta
 * algo, se le puede compensar con dinero. Lo único que no se compra es la cama. Nadie se marcha con prisa ni pide imposibles.
 */
public final class Recruiting {
    /** Gente a la vez esperando. */
    public static final int BOARD = 3;
    /** Lo que cuesta buscar a otra gente (la primera vez de cada día, nada), y lo que pide cada uno por cada cosa que falta. */
    public static final int AD = 1_000, BONUS = 2_500;

    private Recruiting() {}

    /** Al empezar el día: si no cabe nadie más, quien lleva más tiempo esperando algo que no hay deja su sitio a otra persona. */
    static void refresh(Clan clan, RandomSource random) {
        if (clan.board.size() >= BOARD) {
            for (Candidate c : clan.board) {
                if (c.missing(clan).isEmpty()) continue;
                clan.board.remove(c);
                break;
            }
        }
        fill(clan, random);
    }

    /** Siempre hay al menos una persona que solo pide una cama. */
    static void fill(Clan clan, RandomSource random) {
        while (clan.board.size() < BOARD) {
            clan.board.add(Candidate.fresh(clan, clan.board.stream().noneMatch(c -> c.asks.equals(java.util.List.of(Topic.CASA))), random));
        }
    }

    /** Lo que cuesta ahora buscar a otra gente. */
    public static int adPrice(Clan clan) { return clan.adDay == clan.day() ? AD : 0; }

    public static Component advertise(Clan clan, RandomSource random) {
        int price = adPrice(clan);
        if (clan.jenny < price) return Clan.tr("no_money", price);
        clan.jenny -= price;
        clan.adDay = clan.day();
        clan.board.clear();
        fill(clan, random);
        return Clan.tr("ad.done");
    }

    /** Lo que hay que darle para que se quede ya, aunque falte algo de lo que pide. */
    public static int price(Clan clan, Candidate c) { return BONUS * c.missing(clan).size(); }

    /** Por qué no puede entrar nadie ahora, o null. */
    public static Component noRoom(Clan clan) {
        if (clan.members.size() >= clan.most()) return Clan.tr("join.full", clan.most(), clan.level() + 1);
        return clan.beds() <= clan.members.size() ? Clan.tr("join.no_bed") : null;
    }

    /** ¿Se quedaría ahora mismo, sin pedir nada a cambio? */
    public static boolean ready(Clan clan, Candidate c) { return noRoom(clan) == null && c.missing(clan).isEmpty(); }

    /** Se queda, y se pone a lo que haga falta. Null si todo bien; si no, por qué no. */
    public static Component join(Clan clan, Candidate c) {
        Component no = noRoom(clan);
        if (no != null) return no;
        int price = price(clan, c);
        if (clan.jenny < price) return Clan.tr("no_money", price);
        clan.jenny -= price;
        clan.board.remove(c);
        clan.members.add(c.who);
        clan.settle();
        Staff.place(clan);
        clan.addFame(8);
        clan.report(1, "joined", c.who.name, "@clan.myhunterxh.job." + c.who.job.id);
        return null;
    }

    /** Alguien que se ha cruzado con quien lo fundó por el mundo y va a ver el pueblo. False si hoy ya va alguien. */
    public static boolean invite(Clan clan, RandomSource random) {
        if (clan.banner == null || clan.inviteDay == clan.day()) return false;
        clan.inviteDay = clan.day();
        if (clan.board.size() >= BOARD) clan.board.remove(0);
        clan.board.add(Candidate.fresh(clan, true, random));
        return true;
    }
}
