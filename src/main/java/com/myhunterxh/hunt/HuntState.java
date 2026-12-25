package com.myhunterxh.hunt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** El cuaderno de caza de un jugador: lo mejor que ha sacado de cada especie y los instintos que lleva. Se queda al renacer. */
public final class HuntState {

    private final Map<String, EnumMap<PartKind, Grade>> best = new TreeMap<>();
    private final List<Instinct> worn = new ArrayList<>();
    /** Lo que ha aprendido de Mauro, y lo que lleva hecho de lo que pide cada truco. */
    private final EnumSet<Trick> tricks = EnumSet.noneOf(Trick.class);
    private final EnumMap<Trick.Feat, Integer> feats = new EnumMap<>(Trick.Feat.class);
    /** Piezas que ha vendido hoy en el pabellón, y qué día era para el clan. */
    private int sold;
    private long soldDay = -1;
    /** Aura máxima extra que da la armadura puesta. No se guarda: se mira cada medio segundo. */
    private double gearAura;

    /** Lo mejor que ha sacado de esa parte, o null si nada. */
    public Grade best(String prey, PartKind part) {
        EnumMap<PartKind, Grade> of = best.get(prey);
        return of == null ? null : of.get(part);
    }

    public boolean knows(String prey) { return best.containsKey(prey); }

    /** La mejor pieza que ha sacado de esa especie, de la parte que sea, o null. */
    public Grade bestOf(Prey prey) {
        EnumMap<PartKind, Grade> of = best.get(prey.id());
        return of == null ? null : of.values().stream().max(Comparator.naturalOrder()).orElse(null);
    }

    // ── Los trucos de Mauro ─────────────────────────────────

    public Set<Trick> tricks() { return Collections.unmodifiableSet(tricks); }
    public boolean knows(Trick t) { return tricks.contains(t); }
    public void learn(Trick t) { tricks.add(t); }

    public int feat(Trick.Feat f) { return f == Trick.Feat.SPECIES ? best.size() : feats.getOrDefault(f, 0); }
    public void did(Trick.Feat f) { feats.merge(f, 1, Integer::sum); }

    /** Cuántas piezas ha vendido ya ese día. */
    public int sold(long day) { return day == soldDay ? sold : 0; }
    public void sell(long day, int count) {
        sold = sold(day) + count;
        soldDay = day;
    }

    /** Apunta una pieza. True si es la mejor que ha sacado de esa parte. */
    public boolean record(String prey, PartKind part, Grade grade) {
        Grade was = best(prey, part);
        if (was != null && was.atLeast(grade)) return false;
        best.computeIfAbsent(prey, k -> new EnumMap<>(PartKind.class)).put(part, grade);
        return true;
    }

    public boolean isDone(Prey prey, PartKind part) {
        Grade g = best(prey.id(), part);
        return g != null && g.atLeast(prey.goal());
    }

    /** Ha sacado bien todas sus partes. */
    public boolean isStudied(Prey prey) {
        for (PartKind part : prey.parts()) if (!isDone(prey, part)) return false;
        return true;
    }

    public int studied(boolean big) {
        int n = 0;
        for (String id : best.keySet()) {
            Prey prey = PreyBook.byId(id);
            if (prey != null && prey.big() == big && isStudied(prey)) n++;
        }
        return n;
    }

    /** Premios ganados con los estudios: uno por cada presa grande y uno por cada {@code each} de las demás. */
    public int rewards(int each) { return studied(true) + studied(false) / Math.max(1, each); }

    // ── Instintos ───────────────────────────────────────────

    public List<Instinct> worn() { return List.copyOf(worn); }

    public boolean wears(Instinct i) { return worn.contains(i); }

    public boolean hasLearned(Instinct i) {
        for (String id : best.keySet()) {
            Prey prey = PreyBook.byId(id);
            if (prey != null && prey.instinct() == i) return isStudied(prey);
        }
        return false;
    }

    /** Cuántos se pueden llevar a la vez, según las veces que haya renacido. */
    public static int slots(int rebirths) { return rebirths >= 4 ? 3 : rebirths >= 2 ? 2 : 1; }

    /** Se lo pone o se lo quita. Si ya no caben más, suelta el que lleva más tiempo. */
    public void toggle(Instinct i, int slots) {
        if (worn.remove(i)) return;
        if (!hasLearned(i)) return;
        worn.add(i);
        while (worn.size() > slots) worn.removeFirst();
    }

    public double gearAura() { return gearAura; }
    public void setGearAura(double value) { gearAura = value; }

    // ── Guardar ────────────────────────────────────────────

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag(), studies = new CompoundTag();
        best.forEach((id, parts) -> {
            CompoundTag one = new CompoundTag();
            parts.forEach((part, grade) -> one.putByte(part.id, (byte) grade.ordinal()));
            studies.put(id, one);
        });
        tag.put("studies", studies);
        ListTag list = new ListTag();
        for (Instinct i : worn) list.add(StringTag.valueOf(i.id));
        tag.put("instincts", list);
        ListTag known = new ListTag();
        for (Trick t : tricks) known.add(StringTag.valueOf(t.id()));
        tag.put("tricks", known);
        CompoundTag done = new CompoundTag();
        feats.forEach((f, n) -> done.putInt(f.id(), n));
        tag.put("feats", done);
        tag.putInt("sold", sold);
        tag.putLong("soldDay", soldDay);
        return tag;
    }

    public void load(CompoundTag tag) {
        best.clear();
        worn.clear();
        CompoundTag studies = tag.getCompound("studies");
        for (String id : studies.getAllKeys()) {
            CompoundTag one = studies.getCompound(id);
            for (String key : one.getAllKeys()) {
                PartKind part = PartKind.byId(key);
                Grade grade = Grade.of(one.getByte(key));
                if (part != null && grade != null) record(id, part, grade);
            }
        }
        for (Tag t : tag.getList("instincts", Tag.TAG_STRING)) {
            Instinct i = Instinct.byId(t.getAsString());
            if (i != null && !worn.contains(i)) worn.add(i);
        }
        tricks.clear();
        for (Tag t : tag.getList("tricks", Tag.TAG_STRING)) {
            Trick known = Trick.byId(t.getAsString());
            if (known != null) tricks.add(known);
        }
        feats.clear();
        for (Trick.Feat f : Trick.Feat.values()) if (tag.getCompound("feats").contains(f.id())) feats.put(f, tag.getCompound("feats").getInt(f.id()));
        sold = tag.getInt("sold");
        soldDay = tag.contains("soldDay") ? tag.getLong("soldDay") : -1;
    }
}
