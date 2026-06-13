package com.myhunterxh.phone;

import com.myhunterxh.MyHunterXH;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Engancha al bus la limpieza de los duelos convocados por el Teléfono. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class PhoneEvents {

    private PhoneEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        PhoneDuels.tickAll(event.getServer());
    }
}
