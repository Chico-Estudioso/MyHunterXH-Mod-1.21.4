package com.myhunterxh.fusion;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.fusion.kit.Phoenix;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Engancha la fusión y sus estados al juego: los golpes que dan y reciben, las caídas, el tiempo parado y lo que se rompe cerca. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class FusionEvents {

    /** Lo que se desvía, por nivel, lo que dispara quien ha perdido el equilibrio. */
    private static final double WOBBLE = 0.22;

    private FusionEvents() {}

    /** El primero de la cola: si no le toca, ni siquiera cuenta como pelea. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncoming(final LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (event.getEntity() instanceof ServerPlayer p) {
            Fusion f = Fusions.of(p);
            if (f != null && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                    && (f.isUntouchable() || f.kit.blocks(event.getSource(), event.getAmount()))) {
                event.setCanceled(true);
                return;
            }
        }
        // Al descubierto: todo le duele más. Lo que ya venía contado, no.
        if (!Blow.isExact()) event.setAmount(event.getAmount() * Ailment.openness(event.getEntity()));
    }

    /** El último de la cola: el golpe ya es el que va a entrar. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(final LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (Blow.isExact()) {
            event.setNewDamage(Blow.exact());
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        if (Stillness.store(target, p, event.getNewDamage())) {
            event.setNewDamage(0);
            return;
        }
        Fusion f = Fusions.of(p);
        if (f != null && f.strikes.holdsBack()) event.setNewDamage(Math.min(event.getNewDamage(), Math.max(0, target.getHealth() - 1)));
    }

    @SubscribeEvent
    public static void onDamaged(final LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getNewDamage() <= 0) return;
        Fusion f = Fusions.of(p);
        if (f == null) return;
        if (event.getNewDamage() >= p.getMaxHealth() * NenConfig.COMMON.fusionCut.get()) f.strikes.cut();
        f.kit.hurt(event.getSource(), event.getNewDamage());
    }

    /** Después de los combates de jefe y de la historia, que ya salvan por su cuenta, y antes que cualquier objeto. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(final LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && Fusions.saves(p)) event.setCanceled(true);
        else Phoenix.died(event.getEntity());
    }

    @SubscribeEvent
    public static void onHeal(final LivingHealEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        float amount = Ailment.heals(event.getEntity(), event.getAmount());
        if (amount <= 0) event.setCanceled(true);
        else event.setAmount(amount);
    }

    /** Fundido, las caídas no hacen daño: todas las parejas andan por el aire. */
    @SubscribeEvent
    public static void onFall(final LivingFallEvent event) {
        if (Fusions.of(event.getEntity()) != null) event.setCanceled(true);
    }

    /** Lo que dispara quien está desequilibrado sale torcido. */
    @SubscribeEvent
    public static void onJoin(final EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof Projectile shot) || !(shot.getOwner() instanceof LivingEntity from)) return;
        int level = Ailment.OFF_BALANCE.level(from);
        if (level == 0) return;
        Vec3 v = shot.getDeltaMovement();
        double off = v.length() * WOBBLE * level;
        shot.setDeltaMovement(v.add(from.getRandom().nextGaussian() * off, from.getRandom().nextGaussian() * off * 0.6, from.getRandom().nextGaussian() * off));
    }

    /** A quien se le ha parado el tiempo no avanza. */
    @SubscribeEvent
    public static void onTick(final EntityTickEvent.Pre event) {
        if (Stillness.holds(event.getEntity())) event.setCanceled(true);
    }

    // ── Lo que se rompe cerca, por si alguien lo quiere entero ────────────────

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(final BlockEvent.BreakEvent event) { Phoenix.broke(event.getLevel(), event.getPos(), event.getState()); }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExplosion(final ExplosionEvent.Detonate event) {
        if (event.getLevel().isClientSide()) return;
        event.getAffectedBlocks().forEach(at -> Phoenix.broke(event.getLevel(), at, event.getLevel().getBlockState(at)));
    }

    @SubscribeEvent
    public static void onItemBroken(final PlayerDestroyItemEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Phoenix.wornOut(p, event.getOriginal());
    }

    // ── Salir ─────────────────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Fusions.separate(p);
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) { Fusions.clear(); }
}
