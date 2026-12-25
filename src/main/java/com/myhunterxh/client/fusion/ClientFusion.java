package com.myhunterxh.client.fusion;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.NenCombatBar;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.FusionFxPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lo que este cliente sabe de su fusión y de lo que se ve de las de los demás. Aquí no se decide nada. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class ClientFusion {

    /** La barra tal como la mandó el servidor, vacía si no está fundido, y los ticks que han pasado desde entonces. */
    private static CompoundTag live = new CompoundTag();
    private static int since;
    private static int fusedFor;
    private static boolean barBefore;
    /** A quién se le ha parado el tiempo, y ticks que le quedan como mucho. */
    private static final Map<Integer, Integer> STILL = new HashMap<>();
    /** Siluetas que ha mandado el servidor, y ticks que les quedan. */
    private static List<FusionFxPacket.Spot> ghosts = List.of();
    private static int ghostsFor;
    /** Dónde ha estado quien juega en los últimos segundos. */
    private static final Deque<Vec3> PAST = new ArrayDeque<>();

    private ClientFusion() {}

    // ── Lo que llega ──────────────────────────────────────────────────────────

    public static void apply(CompoundTag state, CompoundTag now) {
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) return;
        boolean was = isFused();
        cap.fusion().load(state);
        cap.fusion().setFused(!now.isEmpty());
        live = now;
        since = 0;
        if (isFused() == was) return;
        if (was) {
            NenCombatBar.setActive(barBefore);
            PAST.clear();
            ghosts = List.of();
        } else {
            barBefore = NenCombatBar.isActive();
            NenCombatBar.setActive(true);
            fusedFor = 0;
        }
    }

    public static void show(FusionFxPacket fx) {
        switch (fx.kind()) {
            case STILL -> {
                for (FusionFxPacket.Spot s : fx.spots()) STILL.put(s.entity(), fx.ticks() + 10);
                FusionScreenFx.still(fx.ticks());
            }
            case CLEAR -> STILL.remove(fx.from());
            case GHOSTS -> {
                ghosts = fx.spots();
                ghostsFor = fx.ticks();
            }
            case WAVE -> FusionScreenFx.wave(fx.ticks());
            case LENS -> FusionScreenFx.lens(fx.ticks());
        }
    }

    // ── Cómo va ───────────────────────────────────────────────────────────────

    public static boolean isFused() { return !live.isEmpty(); }

    @Nullable
    public static Pair pair() { return Pair.byId(live.getString("pair")); }

    public static int harmony() { return live.getInt("harmony"); }
    public static int fusedFor() { return fusedFor; }
    public static int left() { return Math.max(0, live.getInt("left") - since); }
    public static float leftPart() { return left() / (float) Math.max(1, live.getInt("total")); }
    public static boolean isFinishing() { return live.getBoolean("finishing"); }

    private static int at(String key, int slot) {
        int[] all = live.getIntArray(key);
        return slot < all.length ? all[slot] : 0;
    }

    public static int rest(int slot) { return Math.max(0, at("rest", slot) - since); }
    public static float restPart(int slot) { return rest(slot) / (float) Math.max(1, at("rest_of", slot)); }
    public static float open(int slot) { return at("open", slot) / 100.0F; }
    public static int count(int slot) { return at("count", slot); }
    public static int rushRest() { return Math.max(0, live.getInt("rush_rest") - since); }

    /** Cuánto lleva cargada la casilla, de 0 a 1, o 0 si no es la que se mantiene pulsada. */
    public static float held(int slot) {
        Pair pair = pair();
        if (pair == null || live.getInt("held") != slot) return 0;
        return Math.min(1, (live.getInt("held_for") + since + 1) / (float) Math.max(1, pair.skill(slot).hold()));
    }

    /** El tick del mundo en el que empezó un choque de ráfagas, o 0. */
    public static long clash() { return live.getLong("clash"); }

    static List<FusionFxPacket.Spot> ghosts() { return ghostsFor > 0 ? ghosts : List.of(); }

    /** Adónde le llevaría «Un paso atrás», o null. */
    @Nullable
    static Vec3 back() {
        int ticks = live.getInt("back");
        if (ticks <= 0 || PAST.isEmpty() || rest(Pair.POWER) > 0) return null;
        return PAST.stream().skip(Math.max(0, PAST.size() - ticks)).findFirst().orElse(null);
    }

    // ── El turno ──────────────────────────────────────────────────────────────

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            live = new CompoundTag();
            STILL.clear();
            PAST.clear();
            ghosts = List.of();
            return;
        }
        if (mc.isPaused()) return;
        INenCapability cap = ClientNenData.localPlayer();
        if (cap != null) cap.fusion().setWait(cap.fusion().waitTicks() - 1);
        STILL.replaceAll((id, ticks) -> ticks - 1);
        STILL.values().removeIf(ticks -> ticks <= 0);
        if (ghostsFor > 0) ghostsFor--;
        if (!isFused()) return;
        since++;
        fusedFor++;
        LocalPlayer p = mc.player;
        PAST.addLast(p.position());
        while (PAST.size() > Math.max(1, live.getInt("back"))) PAST.removeFirst();
    }

    /** A quien se le ha parado el tiempo tampoco se mueve en pantalla. */
    @SubscribeEvent
    public static void onEntityTick(final EntityTickEvent.Pre event) {
        Entity e = event.getEntity();
        if (STILL.isEmpty() || !e.level().isClientSide() || !STILL.containsKey(e.getId())) return;
        event.setCanceled(true);
        // Sin esto se dibujaría a saltos entre donde estaba y donde está.
        e.setOldPosAndRot();
        if (!(e instanceof LivingEntity alive)) return;
        alive.yBodyRotO = alive.yBodyRot;
        alive.yHeadRotO = alive.yHeadRot;
        alive.oAttackAnim = alive.attackAnim;
        alive.walkAnimation.setSpeed(0);
    }
}
