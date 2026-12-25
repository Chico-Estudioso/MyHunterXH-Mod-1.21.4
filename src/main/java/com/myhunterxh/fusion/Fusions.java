package com.myhunterxh.fusion;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.HatsuCasting;
import com.myhunterxh.hatsu.TwoStep;
import com.myhunterxh.mentor.lesson.Lessons;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.Sparring;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.network.FusionSyncPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Quién está fundido ahora: empezar, separarse y repartir lo que pulsa cada cual. */
public final class Fusions {

    /** Lo que se puede pulsar. Las seis primeras son las casillas de la barra. */
    public static final int STRIKE = 6, RUSH = 7, HEAVY = 8, LEAP = 9;

    private static final Map<UUID, Fusion> LIVE = new HashMap<>();

    /** Las que se han cortado por un fallo del código. Las pruebas miran que no suba. */
    private static int failures;

    private Fusions() {}

    public static int failures() { return failures; }

    @Nullable
    public static Fusion of(Entity e) { return LIVE.isEmpty() || e == null ? null : LIVE.get(e.getUUID()); }

    /** Lo que se le dice a quien intenta lanzar un Hatsu fundido. */
    public static final String ASLEEP = "fusion.myhunterxh.hatsu_asleep";

    // ── Empezar y acabar ──────────────────────────────────────────────────────

    /** La tecla: os fundís, o os separáis antes de tiempo. */
    public static void toggle(ServerPlayer p) {
        if (of(p) != null) {
            separate(p);
            return;
        }
        String why = refusal(p);
        if (why != null) p.displayClientMessage(Component.translatable("fusion.myhunterxh.no." + why, why.equals("harmony") ? NenConfig.COMMON.fusionHarmony.get()
                : (NenCapabilityProvider.get(p).fusion().waitTicks() + 19) / 20), true);
        else begin(p);
    }

    /** Por qué no puede fundirse ahora, o null si puede. */
    @Nullable
    public static String refusal(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        FusionState state = cap.fusion();
        if (state.pair() == null) return "pair";
        if (state.harmony() < NenConfig.COMMON.fusionHarmony.get()) return "harmony";
        if (state.waitTicks() > 0) return "wait";
        if (!p.isAlive() || p.isSpectator() || p.isPassenger() || p.isSleeping() || Sparring.isSparring(p) || Lessons.of(p) != null) return "now";
        return null;
    }

    public static Fusion begin(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        Stances.wake(p, cap);
        HatsuCasting.release(p, cap);
        TwoStep.disarm(p, cap);
        Fusion f = new Fusion(p, cap.fusion().pair(), cap.fusion().harmony());
        LIVE.put(p.getUUID(), f);
        cap.fusion().setFused(true);
        f.wave(p.position().add(0, 0.2, 0), 5.0F);
        f.sparks(p.position().add(0, 1, 0), 40, 0.7);
        f.sound(ModSounds.FUSION_ENTER, 1.0F, 1.0F);
        sync(p);
        return f;
    }

    /** Se acabó: a esperar. */
    public static void separate(ServerPlayer p) {
        Fusion f = LIVE.remove(p.getUUID());
        if (f == null) return;
        f.close();
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.fusion().setFused(false);
        cap.fusion().setWait(20 * NenConfig.COMMON.fusionWait.get());
        f.sparks(p.position().add(0, 1, 0), 24, 0.6);
        f.sound(ModSounds.FUSION_LEAVE, 0.9F, 1.0F);
        sync(p);
    }

    /** Lo han tumbado fundido: os separáis y sigue en pie. True si lo salva. */
    static boolean saves(ServerPlayer p) {
        if (of(p) == null) return false;
        separate(p);
        p.setHealth(Math.max(1.0F, p.getMaxHealth() * NenConfig.COMMON.fusionSeparateHealth.get().floatValue()));
        p.invulnerableTime = 20;
        p.displayClientMessage(Component.translatable("fusion.myhunterxh.knocked"), true);
        return true;
    }

    static void clear() {
        LIVE.values().forEach(Fusion::close);
        LIVE.clear();
        Stillness.clear();
        Hush.clear();
    }

    // ── El turno ──────────────────────────────────────────────────────────────

    /** Una vez por tick y por jugador. */
    public static void tick(ServerPlayer p, INenCapability cap) {
        FusionState state = cap.fusion();
        if (state.waitTicks() > 0) {
            state.setWait(state.waitTicks() - 1);
            if (state.waitTicks() == 0) sync(p);
        }
        Fusion f = of(p);
        if (f == null) return;
        if (!p.isAlive() || f.p != p) { // ha muerto de algo que no perdona, o ha reaparecido con otro cuerpo
            separate(p);
            return;
        }
        boolean goes;
        try {
            goes = f.tick();
        } catch (RuntimeException e) {
            f.error(e);
            failures++;
            goes = false;
        }
        if (!goes) separate(p);
        else if (f.takeChanged()) sync(p);
    }

    /** Ha pulsado o soltado algo. */
    public static void handle(ServerPlayer p, int what, boolean down) {
        Fusion f = of(p);
        if (f == null || !p.isAlive() || p.isSpectator()) return;
        switch (what) {
            case STRIKE -> { if (down) f.strikes.strike(); }
            case RUSH -> f.strikes.rush(down);
            case HEAVY -> f.strikes.heavy(down);
            case LEAP -> { if (down) f.leap(); }
            default -> {
                if (down) f.press(what);
                else f.release(what);
            }
        }
        if (f.takeChanged()) sync(p);
    }

    /** Las parejas de esa clase que hay fundidas ahora. */
    public static <K extends PairKit> List<K> kits(Class<K> type) {
        List<K> out = new ArrayList<>();
        for (Fusion f : LIVE.values()) if (type.isInstance(f.kit)) out.add(type.cast(f.kit));
        return out;
    }

    /** Otra persona fundida que le está soltando su ráfaga de frente, o null. */
    @Nullable
    static Fusion rushingAt(Fusion f) {
        for (Fusion o : List.copyOf(LIVE.values())) {
            if (o == f || o.p.level() != f.p.level() || !o.strikes.isRushing() || o.strikes.isLocked() || o.p.distanceTo(f.p) > 5) continue;
            if (o.p.getLookAngle().dot(f.p.getLookAngle()) < -0.5) return o;
        }
        return null;
    }

    public static void sync(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        Fusion f = of(p);
        PacketDistributor.sendToPlayer(p, new FusionSyncPacket(cap.fusion().save(), f == null ? new CompoundTag() : f.snapshot()));
    }
}
