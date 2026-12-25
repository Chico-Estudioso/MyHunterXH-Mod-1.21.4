package com.myhunterxh.company;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Un encargo del tablón, o alguien que se presenta a examen. Con gente dentro es que ya han salido. */
public final class Mission {

    public final int id;
    /** Null si es un examen. */
    public final Errand errand;
    /** La estrella a la que se presenta, si es un examen. */
    public final int star;
    public final List<UUID> team = new ArrayList<>();
    /** Segundo del reloj del clan en el que vuelven. */
    public long ends;
    /** Se han perdido una vez: ya no se pierden más. */
    boolean lost;

    Mission(int id, Errand errand, int star) {
        this.id = id;
        this.errand = errand;
        this.star = star;
    }

    public boolean isExam() { return errand == null; }

    public Component label() {
        return isExam() ? Component.translatable("clan.myhunterxh.exam", "★" + star) : errand.label();
    }

    public int seconds() { return isExam() ? Dojo.EXAM_SECONDS : errand.minutes * 60; }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", id);
        tag.putString("errand", errand == null ? "" : errand.id);
        tag.putInt("star", star);
        ListTag who = new ListTag();
        team.forEach(m -> who.add(NbtUtils.createUUID(m)));
        tag.put("team", who);
        tag.putLong("ends", ends);
        tag.putBoolean("lost", lost);
        return tag;
    }

    static Mission load(CompoundTag tag) {
        Mission m = new Mission(tag.getInt("id"), Errand.byId(tag.getString("errand")), tag.getInt("star"));
        for (Tag who : tag.getList("team", Tag.TAG_INT_ARRAY)) m.team.add(NbtUtils.loadUUID(who));
        m.ends = tag.getLong("ends");
        m.lost = tag.getBoolean("lost");
        return m;
    }
}
