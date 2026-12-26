package com.myhunterxh.entity;

import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.Dust;
import com.myhunterxh.hatsu.HatsuImpact;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.NenImpact;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.in.Prick;
import com.myhunterxh.nen.in.Unseen;
import com.myhunterxh.particle.AuraParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Proyectil de aura de Nen: bola de aura que vuela dejando una <b>estela de aura</b> del color del
 * tipo de Nen del lanzador y golpea con la firma de impacto de ese tipo ({@link NenImpact}).
 * Configurable como recto, <b>teledirigido</b> (homing), <b>perforante</b> (pierce) o con
 * <b>gravedad</b>, de modo que un solo entity sirve para muchos arquetipos de Hatsu (adaptacion del
 * concepto de proyectil magico de Iron's Spells &amp; Spellbooks, MIT — clase y nombre propios, sin
 * copiar codigo ni recursos). Color sincronizado; dano/dueno/comportamiento autoritativos en servidor.
 */
public class NenProjectile extends Projectile implements GeoEntity {

    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(NenProjectile.class, EntityDataSerializers.INT);
    /** Forma 3D del proyectil (elige el modelo GeckoLib): "orb" (por defecto), "disc", "bomb", "dart". */
    private static final EntityDataAccessor<String> DATA_SHAPE =
            SynchedEntityData.defineId(NenProjectile.class, EntityDataSerializers.STRING);
    /** Escala visual del modelo 3D (1.0 = normal). La usan los proyectiles cargados para salir más grandes. */
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(NenProjectile.class, EntityDataSerializers.FLOAT);

    /** Se puede devolver de un golpe (balones de Razor). El cliente lo necesita para poder apuntarle. */
    private static final EntityDataAccessor<Boolean> DATA_RETURNABLE =
            SynchedEntityData.defineId(NenProjectile.class, EntityDataSerializers.BOOLEAN);

    /** Lanzado con In: no lo ve quien no mire con Gyo o con En. */
    private static final EntityDataAccessor<Boolean> DATA_HIDDEN =
            SynchedEntityData.defineId(NenProjectile.class, EntityDataSerializers.BOOLEAN);

    // Modelo 3D GeckoLib (orbe de aura): gira y late en bucle.
    private static final RawAnimation SPIN = RawAnimation.begin().thenLoop("spin");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /** Vida maxima en ticks: si no impacta, se disipa (evita proyectiles eternos). */
    private static final int MAX_LIFE = 80;

    private float damage = 6.0F;
    private boolean impactCrater = false;
    private int craterRadius = 0; // si > 0, cratere de radio explicito al impactar (en vez de blast)
    private int impactWitherTicks = 0; // si > 0, aplica Wither a los seres cercanos al impacto
    private double impactWitherRadius = 0.0;
    private NenType nenType = NenType.UNKNOWN;

    // Comportamiento opcional.
    private boolean homing = false;
    private double homingRange = 16.0;
    private double homingStrength = 0.25; // 0..1 (cuanto corrige el rumbo por tick)
    private boolean gravity = false;
    private int pierce = 0; // golpes extra antes de disiparse
    private float lifesteal = 0.0F; // fraccion del dano que cura al dueno (0..1)
    private float lifestealMost = 0.0F; // y como mucho esto por golpe
    private float splashDamage = 0.0F; // lo que reciben los de alrededor de donde da
    private double splashRadius = 0.0;
    private boolean volley = false; // parte de una ráfaga: cada bola cuenta aunque lleguen a la vez
    private boolean harmless = false; // ni daña ni deja huella
    private boolean fromBoss = false; // no deja huella en la arena ni toca a quien lo lanza
    private Consumer<LivingEntity> onStrike; // qué hace al dar, en vez de su daño
    private Consumer<LivingEntity> onReturn; // qué pasa cuando alguien lo devuelve
    private boolean powerSphere = false; // estilo "esfera de poder": nucleo grande + superficie orbital
    private net.minecraft.core.particles.ParticleOptions trailAccent = null; // acento tematico de la estela
    private final String technique = HatsuTechnique.casting(); // de qué Hatsu salió
    private Set<UUID> hitEntities = new HashSet<>();

    public NenProjectile(EntityType<? extends NenProjectile> type, Level level) {
        super(type, level);
        this.noPhysics = false;
        if (!level.isClientSide && Unseen.owner() != null) this.entityData.set(DATA_HIDDEN, true);
    }

    /** Crea y lanza un proyectil recto del tipo de Nen dado desde el ojo del lanzador. */
    public static NenProjectile shoot(ServerPlayer shooter, NenType type, float damage,
                                      float speed, boolean impactCrater) {
        NenProjectile proj = new NenProjectile(ModEntities.NEN_PROJECTILE.get(), shooter.level());
        proj.setOwner(shooter);
        proj.nenType = type;
        proj.setColor(type.getColor());
        proj.damage = damage;
        proj.impactCrater = impactCrater;
        Vec3 look = shooter.getLookAngle();
        // Nace desde la mano (algo por debajo de los ojos y adelante), no desde la cara: así la bola
        // se ve salir del jugador en vez de aparecer pegada al bloque al que apunta.
        Vec3 start = shooter.getEyePosition().add(look.scale(0.5)).add(0.0, -0.25, 0.0);
        proj.setPos(start.x, start.y, start.z);
        proj.setDeltaMovement(look.scale(speed));
        shooter.level().addFreshEntity(proj);
        return proj;
    }

    /**
     * Lanza un <b>dardo</b> teledirigido (modelo 3D) del Manipulador hacia una entidad objetivo. Es un
     * refuerzo <b>visual</b> de las técnicas de aguja (daño 0): la lógica de la aguja se aplica aparte.
     */
    public static NenProjectile needleDart(ServerPlayer shooter, Entity target, int color) {
        NenProjectile proj = new NenProjectile(ModEntities.NEN_PROJECTILE.get(), shooter.level());
        proj.setOwner(shooter);
        proj.nenType = NenType.MANIPULATOR;
        proj.setColor(color);
        proj.setShape("dart");
        proj.damage = 0.0F;
        proj.setHoming(true);
        Vec3 start = shooter.getEyePosition();
        Vec3 dir = target.getBoundingBox().getCenter().subtract(start).normalize();
        proj.setPos(start.x, start.y, start.z);
        proj.setDeltaMovement(dir.scale(2.4));
        shooter.level().addFreshEntity(proj);
        return proj;
    }

    /**
     * Lanza un <b>bolt visual</b> (rayo, modelo 3D, daño 0) hacia {@code target} (o recto si es null). Es
     * un refuerzo visual de los rayos (lightning_palm / chain_lightning): el daño lo aplica el cono/cadena.
     */
    public static NenProjectile visualBolt(ServerPlayer shooter, NenType type, int color, Entity target) {
        NenProjectile proj = new NenProjectile(ModEntities.NEN_PROJECTILE.get(), shooter.level());
        proj.setOwner(shooter);
        proj.nenType = type;
        proj.setColor(color);
        proj.setShape("beam");
        proj.damage = 0.0F;
        proj.pierce = 999; // solo visual: atraviesa entidades
        Vec3 start = shooter.getEyePosition().add(shooter.getLookAngle().scale(0.4));
        Vec3 dir = target != null
                ? target.getBoundingBox().getCenter().subtract(start).normalize()
                : shooter.getLookAngle();
        proj.setPos(start.x, start.y, start.z);
        proj.setDeltaMovement(dir.scale(3.2));
        shooter.level().addFreshEntity(proj);
        return proj;
    }

    /** Bola que no hace nada al tocar: quien la lanza decide si te ha dado (balonazos de Razor). */
    public static NenProjectile trainingBall(ServerLevel level, Vec3 pos, Vec3 velocity, int color, float scale) {
        NenProjectile proj = new NenProjectile(ModEntities.NEN_PROJECTILE.get(), level);
        proj.harmless = true;
        proj.damage = 0.0F;
        proj.setColor(color);
        proj.setRenderScale(scale);
        proj.setPos(pos.x, pos.y, pos.z);
        proj.setDeltaMovement(velocity);
        level.addFreshEntity(proj);
        return proj;
    }

    /** Proyectil de un jefe: hace daño a su manera y no rompe ni quema nada. */
    public static NenProjectile bossShot(LivingEntity boss, Vec3 pos, Vec3 velocity, float damage, int color) {
        NenProjectile proj = new NenProjectile(ModEntities.NEN_PROJECTILE.get(), boss.level());
        proj.fromBoss = true;
        proj.setOwner(boss);
        proj.damage = damage;
        proj.setColor(color);
        proj.setPos(pos.x, pos.y, pos.z);
        proj.setDeltaMovement(velocity);
        boss.level().addFreshEntity(proj);
        return proj;
    }

    /** Crea un proyectil en una posicion dada con velocidad inicial (p.ej. lluvia que cae). */
    public static NenProjectile spawnAt(ServerPlayer shooter, NenType type, float damage,
                                        Vec3 pos, Vec3 velocity, boolean impactCrater) {
        NenProjectile proj = new NenProjectile(ModEntities.NEN_PROJECTILE.get(), shooter.level());
        proj.setOwner(shooter);
        proj.nenType = type;
        proj.setColor(type.getColor());
        proj.damage = damage;
        proj.impactCrater = impactCrater;
        proj.setPos(pos.x, pos.y, pos.z);
        proj.setDeltaMovement(velocity);
        shooter.level().addFreshEntity(proj);
        return proj;
    }

    // Configuracion fluida (servidor, justo tras crear el proyectil).
    public NenProjectile onStrike(Consumer<LivingEntity> action) { this.onStrike = action; return this; }

    /** Deja que se devuelva pegándole. {@code action} recibe a quien lo ha devuelto y decide adónde va ahora. */
    public NenProjectile returnable(Consumer<LivingEntity> action) {
        this.onReturn = action;
        this.entityData.set(DATA_RETURNABLE, true);
        return this;
    }

    public boolean isReturnable() { return this.entityData.get(DATA_RETURNABLE); }

    public boolean isHiddenAura() { return this.entityData.get(DATA_HIDDEN); }
    public NenProjectile setHiddenAura(boolean value) { this.entityData.set(DATA_HIDDEN, value); return this; }

    /** Cambia de dueño y de rumbo: ya no puede dar a su nuevo dueño y sí a los demás. */
    public void redirect(Entity newOwner, Vec3 velocity) {
        setOwner(newOwner);
        setHiddenAura(false);
        hitEntities.clear();
        this.tickCount = 0;
        setDeltaMovement(velocity);
        this.hasImpulse = true;
    }

    /** Una barrera se lo devuelve a quien lo lanzó. Los balones que hay que devolver a mano y las bolas de un entrenamiento, no. */
    public void bounce(ServerPlayer by) {
        if (harmless || isReturnable()) return;
        if (isHiddenAura() && !Unseen.looks(by)) return; // la barrera no devuelve lo que no se ha visto venir
        if (onStrike != null || !(getOwner() instanceof LivingEntity from)) {
            discard(); // lleva algo más que daño, o no hay a quién devolvérselo
            return;
        }
        fromBoss = false;
        impactCrater = false;
        craterRadius = 0;
        redirect(by, from.getBoundingBox().getCenter().subtract(position()).normalize().scale(Math.max(0.8, getDeltaMovement().length())));
    }

    @Override
    public boolean isPickable() { return isReturnable() || super.isPickable(); }

    /** Se le puede dar aunque no se le acierte de lleno: viene deprisa. */
    @Override
    public float getPickRadius() { return isReturnable() ? 1.1F : super.getPickRadius(); }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (!isReturnable()) return super.skipAttackInteraction(attacker);
        if (!level().isClientSide && onReturn != null && attacker != getOwner() && attacker instanceof LivingEntity who) {
            onReturn.accept(who);
        }
        return true;
    }

    public NenProjectile setHoming(boolean value) { this.homing = value; return this; }
    public NenProjectile setGravity(boolean value) { this.gravity = value; return this; }
    public NenProjectile setPierce(int hits) { this.pierce = Math.max(0, hits); return this; }
    public NenProjectile setLifesteal(float frac, float most) {
        this.lifesteal = Math.max(0.0F, Math.min(1.0F, frac));
        this.lifestealMost = most;
        return this;
    }
    /** También daña a los que haya alrededor de donde dé, en parte de su daño (1.0 = lo mismo que al primero). */
    public NenProjectile setSplash(double radius, float share) {
        this.splashRadius = Math.max(0.0, radius);
        this.splashDamage = damage * Math.max(0.0F, share);
        return this;
    }
    /** Es una de varias que salen a la vez: Minecraft ignoraría las que llegan juntas. */
    public NenProjectile setVolley(boolean value) { this.volley = value; return this; }
    /** A quien le dé uno de los dos, el otro lo atraviesa sin tocarlo. */
    public NenProjectile sharing(NenProjectile other) { this.hitEntities = other.hitEntities; return this; }
    public NenProjectile setPowerSphere(boolean value) { this.powerSphere = value; return this; }
    /** Cratere de radio explicito al impactar (sustituye al blast de config). */
    public NenProjectile setCraterRadius(int radius) { this.craterRadius = Math.max(0, radius); return this; }
    /** Fija el color de la estela/nucleo directamente (p.ej. morado del Dragón Dive). */
    public NenProjectile setColorRgb(int rgb) { setColor(rgb); return this; }
    /** Al impactar, aplica Wither (asfixia persistente) a los seres vivos dentro del radio. */
    public NenProjectile setImpactWither(int ticks, double radius) {
        this.impactWitherTicks = Math.max(0, ticks);
        this.impactWitherRadius = Math.max(0.0, radius);
        return this;
    }
    public NenProjectile setTrailAccent(net.minecraft.core.particles.ParticleOptions accent) { this.trailAccent = accent; return this; }

    public void setColor(int color) { this.entityData.set(DATA_COLOR, color); }
    public int getColor() { return this.entityData.get(DATA_COLOR); }

    /** Fija la forma 3D del proyectil (modelo GeckoLib). Devuelve this para encadenar. */
    public NenProjectile setShape(String shape) { this.entityData.set(DATA_SHAPE, shape); return this; }
    public String getShape() { return this.entityData.get(DATA_SHAPE); }

    /** Fija la escala visual del modelo (1.0 = normal). Devuelve this para encadenar. */
    public NenProjectile setRenderScale(float scale) { this.entityData.set(DATA_SCALE, Math.max(0.1F, scale)); return this; }
    public float getRenderScale() { return this.entityData.get(DATA_SCALE); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // Projectile no sobreescribe defineSynchedData (Entity la declara abstracta): no se llama a
        // super; la subclase define todos sus datos sincronizados (patron de los proyectiles vanilla).
        builder.define(DATA_COLOR, 0xFFFFFF);
        builder.define(DATA_SHAPE, "orb");
        builder.define(DATA_SCALE, 1.0F);
        builder.define(DATA_RETURNABLE, false);
        builder.define(DATA_HIDDEN, false);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (fromBoss && (entity == getOwner() || entity.getPersistentData().getBoolean(BossBrain.MINION))) return false;
        return !harmless && super.canHitEntity(entity) && !hitEntities.contains(entity.getUUID()) && !Aim.friend(getOwner(), entity);
    }

    @Override
    public void tick() {
        if (level().isClientSide) {
            fly();
            if (isHiddenAura()) com.myhunterxh.client.InSight.tremor(this);
        } else {
            Unseen.by(isHiddenAura() && getOwner() instanceof LivingEntity who ? who : null, this::fly);
        }
    }

    private void fly() {
        super.tick();

        if (!level().isClientSide) {
            if (homing) steerTowardsTarget();
            if (gravity) setDeltaMovement(getDeltaMovement().add(0.0, -0.03, 0.0));

            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                onHit(hit);
                if (isRemoved()) return;
            }
        }

        Vec3 vel = getDeltaMovement();
        setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);

        if (level() instanceof ServerLevel sl) spawnTrail(sl);

        if (!level().isClientSide && this.tickCount > MAX_LIFE) discard();
    }

    /** Corrige el rumbo hacia el ser vivo mas cercano dentro del rango (manteniendo la velocidad). */
    private void steerTowardsTarget() {
        Vec3 cur = getDeltaMovement();
        double speed = cur.length();
        if (speed < 1.0E-4) return;
        LivingEntity best = null;
        double bestSq = homingRange * homingRange;
        Entity owner = getOwner();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(homingRange), x -> x.isAlive() && !Aim.friend(owner, x)
                        && !hitEntities.contains(x.getUUID()) && x.hasLineOfSight(this))) {
            double sq = e.distanceToSqr(this);
            Vec3 to = e.getBoundingBox().getCenter().subtract(position());
            if (to.dot(cur) <= 0) continue; // solo objetivos por delante
            if (sq < bestSq) { bestSq = sq; best = e; }
        }
        if (best == null) return;
        Vec3 desired = best.getBoundingBox().getCenter().subtract(position()).normalize().scale(speed);
        Vec3 next = cur.add(desired.subtract(cur).scale(homingStrength));
        if (next.lengthSqr() > 1.0E-6) setDeltaMovement(next.normalize().scale(speed));
    }

    private void spawnTrail(ServerLevel level) {
        int color = getColor();
        if (isHiddenAura()) level.sendParticles(Dust.of(Prick.VEIL, 1.1F), getX(), getY(), getZ(), 3, 0.12, 0.12, 0.12, 0.0);
        level.sendParticles(Dust.of(color, 1.4F), getX(), getY(), getZ(), 4, 0.07, 0.07, 0.07, 0.0);
        level.sendParticles(new AuraParticleOptions(color), getX(), getY(), getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        if (powerSphere) {
            // Esfera de poder: núcleo grande + superficie de orbes; en vez del simple orbe de estela.
            spawnPowerSphere(level, color);
        } else {
            // Orbe de brillo propio del color del tipo: da el "resplandor" vistoso a la estela.
            level.sendParticles(new com.myhunterxh.particle.GlowParticleOptions(color, 0.55F),
                    getX(), getY(), getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (trailAccent != null) {
            level.sendParticles(trailAccent, getX(), getY(), getZ(), 2, 0.05, 0.05, 0.05, 0.0);
        }
    }

    /** VFX de "esfera de poder" en vuelo: un núcleo luminoso que late, una superficie de pequeños orbes
     *  distribuidos en la esfera y chispas que orbitan. Da el aspecto de una bola de energía animada. */
    private void spawnPowerSphere(ServerLevel level, int color) {
        // Núcleo grande pulsante.
        float pulse = 0.75F + 0.18F * (float) Math.sin(this.tickCount * 0.5);
        level.sendParticles(new com.myhunterxh.particle.GlowParticleOptions(color, pulse),
                getX(), getY(), getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        // Superficie: orbes repartidos uniformemente sobre una esfera alrededor del centro.
        double r = 0.42;
        for (int i = 0; i < 6; i++) {
            double a = this.random.nextDouble() * Math.PI * 2.0;
            double el = Math.acos(2.0 * this.random.nextDouble() - 1.0);
            double se = Math.sin(el);
            double ox = se * Math.cos(a) * r;
            double oy = Math.cos(el) * r;
            double oz = se * Math.sin(a) * r;
            level.sendParticles(new com.myhunterxh.particle.GlowParticleOptions(color, 0.22F),
                    getX() + ox, getY() + oy, getZ() + oz, 1, 0.0, 0.0, 0.0, 0.0);
        }
        // Chispas que saltan de la superficie de la esfera.
        if (this.tickCount % 2 == 0) {
            level.sendParticles(new com.myhunterxh.particle.SparkParticleOptions(color, 0.35F),
                    getX(), getY(), getZ(), 2, 0.3, 0.3, 0.3, 0.02);
        }
        // Rayos crepitantes que saltan alrededor de la esfera: la hacen más imponente.
        for (int a = 0; a < 2; a++) {
            spawnArc(level, color);
        }
        // Anillos orbitales que giran alrededor del orbe (estilo "carga de energía"). Cada tick se
        // dibuja un aro en un plano vertical cuya orientación rota con el tiempo; alternamos dos planos
        // perpendiculares para dar sensación de giroscopio.
        double yaw = this.tickCount * 0.15 + (this.tickCount % 2 == 0 ? 0.0 : Math.PI / 2.0);
        orbitRing(level, color, yaw, 0.58, 10);
    }

    /** Dibuja un aro de orbes en un plano vertical orientado según {@code yaw}, alrededor del centro. */
    private void orbitRing(ServerLevel level, int color, double yaw, double radius, int n) {
        double ux = Math.cos(yaw), uz = Math.sin(yaw); // dirección horizontal del plano del aro
        for (int k = 0; k < n; k++) {
            double a = (Math.PI * 2.0 / n) * k;
            double ca = Math.cos(a), sa = Math.sin(a);
            double ox = ux * ca * radius;
            double oy = sa * radius;
            double oz = uz * ca * radius;
            level.sendParticles(new com.myhunterxh.particle.GlowParticleOptions(color, 0.15F),
                    getX() + ox, getY() + oy, getZ() + oz, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** Un "rayo" de energía: una línea quebrada de destellos que sale del centro de la esfera hacia
     *  fuera, con sacudidas aleatorias. Da el aspecto de electricidad crepitando alrededor del orbe. */
    private void spawnArc(ServerLevel level, int color) {
        arcAt(level, color, getX(), getY(), getZ(), 0.55 + this.random.nextDouble() * 0.5, 0.18F, 0.28F);
    }

    /** Traza un rayo quebrado desde {@code (cx,cy,cz)} hacia una dirección aleatoria, de longitud
     *  {@code len}, con sacudidas {@code jitter} y destellos de tamaño {@code scale}. */
    private void arcAt(ServerLevel level, int color, double cx, double cy, double cz,
                       double len, float jitter, float scale) {
        double th = this.random.nextDouble() * Math.PI * 2.0;
        double ph = Math.acos(2.0 * this.random.nextDouble() - 1.0);
        double sph = Math.sin(ph);
        double dx = sph * Math.cos(th), dy = Math.cos(ph), dz = sph * Math.sin(th);
        int steps = 5;
        for (int s = 1; s <= steps; s++) {
            double t = (double) s / steps;
            double jx = (this.random.nextDouble() - 0.5) * jitter;
            double jy = (this.random.nextDouble() - 0.5) * jitter;
            double jz = (this.random.nextDouble() - 0.5) * jitter;
            double px = cx + dx * len * t + jx;
            double py = cy + dy * len * t + jy;
            double pz = cz + dz * len * t + jz;
            level.sendParticles(new com.myhunterxh.particle.SparkParticleOptions(color, scale),
                    px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** Detonación de la esfera de poder: un destello, ondas de choque (cámara + suelo), una corona de
     *  rayos disparándose hacia fuera y una nube de destellos. Solo si el proyectil es una esfera. */
    private void detonateSphere(ServerLevel level, Vec3 pos, int color) {
        level.sendParticles(new com.myhunterxh.particle.GlowParticleOptions(color, 1.5F),
                pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(new com.myhunterxh.particle.WaveParticleOptions(color, 4.5F, false),
                pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(new com.myhunterxh.particle.WaveParticleOptions(color, 4.0F, true),
                pos.x, pos.y + 0.1, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        for (int i = 0; i < 9; i++) {
            arcAt(level, color, pos.x, pos.y, pos.z, 1.2 + this.random.nextDouble() * 1.0, 0.3F, 0.45F);
        }
        level.sendParticles(new com.myhunterxh.particle.SparkParticleOptions(color, 0.6F),
                pos.x, pos.y, pos.z, 18, 0.4, 0.4, 0.4, 0.3);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) return;
        Entity target = result.getEntity();
        hitEntities.add(target.getUUID());
        if (onStrike != null && target instanceof LivingEntity struck) {
            onStrike.accept(struck);
            if (!isRemoved() && getOwner() != struck) discard();
            return;
        }
        if (target instanceof LivingEntity living) {
            float before = living.getHealth() + living.getAbsorptionAmount();
            strike(living, damage);
            float dealt = before - living.getHealth() - living.getAbsorptionAmount();
            // Se roba lo que de verdad se quita: ni lo que frena una armadura ni lo que sobra al rematar.
            if (lifesteal > 0.0F && dealt > 0.0F && getOwner() instanceof LivingEntity owner) owner.heal(Math.min(lifestealMost, dealt * lifesteal));
        }
        impact(target.position());
        if (pierce > 0) {
            pierce--;
        } else {
            discard();
        }
    }

    @Override
    protected void onHitBlock(net.minecraft.world.phys.BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide) return;
        if (!harmless) impact(Vec3.atCenterOf(result.getBlockPos()));
        discard();
    }

    private void strike(LivingEntity target, float amount) {
        if (amount <= 0.0F) return;
        if (volley) target.invulnerableTime = 0;
        HatsuTechnique.asHatsu(technique, () -> target.hurt(damageSource(), amount));
    }

    private DamageSource damageSource() {
        Entity owner = getOwner();
        if (owner instanceof ServerPlayer sp) return sp.damageSources().playerAttack(sp);
        return damageSources().mobProjectile(this, owner instanceof LivingEntity le ? le : null);
    }

    private void impact(Vec3 pos) {
        if (level() instanceof ServerLevel sl) {
            if (fromBoss) {
                sl.sendParticles(new com.myhunterxh.particle.SparkParticleOptions(getColor(), 0.4F),
                        getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0.12);
                return;
            }
            ServerPlayer owner = getOwner() instanceof ServerPlayer sp ? sp : null;
            if (splashRadius > 0.0) {
                for (LivingEntity e : Aim.near(sl, pos, splashRadius, getOwner())) {
                    if (hitEntities.add(e.getUUID())) strike(e, splashDamage);
                }
            }
            HatsuTechnique.asHatsu(technique, () -> NenImpact.apply(sl, pos, nenType, owner, damage));
            if (craterRadius > 0) HatsuImpact.crater(sl, net.minecraft.core.BlockPos.containing(pos), craterRadius);
            else if (impactCrater) HatsuImpact.blast(sl, pos);
            if (impactWitherTicks > 0 && impactWitherRadius > 0.0) {
                for (LivingEntity le : Aim.near(sl, pos, impactWitherRadius, getOwner())) {
                    le.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.WITHER, impactWitherTicks, 1));
                }
            }
            if (powerSphere) detonateSphere(sl, pos, getColor());
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Color", getColor());
        tag.putString("Shape", getShape());
        tag.putFloat("RScale", getRenderScale());
        tag.putFloat("Damage", damage);
        tag.putBoolean("ImpactCrater", impactCrater);
        tag.putInt("CraterRadius", craterRadius);
        tag.putInt("ImpactWitherTicks", impactWitherTicks);
        tag.putDouble("ImpactWitherRadius", impactWitherRadius);
        tag.putInt("NenType", nenType.ordinal());
        tag.putBoolean("Homing", homing);
        tag.putBoolean("Gravity", gravity);
        tag.putInt("Pierce", pierce);
        tag.putFloat("Lifesteal", lifesteal);
        tag.putFloat("LifestealMost", lifestealMost);
        tag.putFloat("SplashDamage", splashDamage);
        tag.putDouble("SplashRadius", splashRadius);
        tag.putBoolean("Volley", volley);
        tag.putBoolean("PowerSphere", powerSphere);
        tag.putBoolean("Harmless", harmless || fromBoss); // un proyectil de un combate a medias no vuelve a hacer daño
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Color")) setColor(tag.getInt("Color"));
        if (tag.contains("Shape")) setShape(tag.getString("Shape"));
        if (tag.contains("RScale")) setRenderScale(tag.getFloat("RScale"));
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
        impactCrater = tag.getBoolean("ImpactCrater");
        craterRadius = tag.getInt("CraterRadius");
        impactWitherTicks = tag.getInt("ImpactWitherTicks");
        impactWitherRadius = tag.getDouble("ImpactWitherRadius");
        if (tag.contains("NenType")) {
            int ord = tag.getInt("NenType");
            NenType[] values = NenType.values();
            if (ord >= 0 && ord < values.length) nenType = values[ord];
        }
        homing = tag.getBoolean("Homing");
        gravity = tag.getBoolean("Gravity");
        pierce = tag.getInt("Pierce");
        lifesteal = tag.getFloat("Lifesteal");
        lifestealMost = tag.getFloat("LifestealMost");
        splashDamage = tag.getFloat("SplashDamage");
        splashRadius = tag.getDouble("SplashRadius");
        volley = tag.getBoolean("Volley");
        powerSphere = tag.getBoolean("PowerSphere");
        harmless = tag.getBoolean("Harmless");
    }

    // ── GeckoLib ──────────────────────────────────────────────────────────────
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "spin", 0, state -> state.setAndContinue(SPIN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
