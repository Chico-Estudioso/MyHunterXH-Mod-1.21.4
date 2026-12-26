package com.myhunterxh.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Clase base de los NPC del mod, con integracion completa de GeckoLib. Provee la
 * cache de instancias de animacion, un controlador de animacion que alterna
 * idle/walk y, opcionalmente, una animacion puntual disparada por codigo (p.ej.
 * gestos del examen). Las subclases solo aportan textura y comportamiento.
 */
public abstract class AbstractNenNpc extends PathfinderMob implements GeoEntity {

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    // Animaciones puntuales (one-shot) disparables desde el servidor con el sistema nativo de
    // "triggerable animations" de GeckoLib: se reproducen una vez y vuelven solas al estado neutro.
    private static final RawAnimation GREET = RawAnimation.begin().thenPlay("greet");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("cast");

    private static final RawAnimation KNEEL = RawAnimation.begin().thenLoop("kneel");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("sit");

    private static final String[] WINDS = {"wind_jab", "wind_throw", "wind_slam", "wind_crouch", "wind_gather", "wind_aim"};
    private static final String[] HITS = {"hit_throw", "hit_slam", "hit_leap", "hit_release", "hit_aim", "stagger", "neutral"};

    /** Cómo está colocado cuando no hace nada. */
    public enum Posture { NONE, KNEEL, SIT }

    private static final EntityDataAccessor<Byte> DATA_POSTURE =
            SynchedEntityData.defineId(AbstractNenNpc.class, EntityDataSerializers.BYTE);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    protected AbstractNenNpc(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_POSTURE, (byte) 0);
    }

    public void setPosture(Posture posture) { entityData.set(DATA_POSTURE, (byte) posture.ordinal()); }
    public Posture getPosture() { return Posture.values()[entityData.get(DATA_POSTURE)]; }

    /** Atributos base comunes; las subclases pueden ajustar valores. */
    public static AttributeSupplier.Builder createBaseAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    /** Textura del NPC, resuelta por el modelo GeckoLib compartido. */
    public abstract ResourceLocation getTextureLocation();

    /**
     * Dispara una animacion puntual de "accion" (gesto o activacion de tecnica) que se reproduce
     * una vez. Usa el sistema nativo de animaciones disparables de GeckoLib sobre el controlador
     * "action": vuelve sola al estado neutro y puede re-dispararse. Nombres validos: "greet",
     * "attack", "cast".
     */
    public void triggerAnim(String animName) {
        if (animName != null && !animName.isEmpty()) {
            triggerAnim("action", animName);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 4, this::moveController));
        AnimationController<AbstractNenNpc> action = new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("greet", GREET)
                .triggerableAnim("talk_right", RawAnimation.begin().thenPlay("talk_right"))
                .triggerableAnim("talk_left", RawAnimation.begin().thenPlay("talk_left"))
                .triggerableAnim("talk_both", RawAnimation.begin().thenPlay("talk_both"))
                .triggerableAnim("attack", ATTACK)
                .triggerableAnim("cast", CAST);
        // Peleas de jefe: el aviso se queda en la última postura hasta que cae el golpe.
        for (String wind : WINDS) action.triggerableAnim(wind, RawAnimation.begin().thenPlayAndHold(wind));
        for (String hit : HITS) action.triggerableAnim(hit, RawAnimation.begin().thenPlay(hit));
        controllers.add(action);
    }

    private PlayState moveController(AnimationState<AbstractNenNpc> state) {
        Posture posture = getPosture();
        if (posture != Posture.NONE) return state.setAndContinue(posture == Posture.KNEEL ? KNEEL : SIT);
        if (state.isMoving()) {
            return state.setAndContinue(WALK);
        }
        return state.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false; // los NPC del examen no despawnean solos
    }

    @Override
    public ItemStack getPickResult() {
        SpawnEggItem egg = SpawnEggItem.byId(this.getType());
        return egg != null ? new ItemStack(egg) : ItemStack.EMPTY;
    }
}
