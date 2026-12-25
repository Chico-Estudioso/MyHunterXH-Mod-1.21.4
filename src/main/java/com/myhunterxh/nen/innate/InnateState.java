package com.myhunterxh.nen.innate;

import com.myhunterxh.nen.ElementAffinity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.EnumSet;
import java.util.Set;

/** Todo lo del renacer que se guarda con el jugador: cuántas veces, su habilidad nata y lo que lleva dentro. */
public final class InnateState {

    /** Escenas del Palacio que ya ha visto. */
    public static final int SEEN_PULSE = 1, SEEN_GUARDIANS = 2, SEEN_DOOR = 4, SEEN_EMPTY = 8, SEEN_RETURN = 16;

    private InnateBuild build;
    private int rebirths;
    /** Nivel que tenía al caer: hasta volver a él se aprende más deprisa. */
    private int formerLevel;
    /** Hatsu propio que sobrevivió y sigue dormido, o "". */
    private String dormantHatsu = "";
    /** Técnica devorada y usos que le quedan. */
    private String devoured = "";
    private int devouredUses;
    /** Técnica robada, o "". */
    private String stolen = "";
    /** Ojos encendidos: parte de la vida máxima gastada (en %), el día en que se gastó y hasta cuándo como mucho. */
    private float burn;
    private long burnDay, burnUntil;
    private int scenes;

    public InnateBuild build() { return build; }
    public void setBuild(InnateBuild value) { build = value != null && value.isValid(extraPoints()) ? value : null; }
    /** Puntos de más para montar la habilidad nata, por las veces que ha renacido. */
    public int extraPoints() { return InnateBuild.extra(rebirths); }
    public InnateAbility ability() { return build == null ? null : build.ability(); }
    public boolean is(InnateAbility ability) { return build != null && build.ability() == ability; }
    public boolean has(InnateOath oath) { return build != null && build.oaths().contains(oath); }

    public int rebirths() { return rebirths; }
    public void setRebirths(int value) { rebirths = Math.max(0, value); }
    public boolean isReborn() { return rebirths > 0; }
    /** Ha renacido y aún no ha elegido qué le queda dentro. */
    public boolean mustChoose() { return isReborn() && build == null; }

    public int formerLevel() { return formerLevel; }
    public void setFormerLevel(int value) { formerLevel = Math.max(0, value); }

    public String dormantHatsu() { return dormantHatsu; }
    public void setDormantHatsu(String id) { dormantHatsu = id == null ? "" : id; }

    public String devoured() { return devoured; }
    public int devouredUses() { return devouredUses; }
    public void setDevoured(String id, int uses) {
        devoured = id == null || uses <= 0 ? "" : id;
        devouredUses = devoured.isEmpty() ? 0 : uses;
    }

    public String stolen() { return stolen; }
    public void setStolen(String id) { stolen = id == null ? "" : id; }

    public float burn() { return burn; }
    public long burnDay() { return burnDay; }
    public long burnUntil() { return burnUntil; }
    public void setBurn(float percent, long day, long until) {
        burn = Math.max(0.0F, percent);
        burnDay = day;
        burnUntil = until;
    }

    public boolean hasSeen(int scene) { return (scenes & scene) != 0; }
    public void see(int scene) { scenes |= scene; }
    public void forget(int scene) { scenes &= ~scene; }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("rebirths", rebirths);
        tag.putInt("formerLevel", formerLevel);
        tag.putString("dormant", dormantHatsu);
        tag.putString("devoured", devoured);
        tag.putInt("devouredUses", devouredUses);
        tag.putString("stolen", stolen);
        tag.putFloat("burn", burn);
        tag.putLong("burnDay", burnDay);
        tag.putLong("burnUntil", burnUntil);
        tag.putInt("scenes", scenes);
        if (build != null) tag.put("build", saveBuild(build));
        return tag;
    }

    public void load(CompoundTag tag) {
        rebirths = Math.max(0, tag.getInt("rebirths"));
        formerLevel = Math.max(0, tag.getInt("formerLevel"));
        dormantHatsu = tag.getString("dormant");
        setDevoured(tag.getString("devoured"), tag.getInt("devouredUses"));
        stolen = tag.getString("stolen");
        setBurn(tag.getFloat("burn"), tag.getLong("burnDay"), tag.getLong("burnUntil"));
        scenes = tag.getInt("scenes");
        setBuild(tag.contains("build") ? loadBuild(tag.getCompound("build")) : null);
    }

    public static CompoundTag saveBuild(InnateBuild build) {
        CompoundTag tag = new CompoundTag();
        tag.putString("ability", build.ability() == null ? "" : build.ability().id());
        tag.putIntArray("levels", build.levels());
        ListTag oaths = new ListTag();
        // En el orden de la lista: así lo mismo se guarda siempre igual.
        for (InnateOath oath : InnateOath.values()) if (build.oaths().contains(oath)) oaths.add(StringTag.valueOf(oath.id()));
        tag.put("oaths", oaths);
        tag.putString("element", build.element().getSerialName());
        return tag;
    }

    /** Puede devolver un montaje que no sea válido: hay que comprobarlo. */
    public static InnateBuild loadBuild(CompoundTag tag) {
        Set<InnateOath> oaths = EnumSet.noneOf(InnateOath.class);
        for (Tag each : tag.getList("oaths", Tag.TAG_STRING)) {
            InnateOath oath = InnateOath.byId(each.getAsString());
            if (oath != null) oaths.add(oath);
        }
        return new InnateBuild(InnateAbility.byId(tag.getString("ability")), tag.getIntArray("levels"), oaths,
                ElementAffinity.byName(tag.getString("element")));
    }
}
