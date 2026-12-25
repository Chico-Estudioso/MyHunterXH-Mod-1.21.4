package com.myhunterxh.expedition;

import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.island.IslandShape;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.BitSet;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Set;

/** Lo que un jugador lleva hecho del Continente: el tercer acto y el cuarto. Se queda al renacer. Las reglas están en {@link Districts}. */
public final class ExpeditionState {

    /** El mapa se descubre por casillas de este lado, en bloques. */
    public static final int CELL = 256;
    /** Casillas por lado: cubren todo el Continente. */
    public static final int GRID = 78;

    /** Escenas que ya ha visto. */
    public static final int SEEN_THREAT = 1, SEEN_GATE = 2, SEEN_AIR = 4, SEEN_BREATHS = 8, SEEN_PRESSURE = 16, SEEN_FAREWELL = 32, SEEN_VOW = 64,
            SEEN_WALL = 128, SEEN_NAME = 256, SEEN_NOBODY = 512,
            SEEN_COUNT = 1024, SEEN_KNOCK = 2048; // Las tres puertas: 2048, 4096 y 8192.

    /** Ha comido el fruto: respira en el Continente. */
    private boolean lungs;
    /** El Primero le ha abierto las Puertas. */
    private boolean open;
    /** En esta vuelta las mafias buscan la semilla. */
    private boolean seedArc;
    /** Ya encontró la semilla en alguna vuelta. */
    private boolean seedFound;
    /** Última vuelta en la que la historia volvió a empezar. */
    private int lap;
    private final Set<String> seals = new LinkedHashSet<>();
    private final Set<String> beacons = new LinkedHashSet<>();
    private final EnumSet<Realm> breaths = EnumSet.noneOf(Realm.class);
    /** Puertas de la Segunda Muralla a las que ha llamado y le han abierto, por el distrito al que dan. */
    private final EnumSet<Realm> doors = EnumSet.noneOf(Realm.class);
    private Tally tally = Tally.NONE;
    private BitSet seen = new BitSet(GRID * GRID);
    private int scenes;
    private Vow vow = Vow.NONE;
    /** Ha venido con {@code /hxh continente}: pasa por todas partes y respira. No se guarda. */
    private boolean guest;
    /** Hay que volver a mandárselo al cliente. */
    private boolean dirty;

    public boolean hasLungs() { return lungs; }
    public void setLungs(boolean value) { lungs = value; dirty = true; }

    public boolean isGuest() { return guest; }
    public void setGuest(boolean value) { dirty |= guest != value; guest = value; }

    /** ¿Le sirve el aire del Continente? */
    public boolean canBreathe() { return lungs || guest; }

    public boolean isOpen() { return open; }
    public void setOpen(boolean value) { open = value; dirty = true; }

    public boolean isSeedArc() { return seedArc; }
    public boolean isSeedFound() { return seedFound; }
    public void setSeedFound(boolean value) { seedFound = value; dirty = true; }

    public int lap() { return lap; }

    /** Empieza otra vuelta. Desde el segundo renacer, y hasta que aparezca, las mafias buscan la semilla. */
    public void beginLap(int rebirths) {
        lap = rebirths;
        seedArc = rebirths >= Districts.ACT_THREE && !seedFound;
        dirty = true;
    }

    public Vow vow() { return vow; }

    public void setVow(Vow value) {
        vow = value;
        dirty = true;
    }

    public boolean hasSeal(ContinentSite site) { return seals.contains(site.id); }
    public void light(ContinentSite site) {
        (site.kind == ContinentSite.Kind.SEAL || site.kind == ContinentSite.Kind.MEMORY ? seals : beacons).add(site.id);
        dirty = true;
    }

    /** Como si no se hubiera encendido ninguno de los de ese distrito. Para probar. */
    public void forgetSeals(Realm realm) {
        Districts.seals(realm).forEach(site -> seals.remove(site.id));
        dirty = true;
    }

    public boolean hasDoor(Realm realm) { return doors.contains(realm); }
    public void openDoor(Realm realm) {
        doors.add(realm);
        dirty = true;
    }

    public Tally tally() { return tally; }
    public void setTally(Tally value) {
        tally = value;
        dirty = true;
    }

    public boolean hasBeacon(ContinentSite site) { return beacons.contains(site.id); }
    public int beacons() { return beacons.size(); }

    /** El último faro que encendió, o null. */
    public ContinentSite lastBeacon() {
        ContinentSite last = null;
        for (String id : beacons) last = ContinentSite.byId(id);
        return last;
    }

    /** Los faros encendidos, en el orden en que se encendieron. */
    public java.util.List<ContinentSite> litBeacons() { return beacons.stream().map(ContinentSite::byId).toList(); }

    public boolean hasBreath(Realm realm) { return breaths.contains(realm); }
    /** Los que pide el Primero: los de dentro. */
    public int breaths() { return count(Realm.Belt.INNER); }
    public int outerBreaths() { return count(Realm.Belt.OUTER); }

    private int count(Realm.Belt belt) { return (int) breaths.stream().filter(r -> r.belt == belt).count(); }

    public void addBreath(Realm realm) { breaths.add(realm); dirty = true; }

    public boolean hasSeen(int scene) { return (scenes & scene) != 0; }
    public void see(int scene) { scenes |= scene; }

    /** Casilla de un punto, o -1 si cae fuera del mapa. */
    public static int cell(double x, double z) {
        int col = (int) Math.floor((x - IslandShape.CENTER_X) / CELL) + GRID / 2, row = (int) Math.floor((z - IslandShape.CENTER_Z) / CELL) + GRID / 2;
        return col < 0 || row < 0 || col >= GRID || row >= GRID ? -1 : row * GRID + col;
    }

    public boolean isExplored(int cell) { return cell >= 0 && seen.get(cell); }

    /** Cuántas casillas lleva descubiertas. */
    public int explored() { return seen.cardinality(); }

    /** Cuánto se conoce de un punto, de 0 a 1: se suaviza entre casillas vecinas. */
    public double known(double x, double z) {
        if (IslandShape.isNear(x, z)) return 1;
        double col = (x - IslandShape.CENTER_X) / CELL + GRID / 2.0 - 0.5, row = (z - IslandShape.CENTER_Z) / CELL + GRID / 2.0 - 0.5;
        int c = (int) Math.floor(col), r = (int) Math.floor(row);
        double tc = col - c, tr = row - r;
        return (one(c, r) * (1 - tc) + one(c + 1, r) * tc) * (1 - tr) + (one(c, r + 1) * (1 - tc) + one(c + 1, r + 1) * tc) * tr;
    }

    private int one(int col, int row) { return col >= 0 && row >= 0 && col < GRID && row < GRID && seen.get(row * GRID + col) ? 1 : 0; }

    /** Descubre lo que se ve desde un punto. True si había algo nuevo. */
    public boolean explore(double x, double z, int reach) {
        boolean fresh = false;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int cell = cell(x + dx * CELL, z + dz * CELL);
                if (cell < 0 || dx * dx + dz * dz > reach * reach + 1 || seen.get(cell)) continue;
                seen.set(cell);
                fresh = true;
            }
        }
        dirty |= fresh;
        return fresh;
    }

    public void markDirty() { dirty = true; }

    public boolean takeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    // ── Guardar ───────────────────────────────────────────────────────────────

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("lungs", lungs);
        tag.putBoolean("open", open);
        tag.putBoolean("seedArc", seedArc);
        tag.putBoolean("seedFound", seedFound);
        tag.putInt("lap", lap);
        tag.putInt("scenes", scenes);
        tag.putString("vow", vow.name());
        tag.put("seals", strings(seals));
        tag.put("beacons", strings(beacons));
        tag.put("breaths", strings(breaths.stream().map(r -> r.id).toList()));
        tag.put("doors", strings(doors.stream().map(r -> r.id).toList()));
        tag.putString("tally", tally.name());
        tag.putByteArray("seen", seen.toByteArray());
        return tag;
    }

    /** Lo que necesita el cliente. */
    public CompoundTag view() {
        CompoundTag tag = save();
        tag.putBoolean("guest", guest);
        return tag;
    }

    public void load(CompoundTag tag) {
        guest = tag.getBoolean("guest");
        lungs = tag.getBoolean("lungs");
        open = tag.getBoolean("open");
        seedArc = tag.getBoolean("seedArc");
        seedFound = tag.getBoolean("seedFound");
        lap = Math.max(0, tag.getInt("lap"));
        scenes = tag.getInt("scenes");
        vow = Vow.byName(tag.getString("vow"));
        seals.clear();
        beacons.clear();
        tally = Tally.byName(tag.getString("tally"));
        // Un lugar que ya no existiera no cuenta.
        for (Tag t : tag.getList("seals", Tag.TAG_STRING)) if (ContinentSite.byId(t.getAsString()) != null) seals.add(t.getAsString());
        for (Tag t : tag.getList("beacons", Tag.TAG_STRING)) if (ContinentSite.byId(t.getAsString()) != null) beacons.add(t.getAsString());
        realms(tag, "breaths", breaths);
        realms(tag, "doors", doors);
        seen = BitSet.valueOf(tag.getByteArray("seen"));
    }

    private static void realms(CompoundTag tag, String key, Set<Realm> into) {
        into.clear();
        for (Tag t : tag.getList(key, Tag.TAG_STRING)) {
            Realm realm = Realm.byId(t.getAsString());
            if (realm != null) into.add(realm);
        }
    }

    public void copyFrom(ExpeditionState other) {
        load(other.view());
        dirty = true;
    }

    private static ListTag strings(Iterable<String> all) {
        ListTag list = new ListTag();
        for (String each : all) list.add(StringTag.valueOf(each));
        return list;
    }
}
