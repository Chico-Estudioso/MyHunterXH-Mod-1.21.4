package com.myhunterxh.company;

import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Qué conviene hacer ahora con el clan: una frase y, si se puede, un botón que ya lo hace. Siguiendo solo esto el pueblo crece; lo
 * comprueba {@code ClanTests.adviceIsEnough}.
 *
 * @param action lo que se manda al servidor; {@code tab|<pestaña>|<id>} solo lleva a otra pestaña, y vacío es que toca esperar
 */
public record Advice(Component text, String action) {
    /** Por este orden se levanta un pueblo: primero comer y dormir, luego lo que da dinero, y con eso el dojo. */
    private static final List<BuildingKind> ORDER = List.of(BuildingKind.SEDE, BuildingKind.HUERTO, BuildingKind.CASA, BuildingKind.PABELLON, BuildingKind.CASA, BuildingKind.MINA,
            BuildingKind.MERCADO, BuildingKind.DOJO, BuildingKind.CASA, BuildingKind.ASERRADERO, BuildingKind.FRAGUA, BuildingKind.CASA, BuildingKind.ENFERMERIA,
            BuildingKind.EMBARCADERO, BuildingKind.CASA);

    private static Advice of(String key, String action, Object... args) { return new Advice(Clan.tr("advice." + key, args), action); }

    /** {@code bag}: lo que lleva encima quien juega, o null si solo cuenta lo del Arca. */
    public static Advice next(Clan clan, INenCapability cap, Inventory bag) {
        if (clan.banner == null) return new Advice(Clan.tr("moving"), "");
        if (clan.buildings.isEmpty()) return of("seat", "raise|" + BuildingKind.SEDE);
        if (clan.unpaid) {
            int need = (int) clan.wages() - clan.jenny;
            return cap != null && cap.getJenny() >= need ? of("pay", "deposit|" + need, need) : of("pay_poor", "", need);
        }
        Building broken = clan.buildings.stream().filter(b -> b.broken && !b.works).findFirst().orElse(null);
        if (broken != null) return of("broken", "tab|OBRAS|" + broken.id, broken.kind.label());
        if (clan.hungry && clan.has(BuildingKind.HUERTO)) return of(Stock.carries(bag) ? "food" : "food_none", Stock.carries(bag) ? "store" : "");

        if (!clan.hasMauro && cap != null && Huntmaster.refusal(cap.hunt()) == null) return of("mauro", "mauro|join");
        for (Candidate c : clan.board) if (Recruiting.ready(clan, c)) return of("welcome", "join|" + c.who.id, c.who.name);
        if (cap != null) {
            for (Member m : clan.members) {
                boolean can = m.job == Job.INSTRUCTOR && Arrays.stream(HunterAttribute.values()).anyMatch(a -> Dojo.refusal(clan, m, a, cap) == null);
                if (can) return of("teach", "tab|DOJO|" + m.id, m.name);
            }
        }
        for (Member m : clan.members) {
            if (m.stars < 5 && Dojo.refusal(clan, m) == null && Dojo.odds(m) >= 50 && spare(clan, Dojo.fee(m.stars + 1))) {
                return of("exam", "exam|" + m.id, m.name, Dojo.odds(m));
            }
        }
        for (Mission m : clan.offers) {
            List<Member> team = Dispatch.pick(clan, m);
            if (!team.isEmpty()) {
                return of("errand", "send|" + m.id + "|" + String.join(",", team.stream().map(t -> t.id.toString()).toList()), m.label(), Dispatch.chance(m.errand, team));
            }
        }

        Building doing = clan.buildings.stream().filter(b -> b.works).findFirst().orElse(null);
        if (doing != null) return of("wait_works", "", doing.kind.label(), Math.round(Works.progress(doing) * 100));
        Advice works = works(clan, cap, bag);
        if (works != null) return works;
        Component no = Recruiting.noRoom(clan);
        if (no == null) for (Candidate c : clan.board) return of("bring", "tab|GENTE|" + c.who.id, c.who.name, c.missing(clan).get(0).label());
        return clan.level() < Clan.TOP_LEVEL ? of("fame", "tab|MISIONES|", clan.level() + 1, Clan.fameFor(clan.level() + 1) - clan.fame) : of("top", "");
    }

    /** Lo siguiente que levantar o mejorar. Si no llega, se ahorra para eso y solo se adelanta lo que no lo retrase. */
    private static Advice works(Clan clan, INenCapability cap, Inventory bag) {
        Advice saving = null;
        int kept = 0;
        int[] seen = new int[BuildingKind.values().length];
        for (BuildingKind kind : ORDER) {
            if (clan.count(kind) >= ++seen[kind.ordinal()] || ClanActions.refusal(clan, kind) != null) continue;
            BuildingKind.Cost cost = kind.cost(1);
            if (affords(clan, bag, cost) && (kept == 0 || spare(clan, cost.jenny() + kept))) return of("build", "raise|" + kind, kind.label());
            if (saving != null) continue;
            kept = cost.jenny();
            saving = gather(clan, cap, bag, kind.label(), "" + kind, cost);
        }
        if (saving != null) return saving;
        List<Building> old = clan.buildings.stream().filter(b -> ClanActions.refusal(clan, b) == null && ClanActions.next(b) != null)
                .sorted(Comparator.comparingInt((Building b) -> ClanActions.next(b).jenny())).toList();
        for (Building b : old) if (affords(clan, bag, ClanActions.next(b))) return of("upgrade", "upgrade|" + b.id, b.kind.label(), b.level + 1);
        if (old.isEmpty()) return null;
        return gather(clan, cap, bag, old.get(0).kind.label(), "" + old.get(0).id, ClanActions.next(old.get(0)));
    }

    /** Lo que falta. Si es solo dinero y quien juega lo lleva encima, se ofrece a ponerlo. */
    private static Advice gather(Clan clan, INenCapability cap, Inventory bag, Component what, String key, BuildingKind.Cost cost) {
        int need = (int) (cost.jenny() + 3 * clan.wages() - clan.jenny);
        if (cap != null && need > 0 && cap.getJenny() >= need && Stock.covers(clan, bag, new BuildingKind.Cost(0, cost.wood(), cost.stone(), cost.iron()))) {
            return of("fund", "deposit|" + need, what, need);
        }
        return of("gather", "tab|OBRAS|" + key, what, Stock.lacking(clan, bag, cost));
    }

    private static boolean affords(Clan clan, Inventory bag, BuildingKind.Cost cost) { return Stock.covers(clan, bag, cost) && (cost.jenny() == 0 || spare(clan, cost.jenny())); }

    /** Que después de pagarlo queden jornales para unos días. */
    private static boolean spare(Clan clan, int jenny) { return clan.jenny >= jenny + 3 * clan.wages(); }
}
