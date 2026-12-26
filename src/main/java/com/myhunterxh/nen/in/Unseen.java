package com.myhunterxh.nen.in;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.mau.MauEffects;
import com.myhunterxh.nen.technique.GyoHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Lo que alguien hace escondido con In: quién lo ve y quién no se entera de dónde le viene. Mientras dura, las partículas solo le
 * llegan a quien lo ve, y a quien le dé no sabe a por quién ir. Lo que sigue suelto después (una bola que vuela, una zona) se lleva
 * el secreto consigo: cada tick suyo pasa también por {@link #during}.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Unseen {

    /** A esta distancia te nota cualquiera. */
    private static final double TOUCH = 3.0;

    private record Lost(UUID from, long until) {}

    /** Quien está haciendo algo escondido ahora mismo. El servidor va en un solo hilo: basta con apuntarlo mientras dura. */
    @Nullable private static LivingEntity owner;
    private static final Map<UUID, Lost> LOST = new HashMap<>();

    private Unseen() {}

    /** Hace algo escondido de parte de {@code who}. Con null, a la vista. */
    public static boolean during(@Nullable LivingEntity who, BooleanSupplier action) {
        LivingEntity before = owner;
        owner = who;
        try {
            return action.getAsBoolean();
        } finally {
            owner = before;
        }
    }

    public static void by(@Nullable LivingEntity who, Runnable action) {
        during(who, () -> {
            action.run();
            return true;
        });
    }

    /** Quien está haciendo algo escondido ahora, o null si va a la vista. */
    @Nullable
    public static LivingEntity owner() { return owner; }

    /** Un efecto que sigue solo: si nace escondido, sigue escondido. */
    public static MauEffects.Active keep(MauEffects.Active effect) {
        if (owner == null) return effect;
        LivingEntity who = owner;
        return new MauEffects.Active() {
            @Override
            public boolean tick() { return during(who, effect::tick); }

            @Override
            public void close() { effect.close(); }
        };
    }

    // ── Quién lo ve ───────────────────────────────────────────────────────────

    /** ¿Ve lo que esconden los demás? Con Gyo o con En. */
    public static boolean looks(@Nullable LivingEntity viewer) {
        INenCapability cap = NenCapabilityProvider.getOrNull(viewer);
        return cap != null && cap.isNenUnlocked() && (cap.isEnActive() || GyoHandler.isActive(cap));
    }

    /** ¿Se le esconde a este jugador lo que está pasando ahora? */
    public static boolean hides(LivingEntity viewer) { return owner != null && viewer != owner && !looks(viewer); }

    /** A quién no se le esconde nada: quien mira con Gyo o En, Neferpitou, Meruem cuando se pone serio y quien te saca muchos niveles. */
    public static boolean pierces(LivingEntity foe, LivingEntity caster) {
        if (looks(foe)) return true;
        if (foe instanceof Player) return false;
        if (foe.getType() == ModEntities.NEFERPITOU.get()) return true;
        if (foe instanceof NenMentor boss && boss.isBoss()) {
            BossBrain brain = BossArena.brainOf(boss);
            return brain != null && brain.phase() > 1 && boss.getType() == ModEntities.MERUEM.get();
        }
        INenCapability his = NenCapabilityProvider.getOrNull(foe), mine = NenCapabilityProvider.getOrNull(caster);
        return his != null && mine != null && his.isNenUnlocked() && his.isNenActivated()
                && his.getHunterLevel() >= mine.getHunterLevel() + NenConfig.COMMON.inPierceLevels.get();
    }

    /** ¿Lo que le está llegando ahora mismo a este no lo ha visto venir? */
    public static boolean surprises(LivingEntity target) { return owner != null && target != owner && !pierces(target, owner); }

    // ── De dónde ha venido eso ────────────────────────────────────────────────

    /** Ya va a por él: esconder el golpe no cambia nada. */
    public static boolean knows(LivingEntity foe, LivingEntity caster) { return foe instanceof Mob mob && mob.getTarget() == caster; }

    /** Le ha dado algo que no ha visto: no sabe quién ha sido y se queda un rato buscando. False si lo sabe de sobra. */
    public static boolean fools(LivingEntity hit, LivingEntity by) {
        if (by != owner || !(hit instanceof Mob mob) || mob instanceof NenMentor mentor && mentor.isBoss() || knows(hit, by) || !surprises(hit)) return false;
        long now = hit.level().getGameTime();
        Lost old = LOST.put(hit.getUUID(), new Lost(by.getUUID(), now + NenConfig.COMMON.inLostTicks.get()));
        if (old == null && hit.level() instanceof ServerLevel level) {
            mob.getNavigation().stop();
            by(null, () -> level.sendParticles(ParticleTypes.POOF, hit.getX(), hit.getY() + hit.getBbHeight() + 0.4, hit.getZ(), 3, 0.15, 0.1, 0.15, 0.01));
        }
        if (LOST.size() > 64) LOST.values().removeIf(l -> l.until < now);
        return true;
    }

    @SubscribeEvent
    public static void onChangeTarget(final LivingChangeTargetEvent event) {
        LivingEntity who = event.getEntity(), to = event.getNewAboutToBeSetTarget();
        if (LOST.isEmpty() || to == null || who.level().isClientSide()) return;
        Lost lost = LOST.get(who.getUUID());
        if (lost == null || !lost.from.equals(to.getUUID())) return;
        if (lost.until < who.level().getGameTime()) LOST.remove(who.getUUID());
        else if (who.distanceTo(to) > TOUCH) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) { LOST.clear(); }
}
