package com.myhunterxh.company;

import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.mentor.lesson.LessonKind;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** El dojo: tú enseñas a los instructores, ellos entrenan a los alumnos y los alumnos se presentan al examen. */
public final class Dojo {

    static final int EXAM_SECONDS = 300;
    private static final int[] FEES = {500, 1_500, 4_000, 9_000, 18_000, 35_000};
    /** Lo que tienes que saber tú de un atributo por cada nivel de maestría que enseñas. */
    private static final int KNOW = 15;
    /** Las tres pruebas y los dos atributos que mira cada una. */
    public enum Trial {
        CONOCIMIENTO(HunterAttribute.CONTROL, HunterAttribute.PERCEPCION),
        ARENA(HunterAttribute.FUERZA, HunterAttribute.RESISTENCIA),
        INGENIO(HunterAttribute.AGILIDAD, HunterAttribute.AURA);

        public final HunterAttribute first, second;

        Trial(HunterAttribute first, HunterAttribute second) {
            this.first = first;
            this.second = second;
        }

        public Component label() { return Component.translatable("clan.myhunterxh.trial." + name().toLowerCase(java.util.Locale.ROOT)); }
    }

    private Dojo() {}

    // ── Clases ────────────────────────────────────────────────────────────────

    /** Por qué no puedes darle clase de eso ahora, o null. */
    public static Component refusal(Clan clan, Member m, HunterAttribute a, INenCapability cap) {
        int have = m.mastery[a.ordinal()];
        if (!clan.has(BuildingKind.DOJO)) return Clan.tr("dojo.none");
        if (m.job != Job.INSTRUCTOR) return Clan.tr("dojo.not_instructor");
        if (!m.ready()) return Clan.tr("mission.not_ready");
        if (have >= Member.MASTERY) return Clan.tr("dojo.master");
        if (m.classDay == clan.day()) return Clan.tr("dojo.tomorrow");
        int need = KNOW * (have + 1);
        return HunterAttributes.value(cap, a) < need ? Clan.tr("dojo.you_first", Component.translatable(a.key()), need) : null;
    }

    /** Has acabado una clase: según te haya salido, así ha aprendido. */
    public static void taught(ServerPlayer p, UUID member, LessonKind kind, int grade) {
        Clan clan = Clans.of(p.server).owned(p);
        Member m = clan == null ? null : clan.member(member);
        if (m == null) return;
        if (grade <= 0) {
            p.displayClientMessage(Clan.tr("dojo.nothing", m.name), false);
            return;
        }
        int a = kind.attribute.ordinal();
        boolean up = learn(clan, m, a, grade);
        Component what = Component.translatable(kind.attribute.key());
        p.displayClientMessage(up ? Clan.tr("dojo.up", m.name, what, m.mastery[a]) : Clan.tr("dojo.learned", m.name, what, m.medals[a], Member.medalsFor(m.mastery[a])), false);
        HunterAttributes.train(p, NenCapabilityProvider.get(p), kind.attribute, 10 * grade);
        Clans.of(p.server).setDirty();
    }

    /** Lo que se le queda de una clase con esa nota (1 a 3). True si con eso ya enseña a otro nivel. */
    public static boolean learn(Clan clan, Member m, int attribute, int grade) {
        m.classDay = clan.day();
        m.medals[attribute] += grade;
        m.grow(attribute, grade);
        if (m.mastery[attribute] >= Member.MASTERY || m.medals[attribute] < Member.medalsFor(m.mastery[attribute])) return false;
        m.medals[attribute] = 0;
        m.mastery[attribute]++;
        clan.addFame(5);
        return true;
    }

    /** Un instructor tuyo da clase aquí si hay amistad. */
    public static boolean canInvite(INenCapability cap, Teacher t) { return Bonds.level(cap, t) == Bonds.Level.COMPANERO; }

    /** Quién enseña mejor un atributo, y cuánto: los del clan que puedan trabajar y los invitados. */
    public static int best(Clan clan, HunterAttribute a) {
        int best = 0;
        for (Member m : clan.members) if (m.job == Job.INSTRUCTOR && clan.works(m)) best = Math.max(best, m.mastery[a.ordinal()]);
        for (Teacher t : clan.guests) if (t.lesson.attribute == a) best = Member.MASTERY;
        return best;
    }

    /** ¿Es un alumno al que todavía le pueden enseñar algo? */
    public static boolean learning(Clan clan, Member m) {
        return m.job == Job.ALUMNO && Arrays.stream(HunterAttribute.values()).anyMatch(a -> m.get(a) < Member.cap(best(clan, a)));
    }

    /** Un día de entrenamiento. */
    static void train(Clan clan) {
        if (!clan.has(BuildingKind.DOJO)) return;
        List<Member> students = clan.members.stream().filter(m -> m.job == Job.ALUMNO && clan.works(m)).toList();
        for (HunterAttribute a : HunterAttribute.values()) {
            int mastery = best(clan, a);
            if (mastery == 0) continue;
            for (Member m : students) {
                int left = Member.cap(mastery) - m.get(a);
                if (left > 0) m.grow(a.ordinal(), Math.min(left, clan.hungry || clan.unpaid ? 1 : 2 + mastery));
            }
        }
    }

    // ── Exámenes ──────────────────────────────────────────────────────────────

    /** Lo que piden las pruebas para esa estrella. */
    public static int bar(int star) { return 20 + 14 * star; }
    public static int fee(int star) { return FEES[star]; }

    /** Probabilidad de pasar una prueba, de 0 a 100. */
    public static int chance(Member m, Trial t, int star) {
        return Mth.clamp((int) Math.round(55 + ((m.get(t.first) + m.get(t.second)) / 2.0 - bar(star)) * 3), 5, 98);
    }

    /** Probabilidad de pasar las tres seguidas para su siguiente estrella. */
    public static int odds(Member m) {
        double all = 100;
        for (Trial t : Trial.values()) all *= chance(m, t, m.stars + 1) / 100.0;
        return (int) Math.round(all);
    }

    /** Por qué no se puede presentar, o null. */
    public static Component refusal(Clan clan, Member m) {
        if (m.stars >= 5) return Clan.tr("exam.top");
        if (!m.ready()) return Clan.tr("mission.not_ready");
        if (!clan.has(BuildingKind.DOJO)) return Clan.tr("dojo.none");
        return clan.jenny < fee(m.stars + 1) ? Clan.tr("exam.fee", fee(m.stars + 1)) : null;
    }

    public static Component present(Clan clan, Member m) {
        Component no = refusal(clan, m);
        if (no != null) return no;
        clan.jenny -= fee(m.stars + 1);
        Dispatch.leave(clan, new Mission(clan.nextId(), null, m.stars + 1), List.of(m));
        return null;
    }

    static void grade(Clan clan, Member m, int star, RandomSource random) {
        m.away = 0;
        for (Trial t : Trial.values()) {
            if (random.nextInt(100) < chance(m, t, star)) continue;
            m.grow(t.first.ordinal(), 2);
            m.grow(t.second.ordinal(), 2);
            clan.report(-1, "exam_failed", m.name, "★" + star, "@clan.myhunterxh.trial." + t.name().toLowerCase(java.util.Locale.ROOT));
            return;
        }
        m.stars = star;
        clan.addFame(20 * (star + 1));
        if (star == 0) clan.report(1, "exam_first", m.name, "@" + m.type.getTranslationKey());
        else clan.report(1, "exam_passed", m.name, "★" + star);
    }
}
