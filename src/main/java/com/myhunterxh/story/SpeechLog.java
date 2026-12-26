package com.myhunterxh.story;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Lo último que le han dicho a alguien, para volver a leerlo en el Teléfono. Va con el jugador. */
public final class SpeechLog {

    public static final int MOST = 60;

    /** @param text la línea entera en JSON, con el nombre delante: así cada uno la lee en su idioma */
    public record Entry(String name, int color, String face, Speaker.Kind kind, boolean call, String text) {}

    private final List<Entry> entries = new ArrayList<>();

    public List<Entry> entries() { return entries; }

    public void add(Speaker who, Component line, boolean call, HolderLookup.Provider registries) {
        String text = Component.Serializer.toJson(line, registries);
        entries.removeIf(e -> e.text.equals(text)); // lo que repite un aviso no llena la lista
        entries.add(new Entry(who.name(), who.color(), who.face(), who.kind(), call, text));
        while (entries.size() > MOST) entries.remove(0);
    }

    public CompoundTag save() {
        ListTag list = new ListTag();
        for (Entry e : entries) {
            CompoundTag tag = new CompoundTag();
            tag.putString("name", e.name);
            tag.putInt("color", e.color);
            tag.putString("face", e.face);
            tag.putInt("kind", e.kind.ordinal());
            tag.putBoolean("call", e.call);
            tag.putString("text", e.text);
            list.add(tag);
        }
        CompoundTag out = new CompoundTag();
        out.put("lines", list);
        return out;
    }

    public void load(CompoundTag from) {
        entries.clear();
        for (Tag each : from.getList("lines", Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) each;
            Speaker.Kind[] kinds = Speaker.Kind.values();
            entries.add(new Entry(tag.getString("name"), tag.getInt("color"), tag.getString("face"),
                    kinds[Math.floorMod(tag.getInt("kind"), kinds.length)], tag.getBoolean("call"), tag.getString("text")));
        }
    }

    public void copyFrom(SpeechLog other) {
        entries.clear();
        entries.addAll(other.entries);
    }
}
