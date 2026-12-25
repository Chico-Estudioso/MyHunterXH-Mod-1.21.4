package com.myhunterxh.mentor;

import net.minecraft.nbt.CompoundTag;

import java.util.EnumMap;
import java.util.Map;

/** Lo que un jugador lleva hecho con cada instructor, y qué le queda por hoy. Las reglas están en {@link Bonds}. */
public final class BondState {

    /** Lo que se puede hacer una vez al día con cada uno. */
    public enum Daily { LESSON, DUEL, GIFT }

    private static final class Entry {
        int lessons;
        final long[] days = {-1, -1, -1};
    }

    private final Map<Teacher, Entry> entries = new EnumMap<>(Teacher.class);
    private long lessonDay = -1;
    private int lessonsToday;
    private long duelDay = -1;

    private Entry of(Teacher t) { return entries.computeIfAbsent(t, k -> new Entry()); }

    /** Lecciones superadas con él. */
    public int lessons(Teacher t) { return entries.containsKey(t) ? entries.get(t).lessons : 0; }
    public void addLesson(Teacher t) { of(t).lessons++; }

    public boolean done(Teacher t, Daily what, long day) { return entries.containsKey(t) && entries.get(t).days[what.ordinal()] == day; }
    public void mark(Teacher t, Daily what, long day) { of(t).days[what.ordinal()] = day; }

    /** Apunta otra lección de hoy y dice cuántas van, con cualquiera. */
    public int countLesson(long day) {
        if (lessonDay != day) lessonsToday = 0;
        lessonDay = day;
        return ++lessonsToday;
    }

    /** True la primera vez que se le pregunta cada día: el primer duelo ganado trae premio. */
    public boolean firstWin(long day) {
        if (duelDay == day) return false;
        duelDay = day;
        return true;
    }

    public CompoundTag save() {
        CompoundTag out = new CompoundTag();
        entries.forEach((t, e) -> {
            CompoundTag one = new CompoundTag();
            one.putInt("lessons", e.lessons);
            one.putLongArray("days", e.days);
            out.put(t.id, one);
        });
        out.putLong("lessonDay", lessonDay);
        out.putInt("lessonsToday", lessonsToday);
        out.putLong("duelDay", duelDay);
        return out;
    }

    public void load(CompoundTag tag) {
        entries.clear();
        for (Teacher t : Teacher.values()) {
            if (!tag.contains(t.id)) continue;
            CompoundTag one = tag.getCompound(t.id);
            Entry e = of(t);
            e.lessons = one.getInt("lessons");
            long[] days = one.getLongArray("days");
            System.arraycopy(days, 0, e.days, 0, Math.min(days.length, e.days.length));
        }
        lessonDay = tag.contains("lessonDay") ? tag.getLong("lessonDay") : -1;
        lessonsToday = tag.getInt("lessonsToday");
        duelDay = tag.contains("duelDay") ? tag.getLong("duelDay") : -1;
    }
}
