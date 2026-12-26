package com.myhunterxh.company;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.ClanMemberEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** De qué se entera quien va contigo: a quién pegas, quién te pega y quién cae. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class EscortEvents {

    private EscortEvents() {}

    @SubscribeEvent
    public static void onDamaged(final LivingDamageEvent.Post event) {
        LivingEntity hurt = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer p && p != hurt) Escort.provoke(p, hurt, event.getNewDamage());
        else if (hurt instanceof ServerPlayer p && event.getSource().getEntity() instanceof LivingEntity from && from != p) Escort.provoke(p, from, 0);
    }

    /** El último golpe no es nunca suyo, pase lo que pase por el camino. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFinalDamage(final LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof ClanMemberEntity e) || !e.isEscort()) return;
        event.setNewDamage(Math.min(event.getNewDamage(), Math.max(0, event.getEntity().getHealth() - 1)));
    }

    @SubscribeEvent
    public static void onDeath(final LivingDeathEvent event) {
        if (!event.isCanceled() && event.getSource().getEntity() instanceof ServerPlayer p) Escort.beaten(p, event.getEntity());
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) { Escort.forget(event.getEntity().getUUID()); }
}
