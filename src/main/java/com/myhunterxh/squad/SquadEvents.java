package com.myhunterxh.squad;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.WorldNpcEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Lo que mueve los campamentos. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class SquadEvents {

    private SquadEvents() {}

    @SubscribeEvent
    public static void onTick(final ServerTickEvent.Post event) { Camps.tick(event.getServer()); }

    @SubscribeEvent
    public static void onHurt(final LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof WorldNpcEntity npc && npc.squad() != null) npc.squad().hurt(npc, event.getSource().getEntity() instanceof LivingEntity by ? by : null);
    }

    /** Alguien de un campamento que vuelve del disco: el suyo ya se recogió. */
    @SubscribeEvent
    public static void onJoin(final EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.loadedFromDisk() && event.getEntity().getPersistentData().contains(Camp.TAG)) event.setCanceled(true);
    }

    /** El cofre se llena al abrirlo o al romperlo: hasta entonces no se sabe si es botín o hurto. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOpen(final PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer p) for (Camp c : Camps.all()) c.opens(p, event.getPos());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(final BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer p) for (Camp c : Camps.all()) c.opens(p, event.getPos());
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) { Camps.clear(); }
}
