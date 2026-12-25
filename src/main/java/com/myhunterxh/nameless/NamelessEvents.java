package com.myhunterxh.nameless;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.nameless.NamelessShape;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Engancha el Sin Nombre al juego: los ecos, caer allí, tocar una grieta y el título junto al nombre. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class NamelessEvents {

    private NamelessEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        Row.tick(event.getServer());
        if (event.getServer().getTickCount() % 20 != 7) return;
        for (ServerPlayer p : java.util.List.copyOf(event.getServer().getPlayerList().getPlayers())) {
            INenCapability cap = NenCapabilityProvider.get(p);
            NamelessTrip.offer(p, cap);
            if (Nameless.isHere(p.level())) {
                Echoes.tick(p);
                NamelessTrip.look(p, cap.nameless());
            }
            if (cap.nameless().takeDirty()) NamelessTrip.sync(p, "");
        }
    }

    /**
     * Allí no se muere: se vuelve al ancla con todo encima. Casi el último de la cola, para que cualquier otra protección valga
     * antes; pero por delante de lo que ya da la muerte por hecha.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(final LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (event.getEntity() instanceof ServerPlayer p) {
            if (!Nameless.isHere(p.level()) || event.getSource().is(DamageTypes.GENERIC_KILL)) return;
            event.setCanceled(true);
            NamelessTrip.fall(p);
        } else if (Echoes.isEcho(event.getEntity())) {
            Echoes.onDown(event.getEntity(), event.getSource().getEntity() instanceof ServerPlayer p ? p : null);
        }
    }

    /** Los ecos no se hacen nada entre ellos: con uno que dispara en medio del grupo, acabarían peleándose. */
    @SubscribeEvent
    public static void onEchoHit(final LivingIncomingDamageEvent event) {
        if (Echoes.isEcho(event.getEntity()) && event.getSource().getEntity() != event.getEntity() && Echoes.isEcho(event.getSource().getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTouch(final PlayerInteractEvent.RightClickBlock event) {
        BlockPos pos = event.getPos();
        if (!event.getLevel().getBlockState(pos).is(ModBlocks.ECHO_RIFT.get())) return;
        if (event.getEntity() instanceof ServerPlayer p && event.getHand() == InteractionHand.MAIN_HAND && Nameless.isHere(p.level())) {
            NamelessShape.Rift rift = Nameless.shape().riftNear(pos.getX(), pos.getZ(), NamelessShape.RIFT);
            if (rift != null) Rifts.touch(p, rift);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** El título, detrás del nombre: encima de la cabeza, en la lista de jugadores y en el chat. */
    @SubscribeEvent
    public static void onName(final PlayerEvent.NameFormat event) {
        Component title = titleOf(event.getEntity());
        if (title != null) event.setDisplayname(Component.empty().append(event.getDisplayname()).append(" · ").append(title));
    }

    /** El título que lleva puesto, o null. */
    public static Component titleOf(Player p) {
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        Honor honor = cap == null ? null : Honor.byId(cap.nameless().title());
        return honor == null ? null : honor.label();
    }

    @SubscribeEvent
    public static void onLogin(final PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) p.refreshDisplayName();
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Row.forget(p);
        NamelessTrip.forget(p);
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) {
        Row.forgetAll();
        NamelessTrip.forgetAll();
    }
}
