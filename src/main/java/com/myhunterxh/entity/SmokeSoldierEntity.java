package com.myhunterxh.entity;

import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.hatsu.Aim;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * <b>Soldado de humo</b>: constructo de Nen que pelea por quien lo invoca y se disipa solo. También hace de señuelo: no pega,
 * pero los enemigos que iban a por su dueño se van a por él. Modelo 3D propio ({@code smoke_soldier}) teñido del color del
 * tipo de Nen del invocador.
 */
public class SmokeSoldierEntity extends PathfinderMob implements GeoEntity {

    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(SmokeSoldierEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int life = 600; // se disipa a los 30 s
    @Nullable private UUID owner;
    private boolean decoy;

    public SmokeSoldierEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)      // frágil
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /** Lo saca al lado de {@code owner}, con esa vida y ese golpe. Con golpe 0 es un señuelo. */
    @Nullable
    public static SmokeSoldierEntity summon(ServerPlayer owner, Vec3 at, int color, double health, double attack, int life) {
        SmokeSoldierEntity soldier = ModEntities.SMOKE_SOLDIER.get().create(owner.serverLevel(), EntitySpawnReason.MOB_SUMMONED);
        if (soldier == null) return null;
        soldier.moveTo(at.x, at.y, at.z, owner.getYRot(), 0.0F);
        soldier.setColor(color);
        soldier.owner = owner.getUUID();
        soldier.decoy = attack <= 0.0;
        soldier.life = life;
        soldier.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        soldier.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(attack);
        soldier.setHealth((float) health);
        owner.serverLevel().addFreshEntity(soldier);
        owner.serverLevel().sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1, at.z, 14, 0.3, 0.6, 0.3, 0.02);
        return soldier;
    }

    /** Disipa los que ese jugador tenga cerca: invocar otra vez no los acumula. */
    public static void dismiss(ServerPlayer owner) {
        for (SmokeSoldierEntity s : owner.serverLevel().getEntitiesOfClass(SmokeSoldierEntity.class,
                owner.getBoundingBox().inflate(96), s -> s.belongsTo(owner))) {
            s.discard();
        }
    }

    public boolean belongsTo(Entity e) { return owner != null && owner.equals(e.getUUID()); }

    @Nullable
    private Player owner() { return owner == null ? null : level().getPlayerByUUID(owner); }

    /** Con dueño pelea contra quien vaya a por él; sin dueño, contra cualquier monstruo. */
    private boolean isPrey(LivingEntity e) {
        Player who = owner();
        return who == null ? e instanceof Enemy : !Aim.friend(who, e) && !(e instanceof Player) && Aim.hostile(e);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        Player who = owner();
        return super.canAttack(target) && (who == null || !Aim.friend(who, target));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COLOR, 0x9B30FF);
    }

    public void setColor(int color) { this.entityData.set(DATA_COLOR, color); }
    public int getColor() { return this.entityData.get(DATA_COLOR); }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true) {
            @Override public boolean canUse() { return !decoy && super.canUse(); }
        });
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                (e, level) -> isPrey(e)));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (--life <= 0) {
            discard();
        } else if (decoy && life % 10 == 0 && owner() instanceof ServerPlayer who) {
            taunt(who);
        }
    }

    /** Quien iba a por su dueño, o no va a por nadie, se cree que el bueno es este. */
    private void taunt(ServerPlayer who) {
        for (LivingEntity e : Aim.near(who.serverLevel(), position(), 14.0, who)) {
            if (e instanceof Mob mob && Aim.hostile(mob) && !(mob instanceof NenMentor boss && boss.isBoss())
                    && (mob.getTarget() == null || mob.getTarget() == who)) {
                mob.setTarget(this);
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false; // se disipa por su temporizador, no por distancia
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Color", getColor());
        tag.putInt("Life", life);
        tag.putBoolean("Decoy", decoy);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Color")) setColor(tag.getInt("Color"));
        if (tag.contains("Life")) life = tag.getInt("Life");
        decoy = tag.getBoolean("Decoy");
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
    }

    // ── GeckoLib ──────────────────────────────────────────────────────────────
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 4, state -> state.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
