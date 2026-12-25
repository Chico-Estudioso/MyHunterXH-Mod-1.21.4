package com.myhunterxh.company;

import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

import java.util.List;

/**
 * Convencer a la gente de que se venga: no se compra, se habla. Lo que le importa y el clan puede respaldar convence mucho; lo que le
 * importa y no hay, lo dice; lo que le molesta resta. (Adaptado de la aldea de Cari&amp;Company, del propio autor.)
 */
public final class Recruiting {

    /** Gente a la vez en el tablón, días que espera, y veces que se le puede hablar al día. */
    public static final int BOARD = 3, STAY = 3, TALKS = 4;
    private static final int BACKED = 45, NEUTRAL = 8, DISLIKED = 15;
    /** Lo que cuesta poner un anuncio, que trae gente nueva. */
    public static final int AD = 1_500;

    /** Lo que contesta, y lo que ha cambiado su interés. */
    public record Reply(String key, int delta) {
        public Component text(Candidate c) {
            return Component.translatable("clan.myhunterxh.reply." + key, c.who.name, c.likes.get(0).label(), c.likes.get(1).label());
        }
    }

    private Recruiting() {}

    /** Al empezar el día: se va quien se ha cansado de esperar y viene gente nueva. */
    static void refresh(Clan clan, RandomSource random) {
        clan.board.removeIf(c -> c.until < clan.day());
        clan.board.forEach(c -> c.talks = 0);
        fill(clan, random);
    }

    static void fill(Clan clan, RandomSource random) {
        while (clan.board.size() < BOARD) clan.board.add(Candidate.fresh(clan, random));
    }

    /** Un anuncio: cambia a quien no ha hablado con nadie. */
    public static Component advertise(Clan clan, RandomSource random) {
        if (clan.jenny < AD) return Clan.tr("no_money", AD);
        if (clan.board.stream().allMatch(c -> c.interest > 0)) return Clan.tr("ad.busy");
        clan.jenny -= AD;
        clan.board.removeIf(c -> c.interest == 0);
        fill(clan, random);
        return Clan.tr("ad.done");
    }

    public static Reply pitch(Clan clan, Candidate c, Topic topic) {
        if (c.talks >= TALKS) return new Reply("tired", 0);
        c.talks++;
        if (c.told.contains(topic)) return new Reply("again", 0);
        int delta;
        String key;
        if (topic == c.dislike) {
            delta = -DISLIKED;
            key = "dislike";
        } else if (!c.likes.contains(topic)) {
            delta = NEUTRAL;
            key = "neutral";
        } else if (topic.backedBy(clan)) {
            delta = BACKED;
            key = "backed." + topic.id;
        } else {
            return new Reply("doubt." + topic.id, 0); // cuando lo haya, se le podrá volver a contar
        }
        c.told.add(topic);
        if (delta > 0) delta = (int) Math.round(delta * c.who.nature.ears);
        int before = c.interest;
        c.interest = Math.max(0, Math.min(Candidate.CONVINCED, before + delta));
        c.until = Math.max(c.until, clan.day() + 1);
        return new Reply(key, c.interest - before);
    }

    /** Con todo lo que quería oír ya dicho, basta con preguntárselo. */
    public static boolean convinced(Candidate c) { return c.interest >= Candidate.CONVINCED || c.told.containsAll(c.likes); }

    /** Se viene. Null si todo bien; si no, por qué no. */
    public static Component join(Clan clan, Candidate c) {
        if (!convinced(c)) return Clan.tr("join.not_yet", c.who.name);
        if (clan.members.size() >= clan.most()) return Clan.tr("join.full", clan.most());
        if (clan.beds() <= clan.members.size()) return Clan.tr("join.no_bed");
        clan.board.remove(c);
        clan.members.add(c.who);
        clan.settle();
        clan.addFame(8);
        clan.report(1, "joined", c.who.name);
        return null;
    }

    /** De qué se le puede hablar aún. */
    public static List<Topic> left(Candidate c) {
        return java.util.Arrays.stream(Topic.values()).filter(t -> !c.told.contains(t)).toList();
    }
}
