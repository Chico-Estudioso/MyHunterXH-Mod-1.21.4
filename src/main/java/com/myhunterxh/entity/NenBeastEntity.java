package com.myhunterxh.entity;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Bestia / familiar de Nen: un constructo humanoide conjurado que acompaña a su dueño,
 * lo sigue, ataca a quien le hace daño y a sus objetivos, y se disipa al ser despedido o
 * si su dueño se desconecta. Sus estadísticas escalan con el nivel y el tipo de Nen del
 * dueño. Reutiliza el render GeckoLib compartido ({@link AbstractNenNpc}).
 */
public class NenBeastEntity extends AbstractNenNpc {

    private static final ResourceLocation TEXTURE = MyHunterXH.id("textures/entity/nen_beast.png");

    private UUID ownerUuid;
    /** Color del aura del tipo del dueño (sincronizado; tinta el modelo 3D en cliente). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_AURA =
            net.minecraft.network.syncher.SynchedEntityData.defineId(NenBeastEntity.class,
                    net.minecraft.network.syncher.EntityDataSerializers.INT);

    public NenBeastEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractNenNpc.createBaseAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_AURA, 0xFFFFFF);
    }

    public void setAuraColor(int color) { this.entityData.set(DATA_AURA, color); }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this));
        // Objetivos: defender al dueño (quien lo golpea) y rematar lo que el dueño ataca.
        this.targetSelector.addGoal(1, new DefendOwnerGoal(this));
    }

    /** Ajusta el dueño y escala las estadísticas según su nivel y tipo de Nen. */
    public void initFromOwner(Player owner, int hunterLevel, NenType type) {
        this.ownerUuid = owner.getUUID();
        setAuraColor(type == null ? 0xFFFFFF : type.getColor());

        NenConfig c = NenConfig.COMMON;
        double health = c.beastBaseHealth.get() + hunterLevel * c.beastHealthPerLevel.get();
        double damage = c.beastBaseDamage.get() + hunterLevel * c.beastDamagePerLevel.get();
        double speed = 0.32;

        // Pequeño matiz por tipo (sin romper el equilibrio): el Potenciador es más recio,
        // el Transmutador más ágil, el Emisor llega más lejos.
        switch (type == null ? NenType.ENHANCER : type) {
            case ENHANCER -> health *= 1.25;
            case TRANSMUTER -> speed += 0.05;
            case EMITTER -> setAttr(Attributes.FOLLOW_RANGE, 40.0);
            default -> { }
        }

        setAttr(Attributes.MAX_HEALTH, health);
        setHealth((float) health);
        setAttr(Attributes.ATTACK_DAMAGE, damage);
        setAttr(Attributes.MOVEMENT_SPEED, speed);
    }

    private void setAttr(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double value) {
        var inst = getAttribute(attr);
        if (inst != null) inst.setBaseValue(value);
    }

    public Player getOwner() {
        return ownerUuid == null ? null : level().getPlayerByUUID(ownerUuid);
    }

    public boolean isOwnedBy(Player player) {
        return player != null && player.getUUID().equals(ownerUuid);
    }

    public int getAuraColor() {
        return this.entityData.get(DATA_AURA);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        // Se disipa si su dueño ya no está en el mundo (desconexión, cambio de dimensión).
        Player owner = getOwner();
        if (owner == null || owner.isRemoved() || owner.isDeadOrDying()) {
            dissipate();
        } else if (lent > 0 && --lent == 0) {
            dissipate();
        }
    }

    /** Ticks que le quedan a una bestia prestada por una carta; 0 = es la tuya y no se va sola. */
    private int lent;

    public void lendFor(int ticks) { this.lent = ticks; }

    public boolean isLent() { return lent > 0; }

    /** Disipa la bestia con un pequeño efecto (la conjuración termina). */
    public void dissipate() {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,
                    getX(), getY() + getBbHeight() * 0.5, getZ(), 12, 0.3, 0.4, 0.3, 0.02);
        }
        discard();
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false; // su ciclo de vida lo gestiona el dueño, no el despawn natural
    }

    /** Nunca ataca a su propio dueño. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !isOwnedBy(target instanceof Player p ? p : null) && super.canAttack(target);
    }

    @Override
    public ResourceLocation getTextureLocation() {
        return TEXTURE;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putInt("AuraColor", getAuraColor());
        tag.putInt("Lent", lent);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        if (tag.contains("AuraColor")) setAuraColor(tag.getInt("AuraColor"));
        lent = tag.getInt("Lent");
    }

    // ----------------------------------------------------------------------
    // IA de compañero (sin TamableAnimal: dueño = Player por UUID)
    // ----------------------------------------------------------------------

    /** Sigue al dueño cuando se aleja; teletransporta si queda demasiado lejos. */
    private static final class FollowOwnerGoal extends Goal {
        private final NenBeastEntity beast;
        private Player owner;
        private int recalcCooldown;

        FollowOwnerGoal(NenBeastEntity beast) {
            this.beast = beast;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Player o = beast.getOwner();
            if (o == null || o.isSpectator()) return false;
            if (beast.distanceToSqr(o) < 100.0) return false; // < 10 bloques: no hace falta seguir
            this.owner = o;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null && !beast.getNavigation().isDone()
                    && beast.distanceToSqr(owner) > 36.0; // sigue hasta ~6 bloques
        }

        @Override
        public void start() {
            recalcCooldown = 0;
        }

        @Override
        public void stop() {
            owner = null;
            beast.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (owner == null) return;
            beast.getLookControl().setLookAt(owner, 10.0F, beast.getMaxHeadXRot());
            if (--recalcCooldown <= 0) {
                recalcCooldown = 10;
                // Teletransporte si se quedó muy lejos (más de 24 bloques).
                if (beast.distanceToSqr(owner) > 24.0 * 24.0) {
                    beast.moveTo(owner.getX(), owner.getY(), owner.getZ(), beast.getYRot(), beast.getXRot());
                    beast.getNavigation().stop();
                } else {
                    beast.getNavigation().moveTo(owner, 1.0);
                }
            }
        }
    }

    /** Selecciona como objetivo a quien golpea al dueño o a quien el dueño ataca. */
    private static final class DefendOwnerGoal extends Goal {
        private final NenBeastEntity beast;

        DefendOwnerGoal(NenBeastEntity beast) {
            this.beast = beast;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            Player owner = beast.getOwner();
            if (owner == null) return false;
            LivingEntity threat = owner.getLastHurtByMob();   // quien atacó al dueño
            LivingEntity prey = owner.getLastHurtMob();        // a quién atacó el dueño
            LivingEntity candidate = pickValid(threat) ? threat : (pickValid(prey) ? prey : null);
            if (candidate == null) return false;
            beast.setTarget(candidate);
            return true;
        }

        private boolean pickValid(LivingEntity e) {
            return e != null && e.isAlive() && e != beast && !beast.isOwnedBy(e instanceof Player p ? p : null)
                    && e.getType() != beast.getType();
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity t = beast.getTarget();
            return t != null && t.isAlive() && beast.getOwner() != null;
        }
    }
}
