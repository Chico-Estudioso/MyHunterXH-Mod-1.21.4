package com.myhunterxh.entity;

import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.hatsu.HatsuImpact;
import com.myhunterxh.hatsu.NenImpact;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.particle.AuraParticleOptions;
import net.minecraft.core.particles.DustParticleOptions;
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

/**
 * Proyectil de aura de Nen (rework de Hatsus 2/4): bola de aura que vuela en linea recta dejando
 * una <b>estela de aura</b> del color del tipo de Nen del lanzador y golpea al primer ser o bloque
 * que toca. Adaptacion al sistema de Nen del concepto de proyectil magico de Iron's Spells &amp;
 * Spellbooks (MIT) — clase y nombre propios, sin copiar codigo ni recursos. El color viaja en los
 * datos sincronizados; el dano y el dueno son autoritativos del servidor.
 */
public class NenProjectile extends Projectile {

    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(NenProjectile.class, EntityDataSerializers.INT);

    /** Vida maxima en ticks: si no impacta, se disipa (evita proyectiles eternos). */
    private static final int MAX_LIFE = 60;

    private float damage = 6.0F;
    private boolean impactCrater = false;
    /** Tipo de Nen del proyectil: decide la firma de impacto (ver {@link NenImpact}). */
    private NenType nenType = NenType.UNKNOWN;

    public NenProjectile(EntityType<? extends NenProjectile> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    /** Crea y lanza un proyectil del tipo de Nen dado desde el ojo del lanzador hacia su mirada. */
    public static NenProjectile shoot(ServerPlayer shooter, NenType type, float damage,
                                      float speed, boolean impactCrater) {
        NenProjectile proj = new NenProjectile(ModEntities.NEN_PROJECTILE.get(), shooter.level());
        proj.setOwner(shooter);
        proj.nenType = type;
        proj.setColor(type.getColor());
        proj.damage = damage;
        proj.impactCrater = impactCrater;
        Vec3 look = shooter.getLookAngle();
        Vec3 start = shooter.getEyePosition().add(look.scale(0.6));
        proj.setPos(start.x, start.y, start.z);
        proj.setDeltaMovement(look.scale(speed));
        shooter.level().addFreshEntity(proj);
        return proj;
    }

    public void setColor(int color) { this.entityData.set(DATA_COLOR, color); }
    public int getColor() { return this.entityData.get(DATA_COLOR); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // Projectile no sobreescribe defineSynchedData (Entity la declara abstracta): no se llama a
        // super; la subclase define todos sus datos sincronizados (patron de los proyectiles vanilla).
        builder.define(DATA_COLOR, 0xFFFFFF);
    }

    @Override
    public void tick() {
        super.tick();

        // Deteccion de impacto sobre el vector de movimiento (servidor).
        if (!level().isClientSide) {
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                onHit(hit);
                if (isRemoved()) return;
            }
        }

        // Movimiento rectilineo (sin gravedad): vuela como una bola de aura.
        Vec3 vel = getDeltaMovement();
        setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);

        // Estela de aura (servidor, visible para todos).
        if (level() instanceof ServerLevel sl) spawnTrail(sl);

        if (!level().isClientSide && this.tickCount > MAX_LIFE) discard();
    }

    private void spawnTrail(ServerLevel level) {
        int color = getColor();
        DustParticleOptions dust = new DustParticleOptions(color, 1.3F);
        level.sendParticles(dust, getX(), getY(), getZ(), 3, 0.06, 0.06, 0.06, 0.0);
        // Nucleo brillante de aura del color del tipo.
        level.sendParticles(new AuraParticleOptions(color), getX(), getY(), getZ(), 1, 0.0, 0.0, 0.0, 0.0);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) return;
        Entity target = result.getEntity();
        if (target instanceof LivingEntity living) {
            living.hurtServer((ServerLevel) level(), damageSource(), damage);
        }
        impact(target.position());
        discard();
    }

    @Override
    protected void onHitBlock(net.minecraft.world.phys.BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide) return;
        impact(Vec3.atCenterOf(result.getBlockPos()));
        discard();
    }

    /** Fuente de dano: ataque del jugador si el dueno es un jugador, si no dano generico. */
    private DamageSource damageSource() {
        Entity owner = getOwner();
        if (owner instanceof ServerPlayer sp) return sp.damageSources().playerAttack(sp);
        return damageSources().mobProjectile(this, owner instanceof LivingEntity le ? le : null);
    }

    private void impact(Vec3 pos) {
        if (level() instanceof ServerLevel sl) {
            ServerPlayer owner = getOwner() instanceof ServerPlayer sp ? sp : null;
            // Firma de impacto según el tipo de Nen del proyectil.
            NenImpact.apply(sl, pos, nenType, owner, damage);
            // Carga alta: cráter extra encima de la firma del tipo.
            if (impactCrater) HatsuImpact.blast(sl, pos);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Color", getColor());
        tag.putFloat("Damage", damage);
        tag.putBoolean("ImpactCrater", impactCrater);
        tag.putInt("NenType", nenType.ordinal());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Color")) setColor(tag.getInt("Color"));
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
        impactCrater = tag.getBoolean("ImpactCrater");
        if (tag.contains("NenType")) {
            int ord = tag.getInt("NenType");
            NenType[] values = NenType.values();
            if (ord >= 0 && ord < values.length) nenType = values[ord];
        }
    }
}
