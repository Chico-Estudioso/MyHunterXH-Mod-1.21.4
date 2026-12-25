package com.myhunterxh.company;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Una línea del libro del clan. Los datos que empiezan por {@code @} son claves de {@code lang}.
 *
 * @param tone 1 buena noticia, 0 ni fu ni fa, -1 mala
 */
public record Report(long day, int tone, String key, List<String> args) {

    public Component text() {
        return Component.translatable("clan.myhunterxh.report." + key,
                args.stream().map(a -> a.startsWith("@") ? (Object) Component.translatable(a.substring(1)) : a).toArray());
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("day", day);
        tag.putInt("tone", tone);
        tag.putString("key", key);
        ListTag list = new ListTag();
        args.forEach(a -> list.add(StringTag.valueOf(a)));
        tag.put("args", list);
        return tag;
    }

    static Report load(CompoundTag tag) {
        return new Report(tag.getLong("day"), tag.getInt("tone"), tag.getString("key"),
                tag.getList("args", Tag.TAG_STRING).stream().map(Tag::getAsString).toList());
    }
}
