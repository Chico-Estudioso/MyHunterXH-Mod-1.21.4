package com.myhunterxh.nen.innate;

import com.myhunterxh.MyHunterXH;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/** Lo que las habilidades natas hacen solas, sin pulsar nada. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class InnateEvents {

    private InnateEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncoming(final LivingIncomingDamageEvent event) {
        if (AssassinBlood.shrugsOff(event.getEntity(), event.getSource())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEffect(final MobEffectEvent.Applicable event) {
        if (event.getEntity().level().isClientSide() || event.getEffectInstance() == null) return;
        if (AssassinBlood.refuses(event.getEntity(), event.getEffectInstance())) event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    /** Detrás del examen, la historia y los jefes, que no matan de verdad; delante de las cartas, que se gastan. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(final LivingDeathEvent event) {
        if (LifeThread.catches(event.getEntity(), event.getSource())) event.setCanceled(true);
    }
}
