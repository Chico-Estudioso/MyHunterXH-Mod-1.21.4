package com.myhunterxh.company;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Alguien que ha leído el tablón de la Sede y todavía no se ha decidido. */
public final class Candidate {

    public static final int CONVINCED = 100;

    public final Member who;
    public final List<Topic> likes;
    public final Topic dislike;
    /** Lo que ya se le ha contado y no hace falta repetir. */
    public final Set<Topic> told = EnumSet.noneOf(Topic.class);
    public int interest;
    /** Cuántas veces se ha hablado hoy, y el último día que sigue por aquí. */
    public int talks;
    public long until;

    private Candidate(Member who, List<Topic> likes, Topic dislike, long until) {
        this.who = who;
        this.likes = likes;
        this.dislike = dislike;
        this.until = until;
    }

    static Candidate fresh(Clan clan, RandomSource random) {
        List<Topic> topics = new ArrayList<>(List.of(Topic.values()));
        Collections.shuffle(topics, new Random(random.nextLong()));
        // Nadie viene a un clan a que no le den casa.
        Topic dislike = topics.get(2) == Topic.CASA ? topics.get(3) : topics.get(2);
        return new Candidate(Member.fresh(Names.free(clan, random), clan.level(), random), List.copyOf(topics.subList(0, 2)), dislike,
                clan.day() + Recruiting.STAY - 1);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put("who", who.save());
        tag.putString("like1", likes.get(0).name());
        tag.putString("like2", likes.get(1).name());
        tag.putString("dislike", dislike.name());
        ListTag heard = new ListTag();
        told.forEach(t -> heard.add(StringTag.valueOf(t.name())));
        tag.put("told", heard);
        tag.putInt("interest", interest);
        tag.putInt("talks", talks);
        tag.putLong("until", until);
        return tag;
    }

    static Candidate load(CompoundTag tag) {
        Candidate c = new Candidate(Member.load(tag.getCompound("who")), List.of(Topic.valueOf(tag.getString("like1")),
                Topic.valueOf(tag.getString("like2"))), Topic.valueOf(tag.getString("dislike")), tag.getLong("until"));
        for (Tag t : tag.getList("told", Tag.TAG_STRING)) c.told.add(Topic.valueOf(t.getAsString()));
        c.interest = tag.getInt("interest");
        c.talks = tag.getInt("talks");
        return c;
    }
}
