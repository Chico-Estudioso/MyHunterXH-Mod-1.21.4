package com.myhunterxh.robe;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.RobeLookPacket;
import com.myhunterxh.network.SaveRobePacket;
import com.myhunterxh.story.Tutorial;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** La túnica en el servidor: reparte las pegatinas, acepta lo pintado y se lo cuenta a quien lo ve. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Robes {

    private Robes() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 11) return;
        for (ServerPlayer p : List.copyOf(event.getServer().getPlayerList().getPlayers())) {
            INenCapability cap = NenCapabilityProvider.get(p);
            award(p, cap);
            if (cap.robe().takeDirty()) share(p);
        }
    }

    /** Las hazañas nuevas desde la última vez. Con varias de golpe (una partida de antes) se dice en una sola línea. */
    public static int award(ServerPlayer p, INenCapability cap) {
        RobeState robe = cap.robe();
        int won = 0;
        Sticker last = null;
        for (Sticker s : Sticker.values()) {
            if (robe.earned().contains(s) || !s.isWonBy(p)) continue;
            robe.earn(s);
            last = s;
            won++;
        }
        if (won == 1) p.sendSystemMessage(Component.translatable("robe.myhunterxh.sticker", Component.translatable(last.key())).withColor(0xF2D06B));
        else if (won > 1) p.sendSystemMessage(Component.translatable("robe.myhunterxh.stickers", won).withColor(0xF2D06B));
        return won;
    }

    /** Usar una túnica sin pintar: pasa a su hueco, y se abre el taller. */
    public static boolean give(ServerPlayer p) {
        boolean first = NenCapabilityProvider.get(p).robe().give();
        award(p, NenCapabilityProvider.get(p));
        share(p);
        PacketDistributor.sendToPlayer(p, RobeLookPacket.own(p, true));
        return first;
    }

    /** Con la primera estrella, Gon le regala una. Una vez, y solo a quien no la tenga ya. */
    public static void gift(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!cap.stars().isEnrolled() || cap.robe().isOwned() || cap.getHunterRank().ordinal() < HunterRank.STAR_1.ordinal()) return;
        if (Tutorial.once(p, "robe", "tutorial.myhunterxh.robe")) p.getInventory().placeItemBackInInventory(new ItemStack(ModItems.HUNTER_ROBE.get()));
    }

    /** Lo que manda el taller. Las pegatinas sin ganar se caen al guardarlo. */
    public static void save(ServerPlayer p, SaveRobePacket sent) {
        RobeState robe = NenCapabilityProvider.get(p).robe();
        robe.hide(sent.hiddenExtras()); // lo de esconder el casco vale también sin túnica
        if (robe.isOwned()) {
            robe.wear(sent.worn());
            robe.share(sent.shared());
            robe.setDesign(RobeDesign.load(sent.design()));
        }
        share(p); // aunque no haya cambiado nada: así el taller enseña lo que se ha guardado de verdad
    }

    /** A quien la ve y a su dueño. */
    private static void share(ServerPlayer p) {
        NenCapabilityProvider.get(p).robe().takeDirty();
        PacketDistributor.sendToPlayersTrackingEntity(p, RobeLookPacket.seen(p));
        tell(p);
    }

    @SubscribeEvent
    public static void onSeen(final PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer by) {
            PacketDistributor.sendToPlayer(by, RobeLookPacket.seen(seen));
        }
    }

    @SubscribeEvent
    public static void onLogin(final PlayerEvent.PlayerLoggedInEvent event) { again(event); }

    @SubscribeEvent
    public static void onRespawn(final PlayerEvent.PlayerRespawnEvent event) { again(event); }

    @SubscribeEvent
    public static void onChangeDimension(final PlayerEvent.PlayerChangedDimensionEvent event) { again(event); }

    private static void again(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) tell(p);
    }

    /** Le cuenta a su dueño cómo está su vestuario. */
    public static void tell(ServerPlayer p) { PacketDistributor.sendToPlayer(p, RobeLookPacket.own(p, false)); }
}
