package com.myhunterxh.phone;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Engancha al bus la limpieza de los duelos y las solicitudes de contacto del Teléfono. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class PhoneEvents {

    private PhoneEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        PhoneDuels.tickAll(event.getServer());
    }

    /** Shift + clic derecho sobre otro jugador con el teléfono en mano = solicitud de contacto. */
    @SubscribeEvent
    public static void onInteractPlayer(final PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) return;
        Player player = event.getEntity();
        if (!player.isShiftKeyDown()) return;
        if (!player.getItemInHand(event.getHand()).is(ModItems.HUNTER_PHONE.get())) return;
        if (player instanceof ServerPlayer from && event.getTarget() instanceof ServerPlayer to) {
            PhonePlayerContacts.request(from, to);
            event.setCanceled(true);
        }
    }
}
