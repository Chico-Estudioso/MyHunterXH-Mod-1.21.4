package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuCategory;
import com.myhunterxh.shu.ShuEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * Aplicaciones de Shu (周) del <b>tridente</b>:
 * <ul>
 *   <li><b>Corriente en seco</b> — clic derecho te impulsa como el Ímpetu, aunque no llueva ni haya
 *       agua (dash con enfriamiento).</li>
 *   <li><b>Gran viaje</b> — el tridente lanzado vuela menos, pero te teletransportas a donde caiga.</li>
 *   <li><b>Embestida</b> — el tridente empala a la entidad y la lleva varios bloques atrás; si la
 *       estampa contra un muro, daño extra.</li>
 * </ul>
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ShuTrident {

    private static final String RIPTIDE_CD = "shu_riptide";
    private static final int RIPTIDE_CD_TICKS = 30;   // 1,5 s entre dashes
    /** Gran viaje: tope de teletransporte (bloques, menos que la flecha ancla) y aura por bloque. */
    private static final double GRAND_TRAVEL_MAX_RANGE = 14.0;
    private static final float GRAND_TRAVEL_AURA_PER_BLOCK = 0.7F;

    private ShuTrident() {}

    // ── Corriente en seco (dash al usar el tridente) ──────────────────────
    @SubscribeEvent
    public static void onTridentUse(final LivingEntityUseItemEvent.Start event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getItem().getItem() instanceof TridentItem)) return;
        if (ShuEffects.active(player, event.getItem()) != ShuApp.DRY_RIPTIDE) return;

        event.setCanceled(true); // no cargar/lanzar el tridente: en su lugar, dash

        INenCapability cap = NenCapabilityProvider.get(player);
        if (cap.getHatsuCooldown(RIPTIDE_CD) > 0) return;
        cap.setHatsuCooldown(RIPTIDE_CD, RIPTIDE_CD_TICKS);
        com.myhunterxh.shu.ShuMastery.record(player, ShuCategory.TRIDENT);

        Vec3 look = player.getViewVector(1.0F);
        player.setDeltaMovement(look.scale(2.8));
        player.hurtMarked = true;
        player.resetFallDistance();
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.level().playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1.value(),
                SoundSource.PLAYERS, 1.0F, 1.0F);
        ((ServerLevel) player.level()).sendParticles(ParticleTypes.BUBBLE,
                player.getX(), player.getY() + 1, player.getZ(), 20, 0.4, 0.6, 0.4, 0.02);
        NenCapabilityProvider.sync(player);
    }

    // ── Impacto del tridente lanzado (Gran viaje / Embestida) ─────────────
    @SubscribeEvent
    public static void onImpact(final ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof ThrownTrident trident)) return;
        if (trident.level().isClientSide()) return;
        if (!(trident.getOwner() instanceof ServerPlayer player)) return;

        ItemStack weapon = trident.getWeaponItem();
        if (weapon == null) return;
        ShuApp app = ShuEffects.active(player, weapon);
        if (app == null || app.category() != ShuCategory.TRIDENT) return;
        com.myhunterxh.shu.ShuMastery.record(player, ShuCategory.TRIDENT);

        ServerLevel level = (ServerLevel) trident.level();
        HitResult hit = event.getRayTraceResult();
        Vec3 loc = hit.getLocation();

        switch (app) {
            case GRAND_TRAVEL -> {
                // Nerf: menos rango que la flecha ancla y aura proporcional a la distancia.
                if (com.myhunterxh.shu.ShuTeleport.tryTeleport(player, loc, GRAND_TRAVEL_MAX_RANGE, GRAND_TRAVEL_AURA_PER_BLOCK)) {
                    level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN,
                            SoundSource.PLAYERS, 1.0F, 1.2F);
                    level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(),
                            30, 0.3, 0.5, 0.3, 0.1);
                }
            }
            case IMPALE -> {
                if (hit instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity victim) {
                    Vec3 dir = trident.getDeltaMovement().normalize();
                    victim.setDeltaMovement(dir.x * 1.8, 0.35, dir.z * 1.8); // lo lleva varios bloques
                    victim.hurtMarked = true;
                    // ¿lo estampa contra un muro justo detrás?
                    BlockPos behind = victim.blockPosition().offset(
                            (int) Math.round(dir.x), 0, (int) Math.round(dir.z));
                    BlockState st = level.getBlockState(behind);
                    if (st.isCollisionShapeFullBlock(level, behind)) {
                        DamageSource src = level.damageSources().trident(trident, player);
                        victim.hurtServer(level, src, 6.0F);
                    }
                }
            }
            default -> { }
        }
    }
}
