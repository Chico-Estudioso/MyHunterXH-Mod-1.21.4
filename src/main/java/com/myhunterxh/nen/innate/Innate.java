package com.myhunterxh.nen.innate;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.CastAnim;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuMastery;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.TwoStep;
import com.myhunterxh.hatsu.element.Element;
import com.myhunterxh.hatsu.element.Elements;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.RivalSheets;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.particle.GlowParticleOptions;
import com.myhunterxh.particle.WaveParticleOptions;
import com.myhunterxh.quimera.Preps;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Lo que hacen las habilidades natas. Único sitio con sus reglas: los paquetes de lanzamiento solo preguntan
 * {@link #boost} antes y avisan con {@link #afterCast} después.
 */
public final class Innate {

    /** Recarga de la tecla de la habilidad. Viaja con las de los Hatsus. */
    public static final String COOLDOWN = "innata";
    /** Pulso perfecto: descanso hasta el siguiente latido que cuenta. */
    public static final String REST = "innata_descanso";
    /** Pulso perfecto: mientras dura, todos los latidos cuentan. */
    public static final String OPEN = "innata_abierta";
    /** Ojos encendidos: mientras dura, los seis tipos son propios. */
    public static final String EYES = "innata_ojos";
    /** Hilo de vida: descanso del nudo que sujeta a quien cae. */
    public static final String KNOT = "innata_nudo";

    private Innate() {}

    private static NenConfig cfg() { return NenConfig.COMMON; }

    /** Valor del dial {@code i} de la habilidad de este jugador. */
    public static double value(INenCapability cap, int i) {
        InnateBuild build = cap.innate().build();
        return build == null ? 0.0 : cfg().innateDial(build.ability(), i, build.levels()[i]);
    }

    /** Por qué no responde ahora (clave de idioma), o null si responde. */
    public static String blocked(LivingEntity who, INenCapability cap) {
        InnateState state = cap.innate();
        if (cap.fusion().pair() != null) return "fusion.myhunterxh.innate_asleep"; // ocupa su sitio
        if (state.build() == null) return "innate.myhunterxh.none";
        if (state.has(InnateOath.MANOS_VACIAS) && !who.getMainHandItem().isEmpty()) return "innate.myhunterxh.blocked.hands";
        if (state.has(InnateOath.AL_LIMITE) && who.getHealth() > who.getMaxHealth() * cfg().oathEdge.get()) {
            return "innate.myhunterxh.blocked.edge";
        }
        return null;
    }

    static boolean works(LivingEntity who, INenCapability cap, InnateAbility ability) {
        return cap.innate().is(ability) && blocked(who, cap) == null;
    }

    // ── Al lanzar una técnica ─────────────────────────────────────────────────

    /** Lo que la habilidad le hace a la técnica que está a punto de salir. */
    public record Boost(float cost, float damage, boolean onBeat) {
        static final Boost NONE = new Boost(1.0F, 1.0F, false);
    }

    /** Multiplicador fijo del coste de esa técnica: el que se puede enseñar antes de lanzar. */
    public static float costMult(LivingEntity who, INenCapability cap, HatsuTechnique tech) {
        if (works(who, cap, InnateAbility.ELEMENTO)) return (float) Math.max(0.0, 1.0 - value(cap, 0) / 100.0);
        // Con los ojos encendidos, ningún tipo es ajeno: se descuenta lo que el hexágono hubiera subido.
        if (works(who, cap, InnateAbility.OJOS) && ScarletEyes.isLit(cap)) {
            return 1.0F / (cap.getNenType().costMultiplier(tech.type()) * Preps.costMult(cap, tech.type()));
        }
        return 1.0F;
    }

    /** Multiplicador fijo del daño de esa técnica: lo que afilan los ojos encendidos a las de otro tipo. */
    public static float damageMult(LivingEntity who, INenCapability cap, HatsuTechnique tech) {
        return works(who, cap, InnateAbility.OJOS) && ScarletEyes.isLit(cap) && tech.type() != cap.getNenType()
                ? 1.0F + (float) value(cap, 1) / 100.0F : 1.0F;
    }

    public static Boost boost(ServerPlayer p, INenCapability cap, HatsuTechnique tech) {
        if (works(p, cap, InnateAbility.PULSO) && isPulseReady(cap)) {
            // El latido se juzga con el reloj del jugador, no con el del servidor: el aviso tarda en llegar.
            long pressed = p.serverLevel().getGameTime() - Math.min(20, Math.round(p.connection.latency() / 50.0F));
            if (beatDistance(pressed) <= value(cap, 0)) return new Boost(0.0F, 1.0F + (float) value(cap, 1) / 100.0F, true);
        }
        float cost = costMult(p, cap, tech), damage = damageMult(p, cap, tech);
        return cost == 1.0F && damage == 1.0F ? Boost.NONE : new Boost(cost, damage, false);
    }

    /** La técnica ha salido. */
    public static void afterCast(ServerPlayer p, INenCapability cap, Boost boost) {
        if (!boost.onBeat()) return;
        if (cap.getHatsuCooldown(OPEN) <= 0) cap.setHatsuCooldown(REST, (int) Math.round(value(cap, 2) * 20));
        ServerLevel level = p.serverLevel();
        level.sendParticles(new WaveParticleOptions(InnateAbility.PULSO.color() & 0xFFFFFF, 3.5F, true),
                p.getX(), p.getY() + 0.1, p.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.0F, 1.8F);
        p.displayClientMessage(Component.translatable("innate.myhunterxh.pulso.hit"), true);
    }

    // ── Pulso perfecto ────────────────────────────────────────────────────────

    public static boolean isPulseReady(INenCapability cap) {
        return cap.getHatsuCooldown(REST) <= 0 || cap.getHatsuCooldown(OPEN) > 0;
    }

    /** Ticks hasta el latido más cercano, antes o después. */
    public static long beatDistance(long gameTime) {
        int period = cfg().pulsePeriod.get();
        long phase = Math.floorMod(gameTime, (long) period);
        return Math.min(phase, period - phase);
    }

    // ── Señor del elemento ────────────────────────────────────────────────────

    /** Un Hatsu del jugador acaba de dar a alguien: deja la huella de su elemento. */
    public static void onHit(ServerPlayer p, INenCapability cap, LivingEntity target, DamageSource source) {
        if (target == p || !works(p, cap, InnateAbility.ELEMENTO)) return;
        if (!HatsuTechnique.isCasting() && !(source.getDirectEntity() instanceof NenProjectile)) return;
        ElementAffinity element = cap.innate().build().element();
        mark(p, target, element, (int) Math.round(value(cap, 1) * 20));
        if (!HatsuTechnique.casting().equals(Elements.SOURCE)) Elements.touch(p, target, Element.of(element));
    }

    private static void mark(ServerPlayer p, LivingEntity target, ElementAffinity element, int ticks) {
        switch (element) {
            case FUEGO -> target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), ticks));
            case AGUA -> {
                target.clearFire();
                effect(target, MobEffects.WEAKNESS, ticks, 0);
                effect(target, MobEffects.MOVEMENT_SLOWDOWN, ticks, 0);
            }
            case HIELO -> effect(target, MobEffects.MOVEMENT_SLOWDOWN, ticks, 2);
            case RAYO -> effect(target, MobEffects.MOVEMENT_SLOWDOWN, Math.max(5, ticks / 3), 6);
            case TIERRA -> effect(target, MobEffects.WEAKNESS, ticks, 1);
            case VIENTO -> {
                Vec3 away = target.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                double force = 0.15 + ticks / 200.0;
                target.push(away.x * force, 0.25 + force / 2, away.z * force);
                target.hurtMarked = true;
            }
            case VENENO -> effect(target, MobEffects.POISON, ticks, 0);
            default -> { }
        }
        p.serverLevel().sendParticles(particle(element), target.getX(), target.getY(0.5), target.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
    }

    private static void effect(LivingEntity target, net.minecraft.core.Holder<MobEffect> effect, int ticks, int level) {
        if (ticks > 0) target.addEffect(new MobEffectInstance(effect, ticks, level));
    }

    private static ParticleOptions particle(ElementAffinity element) {
        return switch (element) {
            case FUEGO -> ParticleTypes.FLAME;
            case AGUA -> ParticleTypes.SPLASH;
            case HIELO -> ParticleTypes.SNOWFLAKE;
            case RAYO -> ParticleTypes.ELECTRIC_SPARK;
            case VIENTO -> ParticleTypes.CLOUD;
            default -> new GlowParticleOptions(element.getColor(), 0.6F);
        };
    }

    // ── Devorador ─────────────────────────────────────────────────────────────

    /** Ha vencido a alguien: si tenía Nen, lo absorbe. */
    public static void onKill(ServerPlayer p, INenCapability cap, LivingEntity victim) {
        if (!works(p, cap, InnateAbility.DEVORADOR)) return;
        NenType type = nenOf(victim);
        if (type == null) return;

        int[] theirs = RivalSheets.values(victim);
        int best = 0;
        for (int i = 1; i < theirs.length; i++) if (theirs[i] > theirs[best]) best = i;
        // Por el tope diario, como cualquier entrenamiento: comer rivales flojos no da una fortuna.
        HunterAttributes.train(p, cap, HunterAttribute.byIndex(best), (int) Math.round(value(cap, 0)));
        cap.addAura((float) (cap.getMaxAura() * value(cap, 2) / 100.0));

        InnateState state = cap.innate();
        // La técnica guardada no se pisa sola: para cambiarla hay que rematar agachado.
        if (state.devoured().isEmpty() || p.isShiftKeyDown()) {
            HatsuTechnique taken = techniqueOf(p, victim, type);
            if (taken != null) {
                state.setDevoured(taken.id(), (int) Math.round(value(cap, 1)));
                p.displayClientMessage(Component.translatable("innate.myhunterxh.devorador.took",
                        Component.translatable(taken.nameKey()), state.devouredUses()), true);
            }
        }
        thread(p.serverLevel(), victim, p, type.getColor());
        p.level().playSound(null, p.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    /** Un hilo de aura de uno a otro. */
    static void thread(ServerLevel level, LivingEntity a, LivingEntity b, int color) {
        Vec3 from = a.getBoundingBox().getCenter(), path = b.getBoundingBox().getCenter().subtract(from);
        for (int i = 0; i <= 12; i++) {
            Vec3 at = from.add(path.scale(i / 12.0));
            level.sendParticles(new GlowParticleOptions(color, 0.5F), at.x, at.y, at.z, 2, 0.1, 0.1, 0.1, 0);
        }
    }

    /** Tipo de Nen de un rival, o null si no usa Nen. A los jugadores ni se les devora ni se les roba. */
    static NenType nenOf(LivingEntity victim) {
        if (victim instanceof Player) return null;
        if (victim instanceof NenMentor mentor) return mentor.getMentorType();
        INenCapability cap = NenCapabilityProvider.getOrNull(victim);
        return cap != null && cap.isNenUnlocked() && cap.getNenType() != NenType.UNKNOWN ? cap.getNenType() : null;
    }

    /** Una técnica suya: de las que enseña, si es alguien con nombre; si no, una de su tipo y de su altura. */
    static HatsuTechnique techniqueOf(ServerPlayer p, LivingEntity victim, NenType type) {
        List<HatsuTechnique> known;
        if (victim instanceof NenMentor mentor) {
            known = mentor.getTaughtTechniqueIds().stream().map(HatsuRegistry::get)
                    .filter(t -> t != null && canDevour(t)).toList();
        } else {
            int level = NenCapabilityProvider.get(victim).getHunterLevel();
            MentorRank top = level >= NenProgression.levelFromXp(HunterRank.STAR_3.getXpThreshold()) ? MentorRank.AVANZADO : MentorRank.PRINCIPIANTE;
            known = HatsuRegistry.all().stream().filter(t -> t.type() == type && t.rank().ordinal() <= top.ordinal()
                    && canDevour(t)).toList();
        }
        return known.isEmpty() ? null : known.get(p.getRandom().nextInt(known.size()));
    }

    /** Las que se mantienen no caben en un solo uso, y copiar una copia no tiene sentido. */
    private static boolean canDevour(HatsuTechnique tech) {
        return tech.castMode() != HatsuCastMode.CHANNELED && !"nen_copy".equals(tech.id());
    }

    private static boolean castDevoured(ServerPlayer p, INenCapability cap) {
        InnateState state = cap.innate();
        HatsuTechnique tech = HatsuRegistry.get(state.devoured());
        if (tech == null) {
            p.displayClientMessage(Component.translatable("innate.myhunterxh.devorador.empty"), true);
            return false;
        }
        return castKept(p, cap, tech, 1.0F, () -> {
            state.setDevoured(tech.id(), state.devouredUses() - 1);
            cap.setHatsuCooldown(COOLDOWN, cfg().devourSeconds.get() * 20);
        });
    }

    /** Lanza una técnica que no es suya. {@code spent} se llama cuando ya ha salido del todo, no al prepararla. */
    static boolean castKept(ServerPlayer p, INenCapability cap, HatsuTechnique tech, float costMult, Runnable spent) {
        boolean secondTap = TwoStep.isArmed(p, cap, tech.id());
        float cost = secondTap ? 0.0F : tech.realCost(cap) * costMult;
        if (cap.getCurrentAura() < cost) {
            p.displayClientMessage(Component.translatable("nen.myhunterxh.fail.aura"), true);
            return false;
        }
        Stances.wake(p, cap);
        boolean done;
        HatsuTechnique.beginCast(HatsuTechnique.auraScale(cap.getMaxAura()));
        HatsuTechnique.beginPrimeCheck(secondTap);
        try {
            done = tech.isChargeable() ? tech.executeCharged(p, cap, 0.5F) : tech.execute(p, cap);
        } finally {
            HatsuTechnique.endCast();
        }
        if (!done) return false; // la técnica ya ha dicho por qué
        cap.consumeAura(cost, false);
        HatsuMastery.spent(cap, tech.id());
        CastAnim.release(p, tech);
        if (HatsuTechnique.consumePrimed() || tech.isPrimedAfterCast(p, cap)) {
            // De dos toques: el primero solo la prepara, y la misma tecla la remata.
            TwoStep.arm(p, cap, tech, HatsuTechnique.consumePrimedTarget());
            return true;
        }
        if (tech.id().equals(cap.getPrimedHatsu())) TwoStep.disarm(p, cap);
        spent.run();
        return true;
    }

    // ── La tecla ──────────────────────────────────────────────────────────────

    /** El jugador ha pulsado la tecla de su habilidad nata. */
    public static void use(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!cap.isNenUnlocked() || !p.isAlive() || p.isSpectator()) return;
        String why = blocked(p, cap);
        if (why == null && NenCombat.isLockedOut(cap)) {
            p.displayClientMessage(Component.translatable("nen.myhunterxh.fail.collapse", (cap.getCollapseLockout() + 19) / 20), true);
            return;
        }
        if (why != null) {
            p.displayClientMessage(Component.translatable(why), true);
            return;
        }
        int left = cap.getHatsuCooldown(COOLDOWN);
        if (left > 0 && !ThiefHand.wantsToSteal(p, cap)) {
            p.displayClientMessage(Component.translatable("nen.myhunterxh.fail.cooldown", (left + 19) / 20), true);
            return;
        }
        boolean used = switch (cap.innate().ability()) {
            case DEVORADOR -> castDevoured(p, cap);
            case ELEMENTO -> burst(p, cap);
            case PULSO -> openPulse(p, cap);
            case OJOS -> ScarletEyes.light(p, cap);
            case LADRONA -> ThiefHand.use(p, cap);
            case HILO -> LifeThread.sew(p, cap);
            case SANGRE -> AssassinBlood.hide(p, cap);
        };
        if (used) NenCapabilityProvider.sync(p);
    }

    private static boolean burst(ServerPlayer p, INenCapability cap) {
        Stances.wake(p, cap);
        ElementAffinity element = cap.innate().build().element();
        ServerLevel level = p.serverLevel();
        double radius = cfg().elementRadius.get();
        float damage = (float) value(cap, 2);
        HatsuTechnique.beginCast(1.0F); // cuenta como Hatsu: así deja también la huella
        try {
            for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius),
                    e -> e != p && e.isAlive() && !e.isAlliedTo(p) && e.distanceTo(p) <= radius)) {
                foe.hurt(p.damageSources().playerAttack(p), damage);
            }
        } finally {
            HatsuTechnique.endCast();
        }
        level.sendParticles(new WaveParticleOptions(element.getColor(), (float) radius, true),
                p.getX(), p.getY() + 0.1, p.getZ(), 1, 0, 0, 0, 0);
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            level.sendParticles(particle(element), p.getX() + Math.cos(a) * radius * 0.6, p.getY() + 0.4,
                    p.getZ() + Math.sin(a) * radius * 0.6, 3, 0.4, 0.4, 0.4, 0.05);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 1.5F);
        cap.setHatsuCooldown(COOLDOWN, cfg().elementSeconds.get() * 20);
        return true;
    }

    private static boolean openPulse(ServerPlayer p, INenCapability cap) {
        cap.setHatsuCooldown(OPEN, cfg().pulseOpenSeconds.get() * 20);
        cap.setHatsuCooldown(COOLDOWN, cfg().pulseSeconds.get() * 20);
        p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5F, 1.4F);
        p.displayClientMessage(Component.translatable("innate.myhunterxh.pulso.open"), true);
        return true;
    }

    /** Sangre de asesino: lo que se multiplica un golpe por no verlo venir, o 1. */
    public static float opening(ServerPlayer p, INenCapability cap, LivingEntity target) { return AssassinBlood.opening(p, cap, target); }

    // ── El Hatsu dormido ──────────────────────────────────────────────────────

    /** Una vez por segundo: el amanecer de los ojos y el Hatsu que sobrevivió, que despierta al volver a tener rango para él. */
    public static boolean tickSecond(ServerPlayer p, INenCapability cap) {
        return ScarletEyes.dawn(p, cap) | wake(p, cap);
    }

    private static boolean wake(ServerPlayer p, INenCapability cap) {
        InnateState state = cap.innate();
        if (state.dormantHatsu().isEmpty() || cap.getHunterRank().ordinal() < HunterRank.STAR_2.ordinal()) return false;
        state.setDormantHatsu("");
        p.sendSystemMessage(Component.translatable("innate.myhunterxh.dormant.awake"));
        p.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.4F);
        return true;
    }
}
