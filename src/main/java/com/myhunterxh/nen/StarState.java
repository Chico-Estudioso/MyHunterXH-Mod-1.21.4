package com.myhunterxh.nen;

import com.myhunterxh.common.config.Pace;
import com.myhunterxh.hunt.Grade;
import net.minecraft.nbt.CompoundTag;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Lo que alguien lleva hecho para sus pruebas de estrella <b>en esta vida</b>. Qué se pide lo dice {@code StarTrials}. Al renacer
 * empieza de cero; morir no quita nada.
 */
public final class StarState {

    /** ¿Tiene que pasar las pruebas? Solo quien juega: un enemigo, o un jugador de las pruebas de la CI, tiene el rango de su experiencia. */
    private boolean enrolled;
    private final Set<HunterRank> passed = EnumSet.noneOf(HunterRank.class);
    /** Usos en combate de cada técnica. */
    private final Map<String, Integer> practice = new TreeMap<>();
    /** La mejor pieza que ha sacado de cada especie. */
    private final Map<String, Grade> prey = new TreeMap<>();
    /** Cómo va su clan: 0 sin fundar, 1 fundado, 2 con Mauro, el maestro de bestias. Lo apunta el servidor para que lo vea la pantalla. */
    private int clan;
    /** El ritmo del mundo, apuntado por el servidor para lo mismo. */
    private Pace pace = Pace.NORMAL;

    public boolean isEnrolled() { return enrolled; }
    public void setEnrolled(boolean enrolled) { this.enrolled = enrolled; }

    public boolean hasPassed(HunterRank star) { return passed.contains(star); }
    public void pass(HunterRank star) { passed.add(star); }

    public int practice(String technique) { return practice.getOrDefault(technique, 0); }
    public void practise(String technique, int times) { practice.merge(technique, times, Integer::sum); }

    public Map<String, Grade> prey() { return Collections.unmodifiableMap(prey); }
    public void hunted(String id, Grade grade) { prey.merge(id, grade, (a, b) -> a.atLeast(b) ? a : b); }

    public int clan() { return clan; }
    public Pace pace() { return pace; }

    /** True si ha cambiado algo de lo que solo sabe el servidor. */
    public boolean note(int clan, Pace pace) {
        boolean changed = this.clan != clan || this.pace != pace;
        this.clan = clan;
        this.pace = pace;
        return changed;
    }

    /** Lo de una vida nueva: nada, salvo que las pruebas siguen siendo cosa suya. */
    public CompoundTag nextLife() {
        StarState next = new StarState();
        next.enrolled = enrolled;
        next.pace = pace;
        return next.save();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag(), uses = new CompoundTag(), hunted = new CompoundTag();
        tag.putBoolean("enrolled", enrolled);
        int bits = 0;
        for (HunterRank star : passed) bits |= 1 << star.ordinal();
        tag.putInt("passed", bits);
        practice.forEach(uses::putInt);
        tag.put("practice", uses);
        prey.forEach((id, grade) -> hunted.putByte(id, (byte) grade.ordinal()));
        tag.put("prey", hunted);
        tag.putInt("clan", clan);
        tag.putInt("pace", pace.ordinal());
        return tag;
    }

    public void load(CompoundTag tag) {
        enrolled = tag.getBoolean("enrolled");
        passed.clear();
        for (HunterRank star : HunterRank.values()) if ((tag.getInt("passed") >> star.ordinal() & 1) == 1) passed.add(star);
        practice.clear();
        CompoundTag uses = tag.getCompound("practice");
        for (String id : uses.getAllKeys()) practice.put(id, uses.getInt(id));
        prey.clear();
        CompoundTag hunted = tag.getCompound("prey");
        for (String id : hunted.getAllKeys()) {
            Grade grade = Grade.of(hunted.getByte(id));
            if (grade != null) prey.put(id, grade);
        }
        clan = tag.getInt("clan");
        pace = tag.contains("pace") ? Pace.of(tag.getInt("pace")) : Pace.NORMAL;
    }

    public void copyFrom(StarState other) { load(other.save()); }
}
