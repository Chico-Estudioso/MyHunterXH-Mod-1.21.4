package com.myhunterxh.island;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.island.training.IslandTraining;
import com.myhunterxh.island.training.Trainings;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.GpsTargetPacket;
import com.myhunterxh.network.OpenIslandMapPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** El mapa de la isla: qué se ve y qué hacen sus botones. Todo se vuelve a comprobar aquí. */
public final class IslandMap {

    /** A cuántos bloques de un lugar se considera que estás en él. */
    private static final int AT_SITE = 8;

    private IslandMap() {}

    /** Entrar en la isla con la llave. */
    public static boolean enter(ServerPlayer p) {
        if (!Porpora.enter(p)) return false;
        IslandStory.arrive(p);
        return true;
    }

    public static void open(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        int open = 0, done = 0, grades = 0;
        for (IslandZone zone : IslandZone.sectors()) {
            int i = zone.ordinal();
            if (IslandAccess.isOpen(cap, zone)) open |= 1 << i;
            if (cap.getTrainingDay(zone.id) == Trainings.today(p)) done |= 1 << i;
            grades |= cap.getTrainingBest(zone.id) << (2 * i);
        }
        if (IslandAccess.isOpen(cap, IslandZone.CENTRO)) open |= 1 << IslandZone.CENTRO.ordinal();
        IslandSite here = here(p);
        PacketDistributor.sendToPlayer(p, new OpenIslandMapPacket(open, done, grades, here == null ? "" : here.id,
                NenConfig.COMMON.islandTravelCost.get()));
    }

    /** Lugar en el que está, o null. */
    static IslandSite here(ServerPlayer p) {
        return Porpora.isInside(p) ? IslandSite.near(p.getX(), p.getZ(), AT_SITE) : null;
    }

    private static boolean busy(ServerPlayer p) {
        return !Porpora.isInside(p) || BossArena.isInFight(p.getUUID()) || Trainings.isTraining(p) || !p.isAlive();
    }

    /** Un botón del mapa. */
    public static void act(ServerPlayer p, String action) {
        if (busy(p)) return;
        int sep = action.indexOf(':');
        String target = sep < 0 ? "" : action.substring(sep + 1);
        switch (sep < 0 ? action : action.substring(0, sep)) {
            case "guide" -> guide(p, IslandSite.byId(target));
            case "travel" -> travel(p, IslandSite.byId(target));
            case "train" -> train(p, IslandZone.byId(target));
            case "home" -> {
                IslandSite here = here(p);
                if (here == IslandSite.SANTUARIO || here == IslandSite.PUERTO) goHome(p);
                else p.displayClientMessage(Component.translatable("island.myhunterxh.home_where"), true);
            }
            default -> { }
        }
    }

    public static void goHome(ServerPlayer p) {
        if (!busy(p)) Porpora.leave(p);
    }

    private static void guide(ServerPlayer p, IslandSite site) {
        if (site == null) return;
        PacketDistributor.sendToPlayer(p, new GpsTargetPacket(new BlockPos(site.x, site.floor, site.z), false, site.key()));
    }

    private static void train(ServerPlayer p, IslandZone zone) {
        IslandTraining training = zone == null ? null : IslandTraining.of(zone);
        if (training != null && here(p) == training.site()) Trainings.start(p, training);
    }

    private static void travel(ServerPlayer p, IslandSite site) {
        INenCapability cap = NenCapabilityProvider.get(p);
        IslandSite here = here(p);
        if (site == null || site == here) return;
        if (here == null) {
            p.displayClientMessage(Component.translatable("island.myhunterxh.travel_where"), true);
            return;
        }
        if (!IslandAccess.isOpen(cap, site.zone)) {
            p.displayClientMessage(IslandAccess.lockedMessage(site.zone), true);
            return;
        }
        int cost = NenConfig.COMMON.islandTravelCost.get();
        if (cap.getJenny() < cost) {
            p.displayClientMessage(Component.translatable("island.myhunterxh.travel_poor", cost), true);
            return;
        }
        cap.setJenny(cap.getJenny() - cost);
        NenCapabilityProvider.sync(p);
        Porpora.travel(p, site);
    }
}
