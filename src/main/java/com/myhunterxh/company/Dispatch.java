package com.myhunterxh.company;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.prestige.Mineral;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.Objects;

/** Los encargos: cuáles hay cada día, a quién se puede mandar, qué opciones tiene y qué pasa al volver. Nadie muere. */
public final class Dispatch {

    /** Encargos nuevos cada día, y cuánta gente cabe en uno. */
    public static final int OFFERS = 5, TEAM = 3;

    private Dispatch() {}

    // ── El tablón ─────────────────────────────────────────────────────────────

    static void refresh(Clan clan, RandomSource random) {
        clan.offers.clear();
        int best = clan.members.stream().mapToInt(m -> m.stars).max().orElse(-1);
        List<Errand> trips = trips(clan);
        for (int i = 0; i < OFFERS; i++) {
            // El último es un viaje, si hay a dónde ir; uno es un poco más de lo que hay, para tener a qué aspirar.
            Errand pick;
            if (i == OFFERS - 1 && !trips.isEmpty()) {
                pick = trips.get(random.nextInt(trips.size()));
            } else {
                int stars = Mth.clamp(i == 0 ? best + 1 : i < 3 ? best : best - 1 - random.nextInt(2), -1, 4);
                List<Errand> all = new ArrayList<>(Errand.plain(stars));
                all.removeIf(e -> clan.offers.stream().anyMatch(o -> o.errand == e));
                if (all.isEmpty()) all = Errand.plain(Math.max(-1, stars - 1));
                pick = all.get(random.nextInt(all.size()));
            }
            clan.offers.add(new Mission(clan.nextId(), pick, 0));
        }
    }

    /** Los distritos a los que llega el dirigible: dos por nivel del embarcadero, y solo con el faro encendido. */
    private static List<Errand> trips(Clan clan) {
        int reach = 2 * clan.levelOf(BuildingKind.EMBARCADERO);
        List<Errand> out = new ArrayList<>();
        for (Errand e : Errand.values()) if (e.realm != null && e.realm.order() <= reach && clan.routes.contains(e.realm.id)) out.add(e);
        return out;
    }

    /** Cuántos grupos puede haber fuera a la vez. */
    public static int teams(Clan clan) { return 1 + clan.levelOf(BuildingKind.SEDE) + (clan.has(BuildingKind.EMBARCADERO) ? 1 : 0); }

    // ── Opciones ──────────────────────────────────────────────────────────────

    /** Lo que suma un grupo en un atributo: lo del mejor y un cuarto de lo de los demás. */
    public static int score(List<Member> team, HunterAttribute a) {
        int best = 0, sum = 0;
        for (Member m : team) {
            best = Math.max(best, m.get(a));
            sum += m.get(a);
        }
        return best + (sum - best) / 4;
    }

    /** Tipos de Nen vecinos en el hexágono: se cubren entre ellos. */
    public static int harmony(List<Member> team) {
        int pairs = 0;
        for (int i = 0; i < team.size(); i++) {
            for (int j = i + 1; j < team.size(); j++) {
                if (team.get(i).knowsType() && team.get(j).knowsType() && team.get(i).type.isAdjacentTo(team.get(j).type)) pairs++;
            }
        }
        return Math.min(8, 4 * pairs);
    }

    /** Probabilidad de que salga bien, de 0 a 100. */
    public static int chance(Errand e, List<Member> team) {
        if (team.isEmpty()) return 0;
        double ratio = (score(team, e.first) + score(team, e.second)) / 2.0 / e.need;
        return Mth.clamp((int) Math.round(50 + (ratio - 1) * 90) + harmony(team), 3, 96);
    }

    public static boolean hasLeader(Errand e, List<Member> team) { return team.stream().anyMatch(m -> m.stars >= e.stars); }

    /** Con esta probabilidad ya compensa salir. */
    private static final int WORTH = 65;

    /** Quién iría a ese encargo sin dejar el pueblo sin comer ni el dojo a medias: la menos gente que lo saque bien. Vacío si no merece la pena. */
    public static List<Member> pick(Clan clan, Mission m) {
        // Quien vende y quien aprende, los últimos; y a quien aprende solo se le saca del dojo si no hay para pagar los jornales.
        int most = clan.jenny < 6 * clan.wages() ? 2 : 1;
        for (int reach = 0; reach <= most; reach++) for (int size = 1; size <= TEAM; size++) {
            int far = reach;
            List<Member> team = strongest(clan, m.errand, size, who -> (far > 0 || who.job != Job.MERCADER) && (far > 1 || !Dojo.learning(clan, who)));
            if (refusal(clan, m, team) == null && chance(m.errand, team) >= WORTH) return team;
        }
        return List.of();
    }

    /** Los que mejor lo harían de los que pueden ir, con alguien que tenga el rango que piden. */
    public static List<Member> strongest(Clan clan, Errand e, int size) { return strongest(clan, e, size, m -> true); }

    private static List<Member> strongest(Clan clan, Errand e, int size, Predicate<Member> who) {
        List<Member> can = clan.members.stream().filter(m -> m.ready() && m.job != Job.LABRIEGO && who.test(m))
                .sorted(java.util.Comparator.comparingInt((Member m) -> -m.get(e.first) - m.get(e.second))).toList();
        List<Member> team = new ArrayList<>(can.subList(0, Math.min(size, can.size())));
        if (!team.isEmpty() && !hasLeader(e, team)) can.stream().filter(m -> m.stars >= e.stars).findFirst().ifPresent(m -> team.set(team.size() - 1, m));
        return team;
    }

    // ── Salir y volver ────────────────────────────────────────────────────────

    /** Por qué no pueden salir, o null. */
    public static Component refusal(Clan clan, Mission m, List<Member> team) {
        if (team.isEmpty() || team.size() > TEAM) return Clan.tr("mission.pick");
        if (team.stream().anyMatch(who -> !who.ready())) return Clan.tr("mission.not_ready");
        if (!hasLeader(m.errand, team)) return Clan.tr("mission.no_leader", "★" + m.errand.stars);
        if (clan.running.stream().filter(r -> !r.isExam()).count() >= teams(clan)) return Clan.tr("mission.full", teams(clan));
        return null;
    }

    /** Salen. */
    public static Component send(Clan clan, Mission m, List<Member> team) {
        Component no = refusal(clan, m, team);
        if (no != null) return no;
        clan.offers.remove(m);
        leave(clan, m, team);
        return null;
    }

    static void leave(Clan clan, Mission m, List<Member> team) {
        for (Member who : team) {
            m.team.add(who.id);
            who.away = m.id;
        }
        m.ends = clan.clock + m.seconds();
        clan.running.add(m);
    }

    static void finish(Clan clan, Mission m, RandomSource random) {
        List<Member> team = new ArrayList<>(m.team.stream().map(clan::member).filter(Objects::nonNull).toList());
        if (m.isExam()) {
            clan.running.remove(m);
            if (!team.isEmpty()) Dojo.grade(clan, team.get(0), m.star, random);
            return;
        }
        Errand e = m.errand;
        boolean won = !team.isEmpty() && random.nextInt(100) < chance(e, team);
        String who = String.join(", ", team.stream().map(t -> t.name).toList());
        // En el Continente, salir mal puede ser no encontrar el camino de vuelta.
        if (!won && e.realm != null && !m.lost && random.nextInt(5) < 2) {
            m.lost = true;
            m.ends = clan.clock + m.seconds();
            clan.report(-1, "lost", who, e.key());
            return;
        }
        clan.running.remove(m);
        for (Member t : team) {
            t.away = 0;
            t.missions++;
            int more = won ? 1 + (e.stars >= 3 ? 1 : 0) : 1;
            t.grow(e.first.ordinal(), more);
            t.grow(e.second.ordinal(), more);
        }
        if (won) {
            clan.missionsWon++;
            int paid = clan.earn((int) (pay(e) * (m.lost ? 0.5 : 1)));
            clan.addFame(e.fame());
            loot(clan, e, random);
            clan.report(1, "won." + e.id, who, "" + paid);
            return;
        }
        int hurt = 1 + random.nextInt(team.size());
        for (int i = 0; i < hurt; i++) team.get(i).hurt = Clan.DAY * (2 + Math.max(0, e.stars)) / 2;
        clan.report(-1, "failed." + e.id, who, "" + hurt);
    }

    /** Lo que pagan por él. */
    public static int pay(Errand e) { return (int) (e.jenny * NenConfig.COMMON.clanPay.get()); }

    /** Lo que traen además del dinero. */
    private static void loot(Clan clan, Errand e, RandomSource random) {
        if (e.stars >= 1) clan.store(ModItems.RAW_NEN_CRYSTAL.get(), 1 + random.nextInt(1 + e.stars));
        if (e.stars >= 3 && random.nextInt(2) == 0) clan.store(ModItems.STAR_FRAGMENT.get(), 1);
        if (e.stars >= 4 && random.nextInt(3) == 0) clan.store(ModItems.REFINED_NEN_CRYSTAL.get(), 1);
        if (e.realm == null) return;
        // Del Continente vuelven con el mineral que sabe reconocer quien fundó el clan.
        Mineral mineral = Mineral.of(Math.min(clan.rebirths, Mineral.values().length));
        if (mineral != null) clan.store(mineral.item(), 1 + random.nextInt(2) + e.realm.order() / 3);
        clan.store(ModItems.STAR_FRAGMENT.get(), 1);
    }
}
