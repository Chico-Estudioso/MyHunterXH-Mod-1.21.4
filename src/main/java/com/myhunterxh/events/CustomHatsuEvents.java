package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.custom.CustomHatsuCast;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Efectos de contrapartes de Hatsus propios que dependen de eventos. De momento: <b>Frágil</b> — si el
 * lanzador recibe daño mientras canaliza una técnica propia frágil, la canalización se cancela.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class CustomHatsuEvents {

    private CustomHatsuEvents() {}

    @SubscribeEvent
    public static void onHurt(final LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        INenCapability cap = NenCapabilityProvider.getOrNull(player);
        if (cap != null) CustomHatsuCast.breakFragileIfCasting(player, cap);
    }
}
