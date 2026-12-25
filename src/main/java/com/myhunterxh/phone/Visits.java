package com.myhunterxh.phone;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.hatsu.custom.CustomHatsuCast;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Llamar a un instructor para que venga. Llega andando desde donde no se le ve, se queda un rato y se marcha solo. No se guarda con
 * el mundo: si se cierra la partida, ya se ha ido.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Visits {

    /** Marca de quien ha venido por una llamada. */
    public static final String VISITOR = "PhoneSummon";
    /** Ticks que tiene para llegar andando antes de ponerse al lado. */
    private static final int WALK = 400;
    /** Aviso antes de irse, en segundos. */
    private static final int NOTICE = 30;

    private static final class Visit {
        final ServerPlayer host;
        final NenMentor guest;
        final Teacher teacher;
        boolean arrived, warned;
        int ticks, left = NenConfig.COMMON.visitSeconds.get() * 20, leaving;

        Visit(ServerPlayer host, NenMentor guest, Teacher teacher) {
            this.host = host;
            this.guest = guest;
            this.teacher = teacher;
        }
    }

    private static final Map<UUID, Visit> ACTIVE = new HashMap<>();

    private Visits() {}

    /** Fuera del mundo normal no hay cobertura para esto. */
    public static boolean hasSignal(Level level) { return level.dimension() == Level.OVERWORLD; }

    /** Por qué no puede venir nadie ahora, o null. */
    private static Component refusal(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!hasSignal(p.level())) return tr("no_signal");
        if (ACTIVE.containsKey(p.getUUID())) return tr("already", ACTIVE.get(p.getUUID()).teacher.display());
        if (CustomHatsuCast.isInCombat(cap) || BossArena.isInFight(p.getUUID()) || StoryEncounters.isFighting(p) || StoryDialogue.isPlaying(p)) {
            return tr("fighting");
        }
        return null;
    }

    private static Component tr(String key, Object... args) { return Component.translatable("phone.myhunterxh.visit." + key, args); }

    /** Llama a un instructor. Devuelve a quien viene, o null si no puede (y se lo dice). */
    public static NenMentor call(ServerPlayer p, Teacher t) {
        if (!Bonds.knows(NenCapabilityProvider.get(p), t)) return null;
        Component no = refusal(p);
        NenMentor guest = no == null ? arrive(p, t) : null;
        if (guest == null) {
            p.sendSystemMessage(no != null ? no : tr("no_way", t.display()));
            return null;
        }
        ACTIVE.put(p.getUUID(), new Visit(p, guest, t));
        p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.4F);
        Bonds.say(p, t, "coming");
        return guest;
    }

    /** Lo pone donde no se le vea venir y desde donde pueda llegar andando. */
    private static NenMentor arrive(ServerPlayer p, Teacher t) {
        ServerLevel level = p.serverLevel();
        NenMentor guest = t.entity().create(level, EntitySpawnReason.EVENT);
        if (guest == null) return null;
        guest.getPersistentData().putBoolean(VISITOR, true);
        guest.setPersistenceRequired();
        RandomSource random = p.getRandom();
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        for (int i = 0; i < 32; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 12 + random.nextDouble() * 7;
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
            // Las primeras veces solo se busca a su espalda; si no hay sitio, vale cualquier lado que quede tapado.
            if (i < 20 && way.dot(look) > 0.2) continue;
            Vec3 at = ground(level, guest, p.position().add(way.scale(r)));
            if (at == null) continue;
            guest.moveTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
            if (way.dot(look) > 0.2 && p.hasLineOfSight(guest)) continue;
            guest.setOnGround(true); // sin esto no sabe buscar camino hasta que caiga al suelo
            Path path = guest.getNavigation().createPath(p, 1);
            if (path == null || !path.canReach()) continue;
            level.addFreshEntity(guest);
            return guest;
        }
        return null;
    }

    /** Suelo firme donde quepa, hasta ocho bloques por encima o por debajo. */
    private static Vec3 ground(ServerLevel level, NenMentor who, Vec3 at) {
        for (int dy = 0; dy <= 16; dy++) {
            BlockPos feet = BlockPos.containing(at.x, at.y + (dy % 2 == 0 ? dy / 2 : -(dy + 1) / 2), at.z);
            if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)) continue;
            Vec3 place = Vec3.atBottomCenterOf(feet);
            AABB body = who.getDimensions(who.getPose()).makeBoundingBox(place);
            if (level.noCollision(body.deflate(0.01)) && !level.containsAnyLiquid(body)) return place;
        }
        return null;
    }

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        for (Visit v : List.copyOf(ACTIVE.values())) if (!tick(v)) ACTIVE.remove(v.host.getUUID());
    }

    /** False cuando ya se ha ido. */
    private static boolean tick(Visit v) {
        ServerPlayer p = v.host;
        NenMentor guest = v.guest;
        if (!guest.isAlive()) return false;
        if (!p.isAlive() || p.hasDisconnected() || p.level() != guest.level() || p.distanceTo(guest) > 64) {
            vanish(guest);
            return false;
        }
        v.ticks++;
        if (guest.isBusy()) return true; // nada de irse a mitad de una clase o de un duelo
        double far = guest.distanceTo(p);
        if (!v.arrived) {
            if (v.ticks % 10 == 1) guest.getNavigation().moveTo(p, 1.15);
            if (far > 3.5 && v.ticks < WALK) return true;
            if (far > 8) { // se ha perdido por el camino
                Vec3 at = ground(p.serverLevel(), guest, p.position().subtract(p.getLookAngle().multiply(2.5, 0, 2.5)));
                if (at != null) guest.teleportTo(at.x, at.y, at.z);
            }
            v.arrived = true;
            guest.getNavigation().stop();
            guest.triggerAnim("greet");
            Bonds.say(p, v.teacher, "here." + v.teacher.id);
            return true;
        }
        if (v.leaving > 0) {
            if (--v.leaving > 0) return true;
            vanish(guest);
            return false;
        }
        v.left--;
        if (!v.warned && v.left <= NOTICE * 20) {
            v.warned = true;
            Bonds.say(p, v.teacher, "leaving_soon");
        }
        if (v.left <= 0) {
            Bonds.say(p, v.teacher, "bye");
            guest.triggerAnim("greet");
            Vec3 away = guest.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(12);
            guest.getNavigation().moveTo(guest.getX() + away.x, guest.getY(), guest.getZ() + away.z, 1.1);
            v.leaving = 80;
            return true;
        }
        // Acompaña si se le deja atrás.
        if (far > 7 && v.ticks % 10 == 0) guest.getNavigation().moveTo(p, 1.1);
        return true;
    }

    private static void vanish(NenMentor guest) {
        if (guest.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.POOF, guest.getX(), guest.getY() + 1, guest.getZ(), 16, 0.2, 0.5, 0.2, 0.02);
        }
        guest.discard();
    }

    /** Quién ha venido a verle, o null. */
    public static NenMentor guestOf(ServerPlayer p) {
        Visit v = ACTIVE.get(p.getUUID());
        return v == null ? null : v.guest;
    }

    /** Se va ya. */
    public static void dismiss(ServerPlayer p) {
        Visit v = ACTIVE.remove(p.getUUID());
        if (v != null && v.guest.isAlive()) vanish(v.guest);
    }

    /**
     * Los jefes de Greed Island ya no viven en el mundo normal: los que quedaran de partidas anteriores se van. En el faro y en el
     * trono deja su sitio a quien vive allí ahora.
     */
    @SubscribeEvent
    public static void onEntityJoin(final EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level) || !hasSignal(level)
                || !(event.getEntity() instanceof NenMentor old)) return;
        Teacher t = Teacher.of(old);
        if (t == null || t.gate != Teacher.Gate.BOSS) return;
        event.setCanceled(true);
        Teacher heir = t == Teacher.RAZOR ? Teacher.MOREL : t == Teacher.MERUEM ? Teacher.KORTOPI : null;
        if (heir == null) return;
        Vec3 at = old.position();
        level.getServer().execute(() -> {
            NenMentor now = heir.entity().create(level, EntitySpawnReason.STRUCTURE);
            if (now == null) return;
            now.moveTo(at.x, at.y, at.z, 0, 0);
            now.setPersistenceRequired();
            level.addFreshEntity(now);
        });
    }

    @SubscribeEvent
    public static void onServerStopped(final ServerStoppedEvent event) { ACTIVE.clear(); }
}
