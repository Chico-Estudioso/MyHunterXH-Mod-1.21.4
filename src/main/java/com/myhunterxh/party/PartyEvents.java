package com.myhunterxh.party;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.NenBeastEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;

/** Lo que pasa solo: que los del grupo se vean, no se hagan daño y que un duelo acabe sin muertos. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class PartyEvents {

    private static final int EVERY = 10;

    private PartyEvents() {}

    @SubscribeEvent
    public static void onTick(final ServerTickEvent.Post event) {
        Duels.tick();
        if (event.getServer().getTickCount() % EVERY != 0) return;
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) if (Parties.of(p.server).groupOf(p.getUUID()) != null) Parties.sync(p);
    }

    /** Antes que nada: un golpe que no vale no gasta nada ni cuenta como recibido. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncoming(final LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer to && behind(event.getSource().getEntity()) instanceof ServerPlayer from && from != to && !Parties.canFight(from, to)) event.setCanceled(true);
    }

    /** Quién está detrás de un golpe: el de una mascota o una bestia de Nen es de quien la lleva. */
    private static @Nullable Entity behind(@Nullable Entity e) {
        return e instanceof OwnableEntity pet ? pet.getOwner() : e instanceof NenBeastEntity beast ? beast.getOwner() : e;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(final LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer p) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (Duels.falls(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogin(final PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Party party = Parties.of(p.server).groupOf(p.getUUID());
        if (party != null) party.rename(p.getUUID(), p.getGameProfile().getName());
        Parties.sync(p);
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Duels.left(p);
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) {
        Duels.clear();
        Parties.clear();
    }
}
