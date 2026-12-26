package com.myhunterxh.hunt.alpha;

import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.boss.fight.CueArea;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.network.BossCuePacket;
import com.myhunterxh.particle.AuraParticleOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Bestia alfa de Pórpora. Pelea con aura y con golpes que se ven venir en el suelo, y se pone casi a la altura de quien la
 * caza. Sus números salen de {@link AlphaKind} y de la configuración ({@code hunt.alphas}).
 */
public class AlphaEntity extends PathfinderMob implements Enemy {

    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(AlphaEntity.class, EntityDataSerializers.INT);
    /** Metida bajo tierra: no se la ve ni se la puede tocar. */
    private static final EntityDataAccessor<Boolean> BURIED = SynchedEntityData.defineId(AlphaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double BAR_RANGE = 40;

    private final AlphaKind kind;
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_6);
    private int metLevel = -1;
    private AlphaMove move;
    private AlphaMove last;
    private CueArea area;
    private int clock;
    private int rest = 30;
    private boolean angry;

    /** Solo en el cliente: el animal de Minecraft con el que se dibuja. */
    public LivingEntity puppet;

    public AlphaEntity(AlphaKind kind, EntityType<? extends AlphaEntity> type, Level level) {
        super(type, level);
        this.kind = kind;
        this.xpReward = 40;
    }

    public AlphaKind kind() { return kind; }
    public int alphaLevel() { return Math.max(1, entityData.get(LEVEL)); }
    public boolean isBuried() { return entityData.get(BURIED); }

    public static AttributeSupplier.Builder createAttributes(AlphaKind kind) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, kind.speed)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.FOLLOW_RANGE, 28.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
                .add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LEVEL, 0);
        builder.define(BURIED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.55));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ── A la altura de quien la caza ───────────────────────────────────

    /** Nivel que tendría contra alguien de ese nivel: el de su zona o, si es más, el suyo menos un margen. */
    public static int levelAgainst(AlphaKind kind, int hunterLevel) {
        return Math.min(100, Math.max(PreyBook.zoneLevel(kind.zone), hunterLevel - NenConfig.COMMON.alphaMargin.get()));
    }

    public static double healthAt(AlphaKind kind, int level) {
        NenConfig c = NenConfig.COMMON;
        return (c.alphaHealth.get() + c.alphaHealthPerLevel.get() * level) * kind.health;
    }

    public static double attackAt(AlphaKind kind, int level) {
        NenConfig c = NenConfig.COMMON;
        return (c.alphaDamage.get() + c.alphaDamagePerLevel.get() * level) * kind.damage;
    }

    /** Se mide con quien empieza la pelea. Con la pelea empezada ya no cambia. */
    private void meet(Player p) {
        int with = NenCapabilityProvider.get(p).getHunterLevel();
        if (metLevel == with || metLevel >= 0 && getHealth() < getMaxHealth()) return;
        metLevel = with;
        tune(levelAgainst(kind, with));
    }

    /** Le pone los números de ese nivel. */
    public void tune(int level) {
        double part = getHealth() / Math.max(1.0F, getMaxHealth());
        entityData.set(LEVEL, level);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(healthAt(kind, level));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(attackAt(kind, level));
        setHealth((float) (part * getMaxHealth()));
        INenCapability cap = NenCapabilityProvider.get(this);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.ENHANCER);
        cap.setHunterXP(NenProgression.xpForLevel(level));
        NenProgression.recalculate(cap);
        cap.setNenActivated(true);
        cap.setActiveTechnique(NenTechnique.TEN);
        cap.setCurrentAura(cap.getMaxAura());
        bar.setName(getDisplayName().copy().append(" · ").append(Component.translatable("hunt.myhunterxh.level", level)));
    }

    @Override
    public void setTarget(LivingEntity target) {
        super.setTarget(target);
        if (target instanceof Player p && !level().isClientSide()) meet(p);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isBuried()) return false;
        if (!level().isClientSide() && source.getEntity() instanceof Player p) meet(p);
        return super.hurt(source, amount);
    }

    // ── La pelea ───────────────────────────────────────────

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel level)) return;
        if (alphaLevel() <= 1) tune(levelAgainst(kind, 0));
        bar(level);
        LivingEntity target = getTarget();
        if (move != null) {
            if (target == null || !target.isAlive()) stop();
            else act(level, target);
            return;
        }
        if (target == null || !target.isAlive()) return;
        if (!angry && getHealth() < getMaxHealth() / 2) enrage(level);
        getLookControl().setLookAt(target, 30, 30);
        double dist = distanceTo(target) - getBbWidth() / 2;
        if (dist > 3) getNavigation().moveTo(target, 1.15);
        else getNavigation().stop();
        if (--rest <= 0) choose(level, target, dist);
    }

    /** Uno que llegue y, si se puede, distinto del anterior. */
    private void choose(ServerLevel level, LivingEntity target, double dist) {
        AlphaMove[] all = AlphaMove.of(kind);
        AlphaMove pick = null;
        int start = random.nextInt(all.length);
        for (int i = 0; i < all.length; i++) {
            AlphaMove m = all[(start + i) % all.length];
            if (dist < m.near || dist > m.far) continue;
            if (pick == null || pick == last) pick = m;
        }
        if (pick == null || !hasLineOfSight(target)) return;
        begin(level, pick, target);
    }

    /** Empieza un golpe: se para, se encara y lo avisa en el suelo. */
    public void begin(ServerLevel level, AlphaMove m, LivingEntity target) {
        move = last = m;
        clock = 0;
        getNavigation().stop();
        Vec3 to = target.position().subtract(position());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
        double body = getBbWidth() / 2;
        area = switch (m) {
            case SWEEP -> CueArea.cone(position(), yaw, 4.2 + body, 130);
            case SLAM -> CueArea.circle(position(), 4.0 + body);
            case CHARGE -> CueArea.line(position(), yaw, 13, 2.2 + body);
            case SPIT -> CueArea.cone(position(), yaw, 9 + body, 44);
            case RING -> CueArea.ring(position(), 3.2 + body, 8 + body);
            case LEAP, BURROW -> CueArea.circle(ground(level, target.position()), 3.0 + body / 2);
        };
        cue(level);
        level.playSound(null, blockPosition(), ModSounds.vanilla(voice()), getSoundSource(), 1.6F, 0.6F);
        if (m == AlphaMove.BURROW) {
            dust(level, 40);
            entityData.set(BURIED, true);
        }
    }

    private void cue(ServerLevel level) {
        if (!NenConfig.COMMON.bossCues.get()) return;
        BossCuePacket packet = new BossCuePacket(area, windup(), BossBrain.DANGER, false);
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(this) < BAR_RANGE * BAR_RANGE) PacketDistributor.sendToPlayer(p, packet);
    }

    private int windup() { return Math.round(move.windup * (angry ? 0.8F : 1.0F) * NenConfig.COMMON.bossWindup.get().floatValue()); }

    private void act(ServerLevel level, LivingEntity target) {
        clock++;
        getNavigation().stop();
        int fall = windup();
        // El salto y la embestida tienen que llegar a la vez que se llena el aviso.
        if (move == AlphaMove.LEAP && clock == Math.max(1, fall - 10)) {
            Vec3 to = new Vec3(area.x(), area.y(), area.z()).subtract(position());
            setDeltaMovement(to.x / 9, 0.55, to.z / 9);
            hasImpulse = true;
        }
        if (move == AlphaMove.CHARGE && clock >= fall - 2 && clock < fall + 8) {
            double rad = Math.toRadians(area.yaw());
            setDeltaMovement(-Math.sin(rad) * 1.25, getDeltaMovement().y, Math.cos(rad) * 1.25);
            hasImpulse = true;
        }
        if (clock == fall) strike(level);
        if (clock >= fall + (move == AlphaMove.CHARGE ? 8 : 4)) {
            stop();
            rest = angry ? NenConfig.COMMON.alphaRest.get() * 2 / 3 : NenConfig.COMMON.alphaRest.get();
        }
    }

    private void stop() {
        move = null;
        rest = Math.max(rest, 10);
        entityData.set(BURIED, false);
    }

    /** Cae el golpe: da a todo el que tenga los pies en lo marcado. */
    private void strike(ServerLevel level) {
        if (move == AlphaMove.BURROW) {
            teleportTo(area.x(), area.y(), area.z());
            entityData.set(BURIED, false);
            dust(level, 60);
        }
        float damage = (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * move.damage);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(18), e -> e != this && e.isAlive()
                && !(e instanceof AlphaEntity) && (e instanceof Player || e == getTarget()))) {
            if (!area.contains(e.position())) continue;
            if (!e.hurt(damageSources().mobAttack(this), damage)) continue;
            Vec3 away = e.position().subtract(position()).multiply(1, 0, 1).normalize();
            double push = move == AlphaMove.SPIT && kind == AlphaKind.TURTLE ? 1.4 : move == AlphaMove.SWEEP ? 0.35 : 0.7;
            e.push(away.x * push, 0.25, away.z * push);
            e.hurtMarked = true;
            if (move == AlphaMove.SPIT && kind == AlphaKind.ROACH) e.igniteForSeconds(4);
            if (move == AlphaMove.SPIT && kind == AlphaKind.STALKER) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), this);
                e.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), this);
            }
        }
        splash(level);
    }

    private void enrage(ServerLevel level) {
        angry = true;
        rest = 12;
        level.playSound(null, blockPosition(), ModSounds.vanilla(voice()), getSoundSource(), 2.0F, 0.45F);
        level.sendParticles(new AuraParticleOptions(kind.color), getX(), getY() + getBbHeight() / 2, getZ(), 50, getBbWidth() / 2, 0.6, getBbWidth() / 2, 0.08);
    }

    // ── Lo que se ve y se oye ───────────────────────────────────────

    private void splash(ServerLevel level) {
        ParticleOptions what = move == AlphaMove.SPIT ? switch (kind) {
            case ROACH -> ParticleTypes.FLAME;
            case TURTLE -> ParticleTypes.SPLASH;
            default -> ParticleTypes.ITEM_COBWEB;
        } : ParticleTypes.SWEEP_ATTACK;
        double rad = Math.toRadians(area.yaw());
        for (int i = 0; i < 40; i++) {
            double r = area.shape() == CueArea.Shape.RING ? area.a() + random.nextDouble() * (area.b() - area.a()) : random.nextDouble() * area.a();
            double turn = switch (area.shape()) {
                case CONE -> rad + Math.toRadians((random.nextDouble() - 0.5) * area.b());
                case LINE -> rad;
                default -> random.nextDouble() * Math.PI * 2;
            };
            level.sendParticles(what, area.x() - Math.sin(turn) * r, area.y() + 0.4, area.z() + Math.cos(turn) * r, 1, 0.1, 0.1, 0.1, 0.02);
        }
        if (move == AlphaMove.SLAM || move == AlphaMove.LEAP || move == AlphaMove.RING) dust(level, 50);
        level.playSound(null, blockPosition(), ModSounds.vanilla(move == AlphaMove.SWEEP ? "entity.player.attack.sweep" : "entity.generic.explode"),
                getSoundSource(), 0.9F, 1.2F);
    }

    private void dust(ServerLevel level, int count) {
        BlockState under = level.getBlockState(BlockPos.containing(getX(), getY() - 0.2, getZ()));
        if (under.isAir()) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), getX(), getY() + 0.1, getZ(), count, getBbWidth() / 2, 0.2, getBbWidth() / 2, 0.15);
    }

    private static Vec3 ground(ServerLevel level, Vec3 at) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(at).mutable();
        for (int i = 0; i < 6 && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty(); i++) pos.move(0, -1, 0);
        return new Vec3(at.x, pos.getY(), at.z);
    }

    private String voice() {
        return switch (kind) {
            case ROACH, WORM -> "entity.ravager.stunned";
            case WOLF -> "entity.wolf.growl";
            case TIGER -> "entity.ravager.roar";
            case TURTLE -> "entity.sniffer.scenting";
            case STALKER -> "entity.spider.ambient";
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && !isBuried() && random.nextInt(2) == 0) {
            level().addParticle(new AuraParticleOptions(kind.color), getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.05, 0);
        }
        if (isBuried() && level() instanceof ServerLevel world && tickCount % 3 == 0) dust(world, 6);
    }

    @Override public boolean isInvisible() { return isBuried() || super.isInvisible(); }
    @Override public boolean isPickable() { return !isBuried() && super.isPickable(); }

    private void bar(ServerLevel level) {
        if (tickCount % 10 != 0) return;
        bar.setProgress(getHealth() / getMaxHealth());
        boolean fighting = getTarget() != null || getHealth() < getMaxHealth();
        for (ServerPlayer p : level.players()) {
            if (fighting && p.distanceToSqr(this) < BAR_RANGE * BAR_RANGE) bar.addPlayer(p);
            else bar.removePlayer(p);
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        super.remove(reason);
        bar.removeAllPlayers();
    }

    // ── Guardar ───────────────────────────────────────────

    /** No se guarda con el mundo: si te alejas se va, y la guarida la vuelve a sacar. Así nunca hay dos. */
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return true; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("AlphaLevel", entityData.get(LEVEL));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(LEVEL, tag.getInt("AlphaLevel"));
    }

    /** El id de su entidad, sin espacio de nombres. */
    public static String idOf(Entity e) { return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(); }
}
