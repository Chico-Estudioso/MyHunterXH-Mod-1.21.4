package com.myhunterxh.prestige;

import com.myhunterxh.nameless.Ashes;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.HeraldPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Entrega y pone lo que deja cada renacer. */
public final class Keepsakes {

    private Keepsakes() {}

    /** Una vez por segundo: lo que falte por entregar, también a quien renació antes de que existiera. */
    public static void tickSecond(ServerPlayer p, INenCapability cap) {
        int had = cap.prestige().gifts(), now = cap.innate().rebirths();
        if (now <= had || cap.innate().mustChoose()) return;
        MutableComponent list = Component.empty();
        for (Keepsake k : Keepsake.values()) {
            if (k.rebirths <= had || k.rebirths > now) continue;
            if (k.slot == Keepsake.Slot.TITLE || k.slot == Keepsake.Slot.AURA) cap.nameless().own(k.id);
            if (!list.getSiblings().isEmpty()) list.append(", ");
            list.append(Component.translatable(k.key()));
        }
        cap.prestige().setGifts(now);
        if (!list.getSiblings().isEmpty()) p.sendSystemMessage(Component.translatable("keepsake.myhunterxh.given", list));
    }

    /** Se lo pone o, si ya lo lleva, se lo quita. Vale también para los títulos y auras del Sin Nombre. */
    static void wear(ServerPlayer p, String id) {
        INenCapability cap = NenCapabilityProvider.get(p);
        Keepsake k = Keepsake.byId(id);
        if (k == null || k.slot == Keepsake.Slot.TITLE || k.slot == Keepsake.Slot.AURA) Ashes.wear(p, id);
        else if (k != Keepsake.DOS_USOS && k.isOwned(cap)) cap.prestige().wear(k, !cap.prestige().wears(k));
    }

    /** Ha lanzado un Hatsu propio: quien lo vea, lee su nombre. */
    public static void herald(ServerPlayer p, INenCapability cap, String name, int color) {
        if (!Keepsake.FIRMA.isWorn(cap) || p.isInvisible() || name.isBlank()) return;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new HeraldPacket(p.getId(), name, color));
    }
}
