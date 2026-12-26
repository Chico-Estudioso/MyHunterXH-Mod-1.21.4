package com.myhunterxh.party;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Un grupo: quiénes van juntos, en el orden en que entraron. Lo lleva quien más tiempo lleva. */
public final class Party {

    /** El nombre se guarda para poder enseñar a quien no está conectado. */
    private final Map<UUID, String> members = new LinkedHashMap<>();

    void add(UUID id, String name) { members.put(id, name); }
    void remove(UUID id) { members.remove(id); }
    void rename(UUID id, String name) { members.computeIfPresent(id, (k, old) -> name); }

    public int size() { return members.size(); }
    public boolean has(UUID id) { return members.containsKey(id); }
    public List<UUID> ids() { return List.copyOf(members.keySet()); }
    public String name(UUID id) { return members.getOrDefault(id, "?"); }
    public boolean leads(UUID id) { return !members.isEmpty() && members.keySet().iterator().next().equals(id); }

    UUID byName(String name) {
        for (var e : members.entrySet()) if (e.getValue().equalsIgnoreCase(name)) return e.getKey();
        return null;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        members.forEach((id, name) -> {
            CompoundTag m = new CompoundTag();
            m.putUUID("id", id);
            m.putString("name", name);
            list.add(m);
        });
        tag.put("members", list);
        return tag;
    }

    static Party load(CompoundTag tag) {
        Party party = new Party();
        for (Tag t : tag.getList("members", Tag.TAG_COMPOUND)) {
            CompoundTag m = (CompoundTag) t;
            if (m.hasUUID("id")) party.add(m.getUUID("id"), m.getString("name"));
        }
        return party;
    }
}
