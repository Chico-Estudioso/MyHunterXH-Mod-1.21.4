package com.myhunterxh.hunt;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

/** Lo que hace cada instinto de las alfas. Son comodidades y ventajas pequeñas: ninguno sustituye a un Hatsu. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Instincts {

    private static final double CLIMB = 0.18;
    /** Hasta cuándo protege Ascua a cada uno. */
    private static final Map<Player, Long> EMBER = new WeakHashMap<>();

    private Instincts() {}

    public static boolean has(LivingEntity who, Instinct i) {
        INenCapability cap = NenCapabilityProvider.getOrNull(who);
        return cap != null && cap.hunt().wears(i);
    }

    /** Zarpa: por cuánto se multiplica el primer golpe a quien no te ha visto. */
    static float firstBlow(ServerPlayer p) {
        return has(p, Instinct.ZARPA) ? 1.0F + NenConfig.COMMON.instinctClaw.get().floatValue() : 1.0F;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(final LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && has(p, Instinct.ASCUA) && ember(p)) {
            event.setCanceled(true);
        } else if (event.getSource().is(DamageTypeTags.IS_PROJECTILE) && p.isCrouching() && has(p, Instinct.CAPARAZON)) {
            event.setAmount(event.getAmount() * (1.0F - NenConfig.COMMON.instinctShell.get().floatValue()));
            p.serverLevel().sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 0.8, p.getZ(), 6, 0.4, 0.4, 0.4, 0.05);
        }
    }

    /** True si el fuego no le hace nada ahora mismo; si estaba listo, empieza a contar. */
    private static boolean ember(ServerPlayer p) {
        long now = p.level().getGameTime(), until = EMBER.getOrDefault(p, Long.MIN_VALUE / 2);
        if (now < until) return true;
        if (now < until + NenConfig.COMMON.instinctEmberRecharge.get() * 20L) return false;
        EMBER.put(p, now + NenConfig.COMMON.instinctEmberSeconds.get() * 20L);
        p.displayClientMessage(Component.translatable("instinct.myhunterxh.ascua.on"), true);
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("item.firecharge.use"), SoundSource.PLAYERS, 0.6F, 1.4F);
        return true;
    }

    @SubscribeEvent
    public static void onTick(final PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (has(player, Instinct.TREPAR)) climb(player);
        if (!(player instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        if (has(p, Instinct.RASTRO)) {
            show(p, NenConfig.COMMON.instinctTrailRadius.get(), e -> Wounds.isOpen(e) && p.getUUID().equals(Wounds.hunter(e))
                    && e.getHealth() < e.getMaxHealth());
        }
        if (p.isCrouching() && has(p, Instinct.TEMBLOR)) {
            show(p, NenConfig.COMMON.instinctTremorRadius.get(), e -> e.onGround() && (e.getX() != e.xOld || e.getZ() != e.zOld));
        }
    }

    /** Contra una pared, subir en vez de resbalar. El cliente mueve; el servidor solo se asegura de que no cuente como caída. */
    private static void climb(Player p) {
        if (!p.horizontalCollision || p.onGround() || p.isInWater() || p.getAbilities().flying || p.isFallFlying()) return;
        p.fallDistance = 0;
        if (!p.level().isClientSide()) return;
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(v.x, p.isCrouching() ? 0.0 : Math.max(v.y, CLIMB), v.z); // agachado se queda agarrado
    }

    private static void show(ServerPlayer p, double radius, java.util.function.Predicate<LivingEntity> which) {
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius), e -> e != p && e.isAlive())) {
            if (which.test(e)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
        }
    }
}
