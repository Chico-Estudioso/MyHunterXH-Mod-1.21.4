package com.myhunterxh.prestige;

import com.myhunterxh.hunt.Grade;
import com.myhunterxh.nen.innate.InnateState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Lo que un jugador ha ganado renaciendo: lo que ha ofrecido, su Equipo del Cazador y lo que guarda dentro. Se queda al renacer. */
public final class PrestigeState {

    public static final int BEACONS = 3, LOADOUTS = 3, POUCH = 27;

    /** Un sitio guardado en la Baliza de eco. */
    public record Beacon(ResourceLocation dimension, BlockPos pos, float yaw) {}

    private final Set<String> offered = new LinkedHashSet<>();
    private final Set<PrestigeTool> tools = EnumSet.noneOf(PrestigeTool.class);
    private final Set<PrestigeTool> off = EnumSet.noneOf(PrestigeTool.class);
    private final Beacon[] beacons = new Beacon[BEACONS];
    private final List<List<String>> loadouts = new ArrayList<>();
    private int loadout;
    /** El Zurrón de ecos. Se abre como un cofre. */
    private final SimpleContainer pouch = new SimpleContainer(POUCH) {
        @Override
        public void setChanged() {
            super.setChanged();
            dirty = true;
        }
    };
    /** De cuántos renaceres se le ha entregado ya lo que dejan. */
    private int gifts;
    /** Lo que lleva puesto del espejo. Los títulos y las auras van con los del Sin Nombre. */
    private final Set<Keepsake> worn = EnumSet.noneOf(Keepsake.class);
    /** Lo que llevaba al morir, guardado por el Sello del alba hasta que reaparece. */
    private ListTag buried = new ListTag();
    private int buriedLevels;
    private float buriedProgress;
    /** Hay que volver a mandárselo al cliente. */
    private boolean dirty;

    public PrestigeState() {
        for (int i = 0; i < LOADOUTS; i++) loadouts.add(List.of());
    }

    // ── La ofrenda ──────────────────────────────────────────

    /** La letra que hay que ofrecer para volver a renacer, o null si no toca: la primera vez y la tercera son de la historia, y la quinta es la última. */
    public static Grade asked(int rebirths) {
        return switch (rebirths) {
            case 1 -> Grade.A;
            case 3 -> Grade.S;
            case 4 -> Grade.SS;
            default -> null;
        };
    }

    public static Grade asked(InnateState innate) { return innate.mustChoose() ? null : asked(innate.rebirths()); }

    public boolean hasOffered(String prey) { return offered.contains(prey); }
    public void offer(String prey) { offered.add(prey); }

    // ── El equipo ─────────────────────────────────────────

    public boolean owns(PrestigeTool tool) { return tools.contains(tool); }

    /** Lo tiene y no lo ha apagado. */
    public boolean uses(PrestigeTool tool) { return tools.contains(tool) && !off.contains(tool); }

    public void add(PrestigeTool tool) {
        tools.add(tool);
        dirty = true;
    }

    public void flip(PrestigeTool tool) {
        if (!tool.canSwitch || !owns(tool)) return;
        if (!off.remove(tool)) off.add(tool);
        dirty = true;
    }

    public SimpleContainer pouch() { return pouch; }

    public Beacon beacon(int i) { return i >= 0 && i < BEACONS ? beacons[i] : null; }

    public void setBeacon(int i, Beacon beacon) {
        beacons[i] = beacon;
        dirty = true;
    }

    // ── El espejo ───────────────────────────────────────────

    public int gifts() { return gifts; }
    public void setGifts(int rebirths) {
        gifts = rebirths;
        dirty = true;
    }

    public boolean wears(Keepsake k) { return worn.contains(k); }

    public void wear(Keepsake k, boolean on) {
        if (k.slot != Keepsake.Slot.OTHER) worn.removeIf(w -> w.slot == k.slot);
        if (on) worn.add(k);
        else worn.remove(k);
        dirty = true;
    }

    /** Lo que lleva en ese sitio, o null. */
    public Keepsake worn(Keepsake.Slot slot) {
        for (Keepsake k : worn) if (k.slot == slot) return k;
        return null;
    }

    /** De otro jugador, lo que se ve. */
    public void show(Keepsake.Slot slot, Keepsake k) {
        worn.removeIf(w -> w.slot == slot);
        if (k != null) worn.add(k);
    }

    // ── Memoria de combate ─────────────────────────────────────

    public int loadout() { return loadout; }

    public List<String> loadout(int i) { return loadouts.get(i); }

    /** Guarda la barra de ahora en su hueco y devuelve la del hueco {@code to}. */
    public List<String> swap(List<String> now, int to) {
        loadouts.set(loadout, List.copyOf(now));
        loadout = Math.floorMod(to, LOADOUTS);
        dirty = true;
        return loadouts.get(loadout);
    }

    // ── Sello del alba ────────────────────────────────────────

    public boolean hasBuried() { return !buried.isEmpty() || buriedLevels > 0 || buriedProgress > 0; }

    public void bury(ListTag items, int levels, float progress) {
        buried = items;
        buriedLevels = levels;
        buriedProgress = progress;
    }

    public ListTag buried() { return buried; }
    public int buriedLevels() { return buriedLevels; }
    public float buriedProgress() { return buriedProgress; }

    public void forgetBuried() { bury(new ListTag(), 0, 0); }

    public void copyFrom(PrestigeState other) {
        offered.clear();
        offered.addAll(other.offered);
        tools.clear();
        tools.addAll(other.tools);
        off.clear();
        off.addAll(other.off);
        System.arraycopy(other.beacons, 0, beacons, 0, BEACONS);
        for (int i = 0; i < LOADOUTS; i++) loadouts.set(i, List.copyOf(other.loadouts.get(i)));
        loadout = other.loadout;
        gifts = other.gifts;
        worn.clear();
        worn.addAll(other.worn);
        for (int i = 0; i < POUCH; i++) pouch.getItems().set(i, other.pouch.getItem(i).copy());
        bury(other.buried.copy(), other.buriedLevels, other.buriedProgress);
        dirty = true;
    }

    // ── Guardar ─────────────────────────────────────────

    public boolean takeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    /** Lo que necesita saber su pantalla: del zurrón, solo las piezas y minerales, que son lo que se cuenta al fabricar. */
    public CompoundTag view(HolderLookup.Provider registries) {
        NonNullList<ItemStack> parts = NonNullList.withSize(POUCH, ItemStack.EMPTY);
        for (int i = 0; i < POUCH; i++) if (Pouch.collects(pouch.getItem(i))) parts.set(i, pouch.getItem(i));
        return write(parts, false, registries);
    }

    public CompoundTag save(HolderLookup.Provider registries) { return write(pouch.getItems(), true, registries); }

    private CompoundTag write(NonNullList<ItemStack> inPouch, boolean all, HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag given = new ListTag();
        for (String id : offered) given.add(StringTag.valueOf(id));
        tag.put("offered", given);
        tag.put("tools", names(tools));
        tag.put("off", names(off));
        for (int i = 0; i < BEACONS; i++) {
            if (beacons[i] == null) continue;
            CompoundTag one = new CompoundTag();
            one.putString("dim", beacons[i].dimension().toString());
            one.putLong("pos", beacons[i].pos().asLong());
            one.putFloat("yaw", beacons[i].yaw());
            tag.put("beacon" + i, one);
        }
        for (int i = 0; i < LOADOUTS; i++) {
            ListTag ids = new ListTag();
            for (String id : loadouts.get(i)) ids.add(StringTag.valueOf(id));
            tag.put("loadout" + i, ids);
        }
        tag.putInt("loadout", loadout);
        tag.putInt("gifts", gifts);
        ListTag on = new ListTag();
        for (Keepsake k : worn) on.add(StringTag.valueOf(k.id));
        tag.put("worn", on);
        CompoundTag inside = new CompoundTag();
        if (inPouch.stream().anyMatch(s -> !s.isEmpty())) ContainerHelper.saveAllItems(inside, inPouch, registries);
        tag.put("pouch", inside);
        if (all && hasBuried()) {
            tag.put("buried", buried.copy());
            tag.putInt("buriedLevels", buriedLevels);
            tag.putFloat("buriedProgress", buriedProgress);
        }
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        offered.clear();
        for (Tag t : tag.getList("offered", Tag.TAG_STRING)) offered.add(t.getAsString());
        read(tag, "tools", tools);
        read(tag, "off", off);
        for (int i = 0; i < BEACONS; i++) {
            CompoundTag one = tag.getCompound("beacon" + i);
            ResourceLocation dim = ResourceLocation.tryParse(one.getString("dim"));
            beacons[i] = one.isEmpty() || dim == null ? null : new Beacon(dim, BlockPos.of(one.getLong("pos")), one.getFloat("yaw"));
        }
        for (int i = 0; i < LOADOUTS; i++) {
            List<String> ids = new ArrayList<>();
            for (Tag t : tag.getList("loadout" + i, Tag.TAG_STRING)) ids.add(t.getAsString());
            loadouts.set(i, ids);
        }
        loadout = Math.floorMod(tag.getInt("loadout"), LOADOUTS);
        gifts = tag.getInt("gifts");
        worn.clear();
        for (Tag t : tag.getList("worn", Tag.TAG_STRING)) {
            Keepsake k = Keepsake.byId(t.getAsString());
            if (k != null) worn.add(k);
        }
        for (int i = 0; i < POUCH; i++) pouch.getItems().set(i, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag.getCompound("pouch"), pouch.getItems(), registries);
        bury(tag.getList("buried", Tag.TAG_COMPOUND), tag.getInt("buriedLevels"), tag.getFloat("buriedProgress"));
        dirty = false;
    }

    private static ListTag names(Set<PrestigeTool> set) {
        ListTag list = new ListTag();
        for (PrestigeTool t : set) list.add(StringTag.valueOf(t.id));
        return list;
    }

    private static void read(CompoundTag tag, String key, Set<PrestigeTool> into) {
        into.clear();
        for (Tag t : tag.getList(key, Tag.TAG_STRING)) {
            PrestigeTool tool = PrestigeTool.byId(t.getAsString());
            if (tool != null) into.add(tool);
        }
    }
}
