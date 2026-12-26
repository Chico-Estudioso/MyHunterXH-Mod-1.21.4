package com.myhunterxh.company;

import com.myhunterxh.nen.HunterAttribute;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Que nadie se quede mirando: a quien no le has dicho qué hacer, se pone a lo que más falte, y cambia si se abre algo más urgente. Se
 * repasa cada pocos segundos, así que da igual por qué se haya quedado sin sitio. Lo que eliges tú a mano no se toca.
 */
public final class Staff {
    /** Por orden: primero comer y construir, luego el dojo y el dinero. Los alumnos salen varias veces: son los cazadores de mañana. */
    private static final List<Job> ORDER = List.of(Job.CONSTRUCTOR, Job.LABRIEGO, Job.INSTRUCTOR, Job.ALUMNO, Job.MERCADER, Job.MINERO, Job.ALUMNO, Job.LENADOR,
            Job.ALUMNO, Job.HERRERO, Job.ALUMNO, Job.SANADOR, Job.ALUMNO);

    private Staff() {}

    static void place(Clan clan) {
        List<Member> free = new ArrayList<>(clan.members.stream().filter(m -> !m.chosen && m.away == 0).toList());
        Map<Job, Integer> taken = new EnumMap<>(Job.class);
        for (Member m : clan.members) if (!free.contains(m) && m.away != Member.ESCORT) taken.merge(m.job, 1, Integer::sum);
        List<Job> wanted = new ArrayList<>();
        Map<Job, Integer> asked = new EnumMap<>(Job.class);
        for (int round = 0; round < clan.members.size(); round++) {
            for (Job job : ORDER) {
                int upTo = Math.min(asked.merge(job, 1, Integer::sum), clan.places(job));
                if (wanted.size() >= free.size() || taken.getOrDefault(job, 0) >= upTo) continue;
                wanted.add(job);
                taken.merge(job, 1, Integer::sum);
            }
        }
        // Quien ya está en uno de esos puestos se queda, empezando por quien más sabe enseñar; lo demás se reparte.
        free.sort(Comparator.comparingInt(m -> -Arrays.stream(m.mastery).sum()));
        free.removeIf(m -> wanted.remove(m.job));
        for (Job job : wanted) {
            Member m = Collections.max(free, fit(job));
            free.remove(m);
            m.job = job;
        }
        free.forEach(m -> m.job = Job.NINGUNO);
        clan.settle();
    }

    /** Quién lo haría mejor. A aprender va quien más tiene por aprender. */
    private static Comparator<Member> fit(Job job) {
        return job.attribute == null ? Comparator.comparingInt(m -> -m.power()) : Comparator.comparingInt(m -> m.get(job.attribute));
    }

    /** El oficio en el que más destacaría, para saberlo antes de que entre. */
    public static Job talent(Member m) {
        HunterAttribute best = HunterAttribute.FUERZA;
        for (HunterAttribute a : HunterAttribute.values()) if (m.get(a) > m.get(best)) best = a;
        for (Job j : ORDER) if (j.attribute == best && j != Job.INSTRUCTOR) return j;
        return Job.NINGUNO;
    }

    /** Lo que empujan entre todos en una obra. Quien no tiene oficio echa una mano; si no hay nadie más, arrima el hombro todo el mundo. */
    public static double hands(Clan clan) {
        double hands = 0;
        for (Member m : clan.members) {
            if (m.job == Job.CONSTRUCTOR) hands += clan.output(m);
            else if (m.job == Job.NINGUNO && m.ready()) hands += 0.35 * clan.spirits();
        }
        return hands > 0 ? hands : 0.1 * clan.spirits() * clan.members.stream().filter(Member::ready).count();
    }
}
