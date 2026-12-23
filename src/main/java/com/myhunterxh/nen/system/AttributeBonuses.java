package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hatsu.HatsuImpact;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mini bonificaciones de los atributos que necesitan recordar algo entre golpes (esquiva, crítico tras esquivar,
 * aviso de espalda) y el entrenamiento que ocurre cada segundo. Todo en servidor; el estado es de segundos, así
 * que no se guarda.
 */
public final class AttributeBonuses {

    private AttributeBonuses() {}

    /** Recarga de sobrevivir a un golpe mortal. Va con los cooldowns del jugador, que sí se guardan. */
    private static final String LAST_BREATH = "attr_last_breath";
    /** Ren sin recarga: una vez por combate (el prefijo hace que se libere al acabar la pelea). */
    private static final String INSTANT_REN = "attr_instant_ren";

    private static final class State {
        long swingTime = -1;
        int swingTarget = -1;
        float swingCharge;
        long dodgeUntil, dodgeReady, critUntil, alertReady;
        Vec3 lastPos;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State of(ServerPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), id -> new State());
    }

    public static void forget(ServerPlayer p) {
        STATES.remove(p.getUUID());
    }

    private static long now(ServerPlayer p) {
        return p.serverLevel().getGameTime();
    }

    // ── Golpe de verdad ───────────────────────────────────────────────────────
    // Muchos Hatsus hacen daño con la misma fuente que un puñetazo. Para no confundirlos se apunta el golpe
    // cuando el jugador ataca y se reconoce al llegar el daño, en el mismo tick.

    public static void onSwing(ServerPlayer p, int targetId, float charge) {
        State s = of(p);
        s.swingTime = now(p);
        s.swingTarget = targetId;
        s.swingCharge = charge;
    }

    public static boolean isMelee(LivingEntity attacker, LivingEntity target, DamageSource source) {
        if (!(attacker instanceof ServerPlayer p) || source.getDirectEntity() != attacker) return false;
        if (HatsuTechnique.isCasting()) return false;
        State s = STATES.get(p.getUUID());
        return s != null && s.swingTime == now(p) && s.swingTarget == target.getId();
    }

    /** True si el golpe iba cargado: aporrear el botón no entrena. */
    public static boolean isCharged(ServerPlayer p) {
        return of(p).swingCharge > 0.8F;
    }

    // ── Fuerza ────────────────────────────────────────────────────────────────

    /** Fuerza 30: los puños empujan más. */
    public static void pushTarget(LivingEntity attacker, LivingEntity target) {
        Vec3 dir = target.position().subtract(attacker.position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1.0E-4) return;
        double kb = NenConfig.COMMON.attrPunchPush.get();
        dir = dir.normalize();
        target.push(dir.x * kb, 0.08, dir.z * kb);
        target.hurtMarked = true;
    }

    /** Fuerza 60: el Ko agrieta el suelo y alcanza a los enemigos de alrededor. */
    public static void crackGround(ServerPlayer p, LivingEntity target) {
        ServerLevel level = p.serverLevel();
        HatsuImpact.shockwave(level, target.position());
        double radius = NenConfig.COMMON.attrKoCrackRadius.get();
        float damage = NenConfig.COMMON.attrKoCrackDamage.get().floatValue();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(radius),
                e -> e != p && e != target && e.isAlive() && isHostileTo(e, p))) {
            e.hurtServer(level, p.damageSources().indirectMagic(p, p), damage);
        }
    }

    /** Los PNJ del mod no son {@code Enemy}: cuentan si van a por el jugador. */
    private static boolean isHostileTo(LivingEntity e, ServerPlayer p) {
        return e instanceof net.minecraft.world.entity.monster.Enemy
                || (e instanceof Mob mob && mob.getTarget() == p);
    }

    // ── Agilidad ──────────────────────────────────────────────────────────────

    /** Esquiva con doble toque. {@code side}: -1 izquierda, 1 derecha, 0 atrás. */
    public static void dodge(ServerPlayer p, INenCapability cap, int side) {
        NenConfig cfg = NenConfig.COMMON;
        if (!cfg.attrDodgeEnabled.get() || !cap.isNenActivated() || p.isPassenger() || p.isSpectator()) return;
        if (!HunterAttributes.has(cap, HunterAttribute.AGILIDAD, 2) || NenCombat.isLockedOut(cap)) return;
        State s = of(p);
        long t = now(p);
        if (t < s.dodgeReady || !cap.consumeAura(cfg.attrDodgeAura.get().floatValue(), false)) return;

        double yaw = Math.toRadians(p.getYRot());
        Vec3 dir = side == 0
                ? new Vec3(Math.sin(yaw), 0, -Math.cos(yaw))
                : new Vec3(-side * Math.cos(yaw), 0, -side * Math.sin(yaw));
        double speed = cfg.attrDodgeSpeed.get();
        p.setDeltaMovement(dir.x * speed, p.onGround() ? 0.22 : Math.max(0.0, p.getDeltaMovement().y), dir.z * speed);
        p.hurtMarked = true;
        s.dodgeReady = t + cfg.attrDodgeCooldown.get();
        s.dodgeUntil = t + cfg.attrDodgeWindow.get();
        p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.1, p.getZ(), 6, 0.2, 0.05, 0.2, 0.02);
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("entity.player.attack.sweep"),
                SoundSource.PLAYERS, 0.5F, 1.8F);
    }

    /** True si el golpe falla porque el jugador está esquivando. Entrena y prepara el crítico. */
    public static boolean evades(LivingEntity target, DamageSource source) {
        if (!(target instanceof ServerPlayer p) || !(source.getEntity() instanceof LivingEntity) || source.getEntity() == p) {
            return false;
        }
        State s = STATES.get(p.getUUID());
        if (s == null || now(p) > s.dodgeUntil) return false;
        INenCapability cap = NenCapabilityProvider.get(p);
        s.dodgeUntil = 0; // una esquiva, un golpe
        if (HunterAttributes.has(cap, HunterAttribute.AGILIDAD, 3)) {
            s.critUntil = now(p) + NenConfig.COMMON.attrDodgeCritTicks.get();
        }
        HunterAttributes.train(p, cap, HunterAttribute.AGILIDAD, NenConfig.COMMON.attrEffortDodge.get());
        p.displayClientMessage(Component.translatable("attribute.myhunterxh.dodged"), true);
        return true;
    }

    /** Agilidad 90: multiplicador del golpe tras esquivar. Se gasta al usarlo. */
    public static float consumeDodgeCrit(ServerPlayer p) {
        State s = STATES.get(p.getUUID());
        if (s == null || now(p) > s.critUntil) return 1.0F;
        s.critUntil = 0;
        p.serverLevel().sendParticles(ParticleTypes.CRIT, p.getX(), p.getEyeY(), p.getZ(), 10, 0.4, 0.3, 0.4, 0.2);
        return NenConfig.COMMON.attrDodgeCrit.get().floatValue();
    }

    // ── Resistencia y Aura ────────────────────────────────────────────────────

    /** Resistencia 60: un golpe mortal te deja a 1 de vida. True si le ha salvado. */
    public static boolean lastBreath(ServerPlayer p, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false; // vacío y /kill
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!cap.isNenUnlocked() || !HunterAttributes.has(cap, HunterAttribute.RESISTENCIA, 2)
                || cap.getHatsuCooldown(LAST_BREATH) > 0) {
            return false;
        }
        cap.setHatsuCooldown(LAST_BREATH, NenConfig.COMMON.attrLastBreathTicks.get());
        p.setHealth(1.0F);
        p.invulnerableTime = 20;
        p.displayClientMessage(Component.translatable("attribute.myhunterxh.last_breath"), true);
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("item.totem.use"),
                SoundSource.PLAYERS, 0.6F, 0.7F);
        return true;
    }

    /** Aura 90: Ren sin recarga, una vez por combate. True si se puede usar ahora (y lo gasta). */
    public static boolean useInstantRen(INenCapability cap) {
        return HunterAttributes.has(cap, HunterAttribute.AURA, 3)
                && com.myhunterxh.hatsu.custom.CustomHatsuCast.useOncePerCombat(cap, INSTANT_REN);
    }

    // ── Cada segundo ──────────────────────────────────────────────────────────

    public static void tickSecond(ServerPlayer p, INenCapability cap) {
        NenConfig cfg = NenConfig.COMMON;
        boolean onOwnFeet = !p.isPassenger() && !p.getAbilities().flying && !p.isFallFlying();
        if (ranThisSecond(p) && cap.isNenActivated() && p.isSprinting() && onOwnFeet) {
            HunterAttributes.train(p, cap, HunterAttribute.AGILIDAD, cfg.attrEffortRun.get());
        }
        if (cap.getActiveTechnique() == NenTechnique.REN) {
            HunterAttributes.train(p, cap, HunterAttribute.AURA, cfg.attrEffortRen.get());
        }
        if (cap.isEnActive() || cap.getGyoActiveTicks() > 0) {
            HunterAttributes.train(p, cap, HunterAttribute.PERCEPCION, cfg.attrEffortPerceive.get());
        }
        HunterAttributes.refreshPoints(p, cap);
        if (cap.isNenActivated() && HunterAttributes.has(cap, HunterAttribute.PERCEPCION, 3)) warnBehind(p);
    }

    /**
     * True si ha avanzado de verdad desde el segundo anterior. Se compara la posición a mano porque la de un
     * jugador la mueve el cliente entre ticks: dentro del tick siempre parece quieto. Un salto enorme es un
     * teletransporte y no cuenta.
     */
    private static boolean ranThisSecond(ServerPlayer p) {
        State s = of(p);
        Vec3 before = s.lastPos;
        s.lastPos = p.position();
        if (before == null) return false;
        double d = before.subtract(s.lastPos).horizontalDistanceSqr();
        return d > 4.0 && d < 900.0;
    }

    /** Percepción 90: avisa de quien va a por ti sin que lo veas. */
    private static void warnBehind(ServerPlayer p) {
        State s = of(p);
        if (now(p) < s.alertReady) return;
        Vec3 look = p.getLookAngle();
        double r = NenConfig.COMMON.attrBackAlertRadius.get();
        for (Mob mob : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(r),
                m -> m.isAlive() && m.getTarget() == p)) {
            if (mob.position().subtract(p.position()).normalize().dot(look) > -0.2) continue;
            s.alertReady = now(p) + 60;
            p.displayClientMessage(Component.translatable("attribute.myhunterxh.behind", mob.getDisplayName()), true);
            p.playNotifySound(ModSounds.vanilla("block.note_block.bell"), SoundSource.PLAYERS, 0.8F, 0.6F);
            return;
        }
    }
}
