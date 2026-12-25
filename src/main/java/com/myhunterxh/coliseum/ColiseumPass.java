package com.myhunterxh.coliseum;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Lo del Coliseo que lleva apuntado cada cual: si ya ha estado, a dónde vuelve y cuándo puede ir otra vez. Se queda al renacer. */
public final class ColiseumPass {

    private boolean visited;
    /** De dónde salió con el viaje rápido, o null si ha llegado andando. */
    @Nullable private GlobalPos back;
    /** El momento del mundo en el que puede volver a ir. */
    private long ready;
    /** Victorias seguidas desde el último viaje. */
    private int streak;

    public boolean hasVisited() { return visited; }
    /** True si es la primera vez. */
    public boolean visit() {
        boolean first = !visited;
        visited = true;
        return first;
    }

    @Nullable public GlobalPos back() { return back; }
    public void setBack(@Nullable GlobalPos back) { this.back = back; }

    public int streak() { return streak; }
    public void setStreak(int streak) { this.streak = Math.max(0, streak); }

    public long ready() { return ready; }
    public void setReady(long at) { ready = at; }

    /** Segundos que faltan para poder ir otra vez. */
    public int waitSeconds(long now) { return (int) Math.max(0, (ready - now + 19) / 20); }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("visited", visited);
        tag.putLong("ready", ready);
        tag.putInt("streak", streak);
        if (back != null) {
            tag.putString("dim", back.dimension().location().toString());
            tag.putLong("pos", back.pos().asLong());
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        visited = tag.getBoolean("visited");
        ready = tag.getLong("ready");
        streak = tag.getInt("streak");
        ResourceLocation dim = ResourceLocation.tryParse(tag.getString("dim"));
        back = dim == null || !tag.contains("pos") ? null : GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dim), BlockPos.of(tag.getLong("pos")));
    }

    public void copyFrom(ColiseumPass other) { load(other.save()); }
}
