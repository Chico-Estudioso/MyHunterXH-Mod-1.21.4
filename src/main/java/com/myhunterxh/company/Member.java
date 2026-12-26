package com.myhunterxh.company;

import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.system.NenAssignment;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.UUID;

/** Alguien del clan. Los tiempos van en segundos del reloj del clan. */
public final class Member {

    /** Maestría máxima, y hasta dónde sube un alumno con cada una. */
    public static final int MASTERY = 5;
    private static final int[] CAPS = {0, 25, 45, 65, 85, 100};

    /** En {@link #away}: no está de encargo, va contigo. */
    public static final int ESCORT = -1;

    public final UUID id;
    public final String name;
    /** De aquí salen la cara, la forma de ser y nada más: lo demás está escrito. */
    public final long seed;
    public final Nature nature;
    public Job job = Job.NINGUNO;
    /** El oficio se lo has puesto tú: no se cambia solo. */
    public boolean chosen;
    /** Los seis atributos, en el orden del hexágono de la Tarjeta. */
    public final int[] attributes = new int[HunterAttribute.COUNT];
    /** -1 sin examen; de 0 a 5, sus estrellas. */
    public int stars = -1;
    /** Lo tiene desde siempre, pero no se sabe hasta que aprueba el primer examen. */
    public NenType type = NenType.ENHANCER;
    /** Lo que sabe enseñar de cada atributo, y las marcas que lleva para el siguiente nivel. */
    public final int[] mastery = new int[HunterAttribute.COUNT];
    public final int[] medals = new int[HunterAttribute.COUNT];
    /** Edificio donde trabaja y donde duerme, o -1. */
    public int workplace = -1, home = -1;
    /** Segundos de reposo que le quedan. */
    public int hurt;
    /** Encargo o examen en el que está, o 0. */
    public int away;
    /** Último día en que recibió clase tuya. */
    public long classDay = -1;
    public int days, missions;
    /** Lo que aprende yendo contigo: enemigos desde la última vez, el día en que fue y cuántas lleva ese día. */
    public int beaten, learnt;
    /** Le has pedido que espere donde está. */
    public boolean waits;
    public long learnDay = -1;

    public Member(UUID id, String name, long seed) {
        this.id = id;
        this.name = name;
        this.seed = seed;
        this.nature = Nature.of(seed);
    }

    /** Alguien nuevo: flojo en todo, con algo que se le da bien. Cuanto más nombre tiene el clan, mejor gente viene. */
    static Member fresh(String name, int clanLevel, RandomSource random) {
        Member m = new Member(new UUID(random.nextLong(), random.nextLong()), name, random.nextLong());
        for (int i = 0; i < m.attributes.length; i++) m.attributes[i] = 5 + random.nextInt(10) + clanLevel;
        m.grow(m.nature.gift, 10);
        m.grow((m.nature.gift + 3) % HunterAttribute.COUNT, m.nature.flaw);
        m.type = NenAssignment.roll(random);
        return m;
    }

    public boolean knowsType() { return stars >= 0; }
    public int get(HunterAttribute a) { return attributes[a.ordinal()]; }
    public void grow(int attribute, int by) { attributes[attribute] = Mth.clamp(attributes[attribute] + by, 1, 100); }

    public int power() {
        int sum = 0;
        for (int a : attributes) sum += a;
        return sum / attributes.length;
    }

    /** En el clan y en pie. */
    public boolean ready() { return away == 0 && hurt <= 0; }

    /** Hasta cuánto puede subir un atributo quien aprende con esa maestría. */
    public static int cap(int mastery) { return CAPS[Mth.clamp(mastery, 0, MASTERY)]; }

    /** Marcas que hacen falta para pasar de una maestría a la siguiente. */
    public static int medalsFor(int mastery) { return mastery + 1; }

    public Component rank() {
        return stars < 0 ? Component.translatable("clan.myhunterxh.unranked") : Component.literal("★" + stars);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putString("name", name);
        tag.putLong("seed", seed);
        tag.putString("job", job.id);
        tag.putBoolean("chosen", chosen);
        tag.putIntArray("attributes", attributes);
        tag.putInt("stars", stars);
        tag.putString("type", type.getSerialName());
        tag.putIntArray("mastery", mastery);
        tag.putIntArray("medals", medals);
        tag.putInt("workplace", workplace);
        tag.putInt("home", home);
        tag.putInt("hurt", hurt);
        tag.putInt("away", away);
        tag.putLong("classDay", classDay);
        tag.putInt("days", days);
        tag.putInt("missions", missions);
        tag.putInt("beaten", beaten);
        tag.putInt("learnt", learnt);
        tag.putBoolean("waits", waits);
        tag.putLong("learnDay", learnDay);
        return tag;
    }

    static Member load(CompoundTag tag) {
        Member m = new Member(tag.getUUID("id"), tag.getString("name"), tag.getLong("seed"));
        m.job = Job.byId(tag.getString("job"));
        m.chosen = tag.getBoolean("chosen");
        fill(m.attributes, tag.getIntArray("attributes"));
        m.stars = tag.getInt("stars");
        m.type = NenType.byName(tag.getString("type"));
        fill(m.mastery, tag.getIntArray("mastery"));
        fill(m.medals, tag.getIntArray("medals"));
        m.workplace = tag.getInt("workplace");
        m.home = tag.getInt("home");
        m.hurt = tag.getInt("hurt");
        m.away = tag.getInt("away");
        m.classDay = tag.getLong("classDay");
        m.days = tag.getInt("days");
        m.missions = tag.getInt("missions");
        m.beaten = tag.getInt("beaten");
        m.learnt = tag.getInt("learnt");
        m.waits = tag.getBoolean("waits");
        if (tag.contains("learnDay")) m.learnDay = tag.getLong("learnDay");
        return m;
    }

    private static void fill(int[] to, int[] from) { System.arraycopy(from, 0, to, 0, Math.min(to.length, from.length)); }
}
