package com.myhunterxh.company;

import net.minecraft.util.RandomSource;

import java.util.List;

/** Los nombres de la gente del clan. Todos nuestros. */
final class Names {

    private static final List<String> ALL = List.of("Abero", "Ansel", "Baruk", "Bisca", "Brisa", "Caldo", "Cirel", "Corvin", "Dalia", "Dessa",
            "Dorrin", "Edda", "Elio", "Enzo", "Farah", "Fenn", "Galo", "Gisla", "Hanno", "Hesper", "Ilde", "Inko", "Iris", "Jarek", "Jun", "Kael",
            "Kiro", "Lazar", "Lirio", "Lumen", "Mael", "Mirta", "Nadir", "Neria", "Nilo", "Odra", "Orrin", "Pavel", "Pilar", "Quill", "Ramiro",
            "Reika", "Rosco", "Sabin", "Selka", "Soren", "Tamsin", "Teodo", "Ume", "Urko", "Vanda", "Vesna", "Wendel", "Ximo", "Yara", "Yoel",
            "Zadie", "Zoran");

    private Names() {}

    /** Uno que no tenga nadie del clan ni del tablón. */
    static String free(Clan clan, RandomSource random) {
        int at = random.nextInt(ALL.size());
        for (int i = 0; i < ALL.size(); i++) {
            String name = ALL.get((at + i) % ALL.size());
            if (clan.members.stream().noneMatch(m -> m.name.equals(name)) && clan.board.stream().noneMatch(c -> c.who.name.equals(name))) return name;
        }
        return ALL.get(at);
    }
}
