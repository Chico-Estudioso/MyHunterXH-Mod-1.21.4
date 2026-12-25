package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.system.AttributeBonuses;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Enganches de las mini bonificaciones de los atributos. La lógica está en {@link AttributeBonuses}. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class AttributeEvents {

    private AttributeEvents() {}

    @SubscribeEvent
    public static void onAttack(final AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            AttributeBonuses.onSwing(p, event.getTarget().getId(), p.getAttackStrengthScale(0.5F));
        }
    }

    /** Antes que el resto: un golpe esquivado no debe gastar Ko, ni dar XP, ni contar como recibido. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncoming(final LivingIncomingDamageEvent event) {
        if (!AttributeBonuses.evades(event.getEntity(), event.getSource())) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer p) com.myhunterxh.nameless.Row.dodged(p);
    }

    /** Antes que el resto: si sobrevive, nadie tiene que enterarse de la muerte. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(final LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && AttributeBonuses.lastBreath(p, event.getSource())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) AttributeBonuses.forget(p);
    }
}
