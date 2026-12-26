package com.myhunterxh.nen.system;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.nen.mau.MauEffects;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Lo que los sentidos y la voluntad de un enemigo dan de sí. En Minecraft, cegar o confundir a un mob no le hace nada: aquí el
 * ciego pierde a quien no tenga encima, el confundido se lía con el que tenga al lado y el controlado pelea para quien le clavó
 * la aguja. Con los jefes no funciona nada de esto.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class MobMinds {

    /** A esta distancia te nota cualquiera, aunque no te vea. */
    private static final double TOUCH = 3.0;

    private static final Map<UUID, Grip> GRIPS = new HashMap<>();

    private MobMinds() {}

    private static boolean immune(LivingEntity e) {
        return e instanceof NenMentor mentor && mentor.isBoss();
    }

    // ── Aguja y confusión ─────────────────────────────────────────────────────

    /** Lo que mueve a un enemigo que no es dueño de sí mismo. Sin amo, pega a cualquiera menos a un jugador. */
    private static final class Grip implements MauEffects.Active {

        private final Mob mob;
        @Nullable private final ServerPlayer master;
        private int left;

        private Grip(Mob mob, @Nullable ServerPlayer master, int ticks) {
            this.mob = mob;
            this.master = master;
            this.left = ticks;
        }

        private boolean accepts(LivingEntity e) {
            if (e == mob || e instanceof Player && master == null) return false;
            if (master == null) return true;
            Grip other = GRIPS.get(e.getUUID());
            return !Aim.friend(master, e) && Aim.hostile(e) && (other == null || other.master != master);
        }

        private void seek() {
            mob.setTarget(mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(master == null ? 8 : 16),
                            e -> e.isAlive() && !(e instanceof Player) && accepts(e) && mob.hasLineOfSight(e)).stream()
                    .min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null));
        }

        @Override
        public boolean tick() {
            if (GRIPS.get(mob.getUUID()) != this) return false; // otra aguja más reciente
            if (--left <= 0 || !mob.isAlive() || mob.isRemoved()) {
                GRIPS.remove(mob.getUUID());
                if (mob.isAlive()) mob.setTarget(null);
                return false;
            }
            LivingEntity now = mob.getTarget();
            if (left % 10 == 0 && (now == null || !now.isAlive() || !accepts(now))) seek();
            return true;
        }

        @Override
        public void close() { GRIPS.remove(mob.getUUID(), this); }
    }

    private static void grip(Mob mob, @Nullable ServerPlayer master, int ticks) {
        Grip grip = new Grip(mob, master, ticks);
        GRIPS.put(mob.getUUID(), grip);
        mob.setTarget(null);
        mob.getNavigation().stop();
        grip.seek();
        MauEffects.add(grip);
    }

    /** Pelea para ti un rato: va a por tus enemigos y a ti no te toca. False si es un jefe o tiene más vida que {@code maxHealth}. */
    public static boolean puppet(ServerPlayer master, Mob mob, int ticks, float maxHealth) {
        if (immune(mob) || mob.getMaxHealth() > maxHealth) return false;
        grip(mob, master, ticks);
        mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false));
        return true;
    }

    /** ¿No es dueño de sí mismo ahora? */
    public static boolean isHeld(LivingEntity e) { return GRIPS.containsKey(e.getUUID()); }

    /** ¿Lo tiene controlado ese jugador? */
    public static boolean isPuppetOf(ServerPlayer master, LivingEntity e) {
        Grip grip = GRIPS.get(e.getUUID());
        return grip != null && grip.master == master;
    }

    // ── Sentidos ──────────────────────────────────────────────────────────────

    private static boolean isBlind(LivingEntity e) {
        return e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS);
    }

    @SubscribeEvent
    public static void onChangeTarget(final LivingChangeTargetEvent event) {
        LivingEntity who = event.getEntity(), to = event.getNewAboutToBeSetTarget();
        if (to == null || who.level().isClientSide() || immune(who)) return;
        Grip grip = GRIPS.get(who.getUUID());
        boolean unseen = (isBlind(who) || to.hasEffect(ModEffects.TRUE_INVISIBILITY)) && who.distanceTo(to) > TOUCH;
        if (unseen || grip != null && !grip.accepts(to)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEffect(final MobEffectEvent.Added event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || immune(mob)) return;
        MobEffectInstance added = event.getEffectInstance();
        if (added == null) return;
        Holder<MobEffect> effect = added.getEffect();
        if (effect.equals(MobEffects.CONFUSION)) {
            // Una confusión no le quita la presa a quien ya lo controla.
            if (!GRIPS.containsKey(mob.getUUID())) grip(mob, null, added.getDuration());
        } else if (effect.equals(MobEffects.BLINDNESS) || effect.equals(MobEffects.DARKNESS)) {
            if (mob.getTarget() != null && mob.distanceTo(mob.getTarget()) > TOUCH) forget(mob);
        }
    }

    private static void forget(Mob mob) {
        mob.setTarget(null);
        mob.getNavigation().stop();
    }

    /** Quien te estuviera persiguiendo te pierde la pista. Devuelve a cuántos has despistado. */
    public static int shakeOff(ServerPlayer p, double range) {
        int lost = 0;
        for (LivingEntity e : Aim.near(p, range)) {
            if (e instanceof Mob mob && mob.getTarget() == p && !immune(mob)) {
                forget(mob);
                lost++;
            }
        }
        return lost;
    }
}
