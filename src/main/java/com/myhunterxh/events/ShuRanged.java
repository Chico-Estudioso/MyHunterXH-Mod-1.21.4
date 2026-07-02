package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuCategory;
import com.myhunterxh.shu.ShuEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/**
 * Aplicaciones de Shu (周) para <b>arco y ballesta</b> (categoría BOW, que abarca ambos). El efecto se
 * decide al disparar (se etiqueta la flecha) y se resuelve en el impacto:
 * <ul>
 *   <li><b>Multidisparo</b> — dispara 3 flechas en abanico.</li>
 *   <li><b>Flecha ancla</b> — al impactar te teletransportas a donde cae la flecha.</li>
 *   <li><b>Estallido de aura</b> — al impactar libera una onda de aura que daña alrededor.</li>
 *   <li><b>Cadena de aura</b> — al clavarse en una entidad, el daño salta a otro enemigo cercano.</li>
 * </ul>
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ShuRanged {

    private static final String TAG_HANDLED = "shu_handled";
    private static final String TAG_APP = "shu_app";
    private static final double BURST_RADIUS = 3.0;
    private static final double CHAIN_RADIUS = 5.0;
    /** Flecha ancla: tope de teletransporte (bloques) y aura por bloque. */
    private static final double ANCHOR_MAX_RANGE = 20.0;
    private static final float ANCHOR_AURA_PER_BLOCK = 0.6F;

    private ShuRanged() {}

    @SubscribeEvent
    public static void onArrowSpawn(final EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof AbstractArrow arrow)) return;

        CompoundTag data = arrow.getPersistentData();
        if (data.getBoolean(TAG_HANDLED)) return;               // ya procesada o flecha extra
        if (!(arrow.getOwner() instanceof ServerPlayer player)) return;

        ItemStack weapon = player.getMainHandItem();
        ShuApp app = ShuEffects.active(player, weapon);
        if (app == null || app.category() != ShuCategory.BOW) return;

        data.putBoolean(TAG_HANDLED, true);
        data.putString(TAG_APP, app.id());

        if (app == ShuApp.MULTISHOT) {
            spawnFan(arrow, player, weapon);
        }
    }

    /** Dispara dos flechas extra en abanico (±10°) además de la original. */
    private static void spawnFan(AbstractArrow original, ServerPlayer player, ItemStack weapon) {
        Vec3 v = original.getDeltaMovement();
        for (double deg : new double[] {-10.0, 10.0}) {
            Vec3 rot = rotateY(v, Math.toRadians(deg));
            Arrow extra = new Arrow(player.level(), player, new ItemStack(Items.ARROW), weapon);
            extra.setPos(original.getX(), original.getY(), original.getZ());
            extra.setDeltaMovement(rot);
            extra.setBaseDamage(original.getBaseDamage());
            extra.getPersistentData().putBoolean(TAG_HANDLED, true); // no re-dispara multishot
            player.level().addFreshEntity(extra);
        }
    }

    private static Vec3 rotateY(Vec3 v, double rad) {
        double cos = Math.cos(rad), sin = Math.sin(rad);
        return new Vec3(v.x * cos - v.z * sin, v.y, v.x * sin + v.z * cos);
    }

    @SubscribeEvent
    public static void onImpact(final ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) return;
        if (arrow.level().isClientSide()) return;

        ShuApp app = ShuApp.byId(arrow.getPersistentData().getString(TAG_APP));
        if (app == null) return;
        if (arrow.getOwner() instanceof ServerPlayer sp) {
            com.myhunterxh.shu.ShuMastery.record(sp, com.myhunterxh.shu.ShuCategory.BOW);
        }

        ServerLevel level = (ServerLevel) arrow.level();
        HitResult hit = event.getRayTraceResult();
        Vec3 loc = hit.getLocation();
        Entity owner = arrow.getOwner();

        switch (app) {
            case ARROW_ANCHOR -> {
                // Nerf: alcance limitado y aura proporcional a la distancia.
                if (owner instanceof ServerPlayer p
                        && com.myhunterxh.shu.ShuTeleport.tryTeleport(p, loc, ANCHOR_MAX_RANGE, ANCHOR_AURA_PER_BLOCK)) {
                    level.playSound(null, p.blockPosition(),
                            net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,
                            net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.2F);
                }
            }
            case ARROW_BURST -> {
                Entity primary = hit instanceof EntityHitResult ehr ? ehr.getEntity() : null;
                DamageSource src = damageSource(owner, level);
                float dmg = (float) arrow.getBaseDamage();
                for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(loc, loc).inflate(BURST_RADIUS),
                        e -> e.isAlive() && e != owner && e != primary)) {
                    t.hurtServer(level, src, dmg);
                }
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.SONIC_BOOM,
                        loc.x, loc.y, loc.z, 1, 0, 0, 0, 0);
            }
            case ARROW_CHAIN -> {
                if (hit instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity struck) {
                    DamageSource src = damageSource(owner, level);
                    float dmg = (float) arrow.getBaseDamage() * 0.7F;
                    LivingEntity next = null;
                    double best = Double.MAX_VALUE;
                    for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class,
                            struck.getBoundingBox().inflate(CHAIN_RADIUS),
                            e -> e.isAlive() && e != owner && e != struck)) {
                        double d = t.distanceToSqr(struck);
                        if (d < best) { best = d; next = t; }
                    }
                    if (next != null) next.hurtServer(level, src, dmg);
                }
            }
            default -> { }
        }
    }

    private static DamageSource damageSource(Entity owner, ServerLevel level) {
        return owner instanceof net.minecraft.world.entity.player.Player p
                ? p.damageSources().playerAttack(p) : level.damageSources().magic();
    }
}
