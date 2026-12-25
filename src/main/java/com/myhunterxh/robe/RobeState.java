package com.myhunterxh.robe;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** El vestuario de un jugador: su única túnica, las pegatinas ganadas y lo que ha decidido no enseñar. */
public final class RobeState {

    /** Nadie lleva nada. No se toca. */
    public static final CompoundTag NO_UNIFORM = new CompoundTag();

    private boolean owned, worn;
    /** ¿Se la pone también la gente de su clan? */
    private boolean shared;
    /** Solo lo sabe el cliente, y de su propio jugador: si hay un clan al que vestir. */
    private boolean clan;
    private RobeDesign design = RobeDesign.BLANK;
    private RobeDesign cutFrom;
    private CompoundTag uniform = NO_UNIFORM;
    private final Set<Sticker> earned = EnumSet.noneOf(Sticker.class);
    private final Set<RobeExtra> hidden = EnumSet.noneOf(RobeExtra.class);
    private boolean dirty;

    public boolean isOwned() { return owned; }
    /** ¿La lleva puesta ahora? */
    public boolean isWorn() { return owned && worn; }
    public RobeDesign design() { return design; }
    public boolean isShared() { return shared; }
    public boolean hasClan() { return clan; }
    public Set<Sticker> earned() { return Collections.unmodifiableSet(earned); }
    public boolean hides(RobeExtra extra) { return hidden.contains(extra); }
    public Set<RobeExtra> hidden() { return Collections.unmodifiableSet(hidden); }

    /** La primera vez se queda para siempre en su hueco, y puesta. Falso si ya tenía una. */
    public boolean give() {
        if (owned) return false;
        owned = worn = dirty = true;
        return true;
    }

    public boolean earn(Sticker sticker) {
        if (!earned.add(sticker)) return false;
        return dirty = true;
    }

    public void wear(boolean on) {
        if (worn == on) return;
        worn = on;
        dirty = true;
    }

    public void share(boolean on) {
        if (shared == on) return;
        shared = on;
        dirty = true;
    }

    /** Lo que se pone la gente de su clan: la misma, sin las pegatinas, que son de quien las ha ganado. Vacío si no toca. */
    public CompoundTag uniform() {
        if (!owned || !shared) return NO_UNIFORM;
        if (cutFrom != design) {
            cutFrom = design;
            uniform = design.only(Set.of()).save();
        }
        return uniform;
    }

    public void hide(Collection<RobeExtra> what) {
        if (hidden.equals(Set.copyOf(what))) return;
        hidden.clear();
        hidden.addAll(what);
        dirty = true;
    }

    /** Guarda lo pintado, sin las pegatinas que no se haya ganado. */
    public void setDesign(RobeDesign next) {
        RobeDesign clean = next.only(earned);
        if (clean.equals(design)) return;
        design = clean;
        dirty = true;
    }

    public boolean takeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    // ── Guardar y mandar ──────────────────────────────────────────────────────

    /** Lo que ven los demás. Sin túnica puesta no hace falta mandar el dibujo. */
    public CompoundTag look() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("owned", owned);
        tag.putBoolean("worn", worn);
        if (isWorn()) tag.put("design", design.save());
        tag.put("hidden", names(hidden.stream().map(Enum::name).toList()));
        return tag;
    }

    public CompoundTag save() {
        CompoundTag tag = look();
        if (owned) tag.put("design", design.save());
        tag.putBoolean("shared", shared);
        tag.put("earned", names(earned.stream().map(Sticker::id).toList()));
        return tag;
    }

    public void load(CompoundTag tag) {
        owned = tag.getBoolean("owned");
        worn = tag.getBoolean("worn");
        shared = tag.getBoolean("shared");
        clan = tag.getBoolean("clan");
        RobeDesign next = tag.contains("design") ? RobeDesign.load(tag.getCompound("design")) : RobeDesign.BLANK;
        if (!next.equals(design)) design = next; // el mismo objeto si no ha cambiado: el cliente no la vuelve a coser
        earned.clear();
        for (Tag t : tag.getList("earned", Tag.TAG_STRING)) {
            Sticker s = Sticker.byId(t.getAsString());
            if (s != null) earned.add(s);
        }
        hidden.clear();
        for (Tag t : tag.getList("hidden", Tag.TAG_STRING)) {
            for (RobeExtra e : RobeExtra.values()) if (e.name().equals(t.getAsString())) hidden.add(e);
        }
    }

    public void copyFrom(RobeState other) { load(other.save()); }

    private static ListTag names(Collection<String> all) {
        ListTag list = new ListTag();
        for (String s : all) list.add(StringTag.valueOf(s));
        return list;
    }
}
