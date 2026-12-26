package com.myhunterxh.squad;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.WorldNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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

/** Lo que mueve los campamentos y los sitios grandes. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class SquadEvents {

    private SquadEvents() {}

    @SubscribeEvent
    public static void onTick(final ServerTickEvent.Post event) {
        Camps.tick(event.getServer());
        Grounds.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onHurt(final LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof WorldNpcEntity npc && npc.squad() != null) npc.squad().hurt(npc, event.getSource().getEntity() instanceof LivingEntity by ? by : null);
    }

    /** Alguien de un campamento que vuelve del disco: el suyo ya se recogió. */
    @SubscribeEvent
    public static void onJoin(final EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.loadedFromDisk() && event.getEntity().getPersistentData().contains(Band.TAG)) event.setCanceled(true);
    }

    /** El cofre se llena al abrirlo o al romperlo: hasta entonces no se sabe si es botín o hurto. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOpen(final PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer p && opens(p, event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(final BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer p && opens(p, event.getPos())) event.setCanceled(true);
    }

    private static boolean opens(ServerPlayer p, BlockPos pos) {
        for (Camp c : Camps.all()) c.opens(p, pos);
        for (Ground g : Grounds.all()) if (g.opens(p, pos)) return true;
        return false;
    }

    /** Hablarle a quien guarda un sitio grande. */
    @SubscribeEvent
    public static void onTalk(final PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof WorldNpcEntity npc) || !(npc.squad() instanceof Garrison g) || !g.talk(p, npc)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** Lo que ha elegido en su pantalla. */
    public static void answer(ServerPlayer p, int npc, String action) {
        if (p.serverLevel().getEntity(npc) instanceof WorldNpcEntity e && e.isAlive() && e.distanceTo(p) < 8 && e.squad() instanceof Garrison g) g.answer(p, e, action);
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) {
        Camps.clear();
        Grounds.clear();
    }
}
