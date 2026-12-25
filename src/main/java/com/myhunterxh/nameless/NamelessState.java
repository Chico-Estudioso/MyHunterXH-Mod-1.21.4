package com.myhunterxh.nameless;

import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.nameless.NamelessShape;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lo que un jugador lleva hecho en el Sin Nombre. Se queda al renacer. */
public final class NamelessState {

    /** Cada cuántas honduras hay que cerrar una grieta para que cuenten las siguientes. */
    public static final int STAGE = 10;

    /** Una grieta cerrada: la Brújula puede volver a ella. */
    public record Anchor(long id, int x, int z, int floor, Realm realm) {
        public int depth() { return NamelessShape.depthAt(x, z); }
    }

    /** Tiene la Brújula sin Norte: puede entrar. */
    private boolean compass;
    private final Map<Long, Anchor> anchors = new LinkedHashMap<>();
    /** Hasta qué hondura le cuenta. */
    private int gate = STAGE;
    private int best;
    private int ash;
    /** Ecos vencidos sin caer. */
    private int streak;
    private final Set<String> owned = new LinkedHashSet<>();
    private String title = "", tint = "";
    /** Jefes vencidos en la Fila: su trofeo ya es suyo. */
    private final Set<String> trophies = new LinkedHashSet<>();
    private final Map<Row.Mode, Integer> records = new EnumMap<>(Row.Mode.class);
    private final Map<Row.Mode, Integer> medals = new EnumMap<>(Row.Mode.class);
    /** Dónde se quedó allí, y de dónde venía. */
    private CompoundTag spot = new CompoundTag(), home = new CompoundTag();
    /** Hay que volver a mandárselo al cliente. */
    private boolean dirty;

    public boolean hasCompass() { return compass; }
    public void giveCompass() { compass = true; dirty = true; }

    public boolean isClosed(long rift) { return anchors.containsKey(rift); }
    public Collection<Anchor> anchors() { return anchors.values(); }
    public Anchor anchor(long id) { return anchors.get(id); }

    /** Cierra una grieta. True si con eso empieza a contarle otro tramo de honduras. */
    public boolean close(NamelessShape.Rift r) {
        anchors.put(r.id(), new Anchor(r.id(), r.x(), r.z(), r.floor(), r.realm()));
        dirty = true;
        if (r.depth() < gate - STAGE) return false;
        gate += STAGE;
        return true;
    }

    public int gate() { return gate; }
    public int best() { return best; }

    /** Lo que cuenta de esa hondura. Apunta la marca. */
    public int reach(int depth) {
        int counts = Math.min(depth, gate);
        if (counts > best) {
            best = counts;
            dirty = true;
        }
        return counts;
    }

    public int ash() { return ash; }
    public void addAsh(int n) { ash = Math.max(0, ash + n); dirty = true; }

    public int streak() { return streak; }
    public void setStreak(int n) { streak = n; dirty = true; }

    public boolean owns(String id) { return owned.contains(id); }
    public boolean own(String id) { dirty = true; return owned.add(id); }

    public String title() { return title; }
    public void setTitle(String id) { title = id; dirty = true; }
    /** El color de aura que lleva puesto, o "" si es el suyo. */
    public String tint() { return tint; }
    public void setTint(String id) { tint = id; dirty = true; }

    public Set<String> trophies() { return trophies; }
    public boolean addTrophy(String boss) { dirty = true; return trophies.add(boss); }

    public int record(Row.Mode mode) { return records.getOrDefault(mode, 0); }
    public int medal(Row.Mode mode) { return medals.getOrDefault(mode, 0); }

    /** Apunta una marca de la Fila si es mejor: menos tiempo, o más jefes. True si lo es. */
    public boolean score(Row.Mode mode, int value, int medal) {
        medals.merge(mode, medal, Math::max);
        dirty = true;
        int had = record(mode);
        if (had != 0 && (mode == Row.Mode.ENDLESS ? value <= had : value >= had)) return false;
        records.put(mode, value);
        return true;
    }

    public CompoundTag spot() { return spot; }
    public void setSpot(CompoundTag at) { spot = at; }
    public CompoundTag home() { return home; }
    public void setHome(CompoundTag at) { home = at; }

    public void markDirty() { dirty = true; }

    public boolean takeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    // ── Guardar ───────────────────────────────────────────────────────────────

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("compass", compass);
        tag.putInt("gate", gate);
        tag.putInt("best", best);
        tag.putInt("ash", ash);
        tag.putInt("streak", streak);
        tag.putString("title", title);
        tag.putString("tint", tint);
        tag.put("owned", strings(owned));
        tag.put("trophies", strings(trophies));
        tag.put("spot", spot.copy());
        tag.put("home", home.copy());
        for (Row.Mode m : Row.Mode.values()) {
            tag.putInt("record_" + m.id, record(m));
            tag.putInt("medal_" + m.id, medal(m));
        }
        ListTag list = new ListTag();
        for (Anchor a : anchors.values()) {
            CompoundTag one = new CompoundTag();
            one.putLong("id", a.id);
            one.putInt("x", a.x);
            one.putInt("z", a.z);
            one.putInt("floor", a.floor);
            one.putString("realm", a.realm.id);
            list.add(one);
        }
        tag.put("anchors", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        compass = tag.getBoolean("compass");
        gate = Math.max(STAGE, tag.getInt("gate"));
        best = tag.getInt("best");
        ash = tag.getInt("ash");
        streak = tag.getInt("streak");
        title = tag.getString("title");
        tint = tag.getString("tint");
        read(tag, "owned", owned);
        read(tag, "trophies", trophies);
        spot = tag.getCompound("spot").copy();
        home = tag.getCompound("home").copy();
        records.clear();
        medals.clear();
        for (Row.Mode m : Row.Mode.values()) {
            if (tag.getInt("record_" + m.id) > 0) records.put(m, tag.getInt("record_" + m.id));
            if (tag.getInt("medal_" + m.id) > 0) medals.put(m, tag.getInt("medal_" + m.id));
        }
        anchors.clear();
        for (Tag t : tag.getList("anchors", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            Realm realm = Realm.byId(one.getString("realm"));
            if (realm != null) anchors.put(one.getLong("id"), new Anchor(one.getLong("id"), one.getInt("x"), one.getInt("z"), one.getInt("floor"), realm));
        }
    }

    public void copyFrom(NamelessState other) { load(other.save()); }

    private static ListTag strings(Collection<String> from) {
        ListTag list = new ListTag();
        List.copyOf(from).forEach(s -> list.add(StringTag.valueOf(s)));
        return list;
    }

    private static void read(CompoundTag tag, String key, Set<String> to) {
        to.clear();
        for (Tag t : tag.getList(key, Tag.TAG_STRING)) to.add(t.getAsString());
    }
}
