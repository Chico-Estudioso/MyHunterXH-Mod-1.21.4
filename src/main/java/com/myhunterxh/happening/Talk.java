package com.myhunterxh.happening;

import com.myhunterxh.common.config.NenConfig;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

/**
 * Lo que se dice estos días de alguien, y cuánto le falta para que pase algo cerca. No es la reputación, que se gana poco a poco
 * y no se va: esto lo cambia lo último que hayas hecho, y se olvida solo. Al renacer, nadie se acuerda.
 */
public final class Talk {

    public enum Word { NONE, GOOD, BAD }

    private static final int DAY = 24000;

    private Word word = Word.NONE;
    /** Momento del mundo hasta el que se habla de ello. */
    private long until;
    /** Segundos hasta el próximo suceso; -1 si aún no ha empezado a contar. */
    private int wait = -1;
    @Nullable private HappeningKind last;

    /** Lo que se dice ahora mismo. */
    public Word word(long now) { return now < until ? word : Word.NONE; }

    public void say(Word word, long now) {
        this.word = word;
        until = word == Word.NONE ? 0 : now + Math.round(NenConfig.COMMON.talkDays.get() * DAY);
    }

    /** Días de Minecraft que quedan de que se hable de ello, contando el de hoy. */
    public int days(long now) { return (int) Math.max(0, (until - now + DAY - 1) / DAY); }

    /** Por cuánto se multiplican los precios. */
    public double price(long now) {
        return switch (word(now)) {
            case NONE -> 1.0;
            case GOOD -> 1.0 - NenConfig.COMMON.talkGood.get();
            case BAD -> 1.0 + NenConfig.COMMON.talkBad.get();
        };
    }

    public int waits() { return wait; }
    public void setWait(int seconds) { wait = seconds; }

    public @Nullable HappeningKind last() { return last; }
    public void setLast(HappeningKind kind) { last = kind; }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putByte("word", (byte) word.ordinal());
        tag.putLong("until", until);
        tag.putInt("wait", wait);
        if (last != null) tag.putString("last", last.id);
        return tag;
    }

    public void load(CompoundTag tag) {
        word = Word.values()[Math.floorMod(tag.getByte("word"), Word.values().length)];
        until = tag.getLong("until");
        wait = tag.contains("wait") ? tag.getInt("wait") : -1;
        last = HappeningKind.byId(tag.getString("last"));
    }

    public void copyFrom(Talk other) { load(other.save()); }
}
