package com.myhunterxh.fusion;

import com.myhunterxh.common.config.NenConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/** Con qué bestia se funde un jugador y cómo se llevan. La armonía se queda al renacer; la bestia se vuelve a elegir. */
public final class FusionState {

    @Nullable private Pair pair;
    private final Map<Pair, Integer> harmony = new EnumMap<>(Pair.class);
    /** Ticks que faltan para poder fundirse otra vez. */
    private int wait;
    /** Está fundido ahora mismo. No se guarda: al salir del juego os separáis. */
    private boolean fused;

    /** La bestia elegida, o null si no la hay. Mientras la haya, ocupa el sitio de la habilidad nata. */
    @Nullable
    public Pair pair() { return pair; }
    public void setPair(@Nullable Pair pair) { this.pair = pair; }

    public int harmony(Pair p) { return harmony.getOrDefault(p, 0); }
    public int harmony() { return pair == null ? 0 : harmony(pair); }
    public void setHarmony(Pair p, int value) { harmony.put(p, Mth.clamp(value, 0, 100)); }

    public int waitTicks() { return wait; }
    public void setWait(int ticks) { wait = Math.max(0, ticks); }

    public boolean isFused() { return fused; }
    public void setFused(boolean fused) { this.fused = fused; }

    /** ¿Está abierta esa casilla con esta armonía? */
    public static boolean opens(int slot, int harmony) { return harmony >= needs(slot); }

    /** Armonía que pide cada casilla. */
    public static int needs(int slot) {
        NenConfig cfg = NenConfig.COMMON;
        return switch (slot) {
            case 2 -> cfg.fusionThirdHarmony.get();
            case Pair.POWER -> cfg.fusionPowerHarmony.get();
            case Pair.FINISH -> cfg.fusionFinishHarmony.get();
            default -> cfg.fusionHarmony.get();
        };
    }

    /** Ticks que dura una fusión con esta armonía. */
    public static int length(int harmony) {
        NenConfig cfg = NenConfig.COMMON;
        return 20 * (harmony >= cfg.fusionThirdHarmony.get() ? cfg.fusionLongSeconds.get() : cfg.fusionSeconds.get());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (pair != null) tag.putString("pair", pair.id);
        CompoundTag all = new CompoundTag();
        harmony.forEach((p, n) -> all.putInt(p.id, n));
        tag.put("harmony", all);
        tag.putInt("wait", wait);
        return tag;
    }

    public void load(CompoundTag tag) {
        pair = Pair.byId(tag.getString("pair"));
        harmony.clear();
        for (Pair p : Pair.values()) if (tag.getCompound("harmony").contains(p.id)) setHarmony(p, tag.getCompound("harmony").getInt(p.id));
        wait = Math.max(0, tag.getInt("wait"));
        fused = false;
    }

    public void copyFrom(FusionState other) { load(other.save()); }
}
