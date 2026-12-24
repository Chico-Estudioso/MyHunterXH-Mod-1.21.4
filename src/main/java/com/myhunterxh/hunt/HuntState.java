package com.myhunterxh.hunt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** El cuaderno de caza de un jugador: lo mejor que ha sacado de cada especie y los instintos que lleva. Se queda al renacer. */
public final class HuntState {

    private final Map<String, EnumMap<PartKind, Grade>> best = new TreeMap<>();
    private final List<Instinct> worn = new ArrayList<>();
    /** Aura máxima extra que da la armadura puesta. No se guarda: se mira cada medio segundo. */
    private double gearAura;

    /** Lo mejor que ha sacado de esa parte, o null si nada. */
    public Grade best(String prey, PartKind part) {
        EnumMap<PartKind, Grade> of = best.get(prey);
        return of == null ? null : of.get(part);
    }

    public boolean knows(String prey) { return best.containsKey(prey); }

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
    }
}
