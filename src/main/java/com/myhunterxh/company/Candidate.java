package com.myhunterxh.company;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;

/** Alguien que ha oído hablar del clan y espera junto a la hoguera. Pide una o dos cosas; quien pide más, vale más. */
public final class Candidate {
    public final Member who;
    public final List<Topic> asks;

    private Candidate(Member who, List<Topic> asks) {
        this.who = who;
        this.asks = asks;
    }

    /** {@code easy}: que solo pida una cama. */
    static Candidate fresh(Clan clan, boolean easy, RandomSource random) {
        List<Topic> topics = new ArrayList<>();
        for (Topic t : Topic.values()) if (t != Topic.CASA && t.within(clan)) topics.add(t);
        Collections.shuffle(topics, new Random(random.nextLong()));
        int wants = easy ? 0 : Math.min(topics.size(), clan.level() >= 3 && random.nextBoolean() ? 2 : 1);
        List<Topic> asks = wants == 0 ? List.of(Topic.CASA) : topics.subList(0, wants).stream().sorted().toList();
        return new Candidate(Member.fresh(Names.free(clan, random), clan.level() + 3 * wants, random), asks);
    }

    /** Lo que pide y el clan aún no tiene. La cama va aparte: sin ella no hay nada que hablar. */
    public List<Topic> missing(Clan clan) { return asks.stream().filter(t -> t != Topic.CASA && !t.backedBy(clan)).toList(); }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put("who", who.save());
        tag.putString("asks", String.join(",", asks.stream().map(Topic::name).toList()));
        return tag;
    }

    static Candidate load(CompoundTag tag) {
        // Los de antes de poder verlo todo en la ficha guardaban dos gustos.
        String asks = tag.contains("asks", Tag.TAG_STRING) ? tag.getString("asks") : tag.getString("like1") + "," + tag.getString("like2");
        EnumSet<Topic> found = EnumSet.noneOf(Topic.class);
        for (String s : asks.split(",")) for (Topic t : Topic.values()) if (t.name().equals(s)) found.add(t);
        if (found.isEmpty()) found.add(Topic.CASA);
        return new Candidate(Member.load(tag.getCompound("who")), List.copyOf(found));
    }
}
