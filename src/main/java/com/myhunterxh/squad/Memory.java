package com.myhunterxh.squad;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.HashSet;

/** Lo que ha pasado en un sitio grande desde que llegaron los de ahora. A los pocos días vienen otros y se empieza de nuevo. */
final class Memory {

    final long turn;
    final Faction holder;
    /** Los que han caído, por su puesto. */
    final Set<Integer> down = new TreeSet<>();
    /** Con quién están a malas, quién ha pagado y a quién han invitado ya. */
    final Set<UUID> foes = new HashSet<>(), paid = new HashSet<>(), gifted = new HashSet<>();
    boolean taken, shown, won;
    /** Lo que valía el botín al llegar. Negativo: aún no se sabe. */
    double worth = -1;

    Memory(long turn, Faction holder) {
        this.turn = turn;
        this.holder = holder;
    }

    /** Si no ha pasado nada, no hace falta apuntarlo. */
    boolean isBlank() { return down.isEmpty() && foes.isEmpty() && paid.isEmpty() && gifted.isEmpty() && !taken && !shown && !won; }

    static @Nullable Memory load(CompoundTag tag) {
        Faction holder = Faction.byId(tag.getString("holder"));
        if (holder == null) return null;
        Memory m = new Memory(tag.getLong("turn"), holder);
        for (int i : tag.getIntArray("down")) m.down.add(i);
        read(tag, "foes", m.foes);
        read(tag, "paid", m.paid);
        read(tag, "gifted", m.gifted);
        m.taken = tag.getBoolean("taken");
        m.shown = tag.getBoolean("shown");
        m.won = tag.getBoolean("won");
        m.worth = tag.getDouble("worth");
        return m;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("holder", holder.id());
        tag.putLong("turn", turn);
        tag.putIntArray("down", down.stream().toList());
        tag.put("foes", write(foes));
        tag.put("paid", write(paid));
        tag.put("gifted", write(gifted));
        tag.putBoolean("taken", taken);
        tag.putBoolean("shown", shown);
        tag.putBoolean("won", won);
        tag.putDouble("worth", worth);
        return tag;
    }

    private static void read(CompoundTag tag, String key, Collection<UUID> into) { for (Tag t : tag.getList(key, Tag.TAG_INT_ARRAY)) into.add(NbtUtils.loadUUID(t)); }

    private static ListTag write(Collection<UUID> all) {
        ListTag out = new ListTag();
        for (UUID id : all) out.add(NbtUtils.createUUID(id));
        return out;
    }
}
