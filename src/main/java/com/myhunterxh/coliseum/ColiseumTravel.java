package com.myhunterxh.coliseum;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.hatsu.custom.CustomHatsuCast;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.Sparring;
import com.myhunterxh.network.OpenColiseumPacket;
import com.myhunterxh.phone.Visits;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Ir y venir del Coliseo con el Teléfono, y subir y bajar de las pistas. La primera vez hay que llegar andando. Después se va de golpe,
 * se vuelve al mismo sitio cuando se quiera y hay que esperar para ir otra vez: menos por cada victoria seguida.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ColiseumTravel {

    /** Segundos que se queda alguien en la pista cuando acaba el combate. */
    private static final int LINGER = 3;
    private static final Map<UUID, Integer> IDLE = new HashMap<>();

    private ColiseumTravel() {}

    private static Component tr(String key, Object... args) { return Component.translatable("coliseum.myhunterxh." + key, args); }

    // ── Dónde está cada cual ──────────────────────────────────────────────────

    /** ¿Está dentro de la torre? */
    public static boolean isInside(Player p) {
        if (!Coliseum.holds(p.level(), p.getX(), p.getY(), p.getZ()) || !(p.level() instanceof ServerLevel level)) return false;
        BlockPos site = Coliseum.of(level.getServer()).site();
        double x = p.getX() - site.getX() - 0.5, z = p.getZ() - site.getZ() - 0.5;
        return x * x + z * z <= ColiseumPlan.RADIUS * ColiseumPlan.RADIUS && p.getY() < site.getY() + ColiseumPlan.ringY(ColiseumPlan.RINGS);
    }

    /** En qué pista está, o -1. */
    public static int ringOf(ServerPlayer p) {
        BlockPos site = p.level().dimension() == Level.OVERWORLD ? Coliseum.of(p.server).site() : null;
        return site == null ? -1 : ColiseumPlan.ringAt(p.getX() - site.getX() - 0.5, p.getY() - site.getY(), p.getZ() - site.getZ() - 0.5);
    }

    // ── El viaje ──────────────────────────────────────────────────────────────

    /** Por qué no puede irse de donde está, o null. */
    private static Component busy(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        return Sparring.isSparring(p) || CustomHatsuCast.isInCombat(cap) || BossArena.isInFight(p.getUUID()) || StoryEncounters.isFighting(p)
                || StoryDialogue.isPlaying(p) || !p.isAlive() ? tr("busy") : null;
    }

    /** Lo que se le pide desde el Teléfono o en el mostrador. */
    public static void handle(ServerPlayer p, String what) {
        Component no = switch (what) {
            case "gps" -> find(p);
            case "go" -> go(p);
            case "back" -> back(p);
            default -> null;
        };
        if (no != null) p.displayClientMessage(no, true);
    }

    private static Component find(ServerPlayer p) {
        BlockPos site = Coliseum.of(p.server).site();
        if (!Visits.hasSignal(p.level())) return Component.translatable("phone.myhunterxh.gps.no_signal");
        if (site == null) return tr("not_yet");
        PacketDistributor.sendToPlayer(p, new com.myhunterxh.network.GpsTargetPacket(site, false, "coliseum.myhunterxh.name"));
        return tr("found", site.getX(), site.getZ());
    }

    /** Va al vestíbulo. Null si ha ido. */
    static Component go(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        ColiseumPass pass = cap.coliseum();
        BlockPos site = Coliseum.of(p.server).site();
        if (!Visits.hasSignal(p.level())) return Component.translatable("phone.myhunterxh.gps.no_signal");
        if (site == null) return tr("not_yet");
        if (!pass.hasVisited()) return tr("first_walk");
        if (isInside(p)) return tr("already");
        int wait = pass.waitSeconds(p.level().getGameTime());
        if (wait > 0) return tr("wait", (wait + 59) / 60);
        Component no = busy(p);
        if (no != null) return no;
        pass.setBack(GlobalPos.of(p.level().dimension(), p.blockPosition()));
        pass.setStreak(0);
        // Por si se va andando en vez de con el Teléfono: la espera cuenta desde ahora. Al volver se hace la cuenta de verdad.
        pass.setReady(p.level().getGameTime() + NenConfig.COMMON.arenaTripSeconds.get() * 20L);
        enter(p, site);
        NenCapabilityProvider.sync(p);
        return null;
    }

    /** Vuelve a donde estaba cuando vino. Null si ha vuelto. */
    static Component back(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        ColiseumPass pass = cap.coliseum();
        GlobalPos from = pass.back();
        if (from == null || !isInside(p)) return tr("no_back");
        Component no = busy(p);
        if (no != null) return no;
        ServerLevel to = p.server.getLevel(from.dimension());
        if (to == null) return tr("no_back");
        pass.setReady(p.level().getGameTime() + wait(pass.streak()) * 20L);
        pass.setBack(null);
        move(p, to, room(to, p, Vec3.atBottomCenterOf(from.pos())), p.getYRot());
        NenCapabilityProvider.sync(p);
        return null;
    }

    /** Segundos que hay que esperar para volver a ir, según las victorias seguidas con las que se marcha. */
    public static int wait(int streak) { return Math.max(0, NenConfig.COMMON.arenaTripSeconds.get() - streak * NenConfig.COMMON.arenaTripPerWin.get()); }

    /** El mismo sitio o, si ahora hay algo puesto, el primer hueco por encima. */
    private static Vec3 room(ServerLevel level, ServerPlayer p, Vec3 at) {
        level.getChunkAt(BlockPos.containing(at));
        for (int up = 0; up < 24; up++) {
            Vec3 there = at.add(0, up, 0);
            if (level.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(there).deflate(0.01))) return there;
        }
        return at;
    }

    /** Para las pruebas: al vestíbulo sin mirar nada. False si todavía no está en pie. */
    public static boolean bring(ServerPlayer p) {
        BlockPos site = Coliseum.of(p.server).site();
        if (site != null) enter(p, site);
        return site != null;
    }

    private static void enter(ServerPlayer p, BlockPos site) { move(p, p.server.overworld(), Coliseum.at(site, ColiseumPlan.ENTRY), 180); }

    private static void move(ServerPlayer p, ServerLevel to, Vec3 at, float yaw) {
        p.stopRiding();
        p.teleportTo(to, at.x, at.y, at.z, Set.of(), yaw, 0, false);
        p.resetFallDistance();
        to.playSound(null, p.blockPosition(), ModSounds.vanilla("entity.player.teleport"), SoundSource.PLAYERS, 0.6F, 1.0F);
    }

    // ── Las pistas ────────────────────────────────────────────────────────────

    /** Sube a la primera pista libre. Devuelve dónde espera su rival, o null si están todas ocupadas. */
    @Nullable
    public static BlockPos toRing(ServerPlayer p) {
        BlockPos site = Coliseum.of(p.server).site();
        ServerLevel level = p.server.overworld();
        for (int ring = 0; ring < ColiseumPlan.RINGS; ring++) {
            int each = ring;
            if (level.players().stream().anyMatch(o -> o != p && ringOf(o) == each)) continue;
            clean(level, site, ring);
            move(p, level, Coliseum.at(site, new Vec3(-5.5, ColiseumPlan.ringY(ring), 0.5)), -90);
            IDLE.remove(p.getUUID());
            return site.offset(5, ColiseumPlan.ringY(ring), 0);
        }
        return null;
    }

    /** Quita a quien se quedara en la pista si el mundo se cerró a mitad de un combate. */
    private static void clean(ServerLevel level, BlockPos site, int ring) {
        BlockPos floor = site.above(ColiseumPlan.ringY(ring));
        AABB box = AABB.encapsulatingFullBlocks(floor.offset(-ColiseumPlan.RADIUS, -1, -ColiseumPlan.RADIUS), floor.offset(ColiseumPlan.RADIUS, ColiseumPlan.STOREY - 2, ColiseumPlan.RADIUS));
        for (NenMentor m : level.getEntitiesOfClass(NenMentor.class, box)) if (!m.isBusy()) m.discard();
    }

    /** Cómo le ha ido. Perder corta la racha. */
    public static void scored(ServerPlayer p, INenCapability cap, boolean win) {
        if (isInside(p)) cap.coliseum().setStreak(win ? cap.coliseum().streak() + 1 : 0);
    }

    /** En el mostrador. */
    public static void greet(ServerPlayer p) {
        BlockPos site = Coliseum.of(p.server).site();
        if (site != null && !Sparring.isSparring(p)) PacketDistributor.sendToPlayer(p, new OpenColiseumPacket());
    }

    @SubscribeEvent
    public static void onTick(final ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) return;
        BlockPos site = Coliseum.of(event.getServer()).site();
        if (site == null) return;
        boolean near = false;
        for (ServerPlayer p : event.getServer().overworld().players()) {
            if (!p.blockPosition().closerThan(site, 128)) continue;
            near = true;
            if (p.isSpectator() || !isInside(p)) continue;
            INenCapability cap = NenCapabilityProvider.get(p);
            if (cap.coliseum().visit()) {
                p.displayClientMessage(tr("welcome"), false);
                NenCapabilityProvider.sync(p);
            }
            if (ringOf(p) < 0 || Sparring.isSparring(p)) IDLE.remove(p.getUUID());
            else if (IDLE.merge(p.getUUID(), 1, Integer::sum) >= LINGER) {
                IDLE.remove(p.getUUID());
                enter(p, site);
                greet(p);
            }
        }
        if (near) ColiseumCrowd.fill(event.getServer().overworld(), site);
    }
}
