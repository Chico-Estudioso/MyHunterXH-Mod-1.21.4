package com.myhunterxh.prestige;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.Harvest;
import com.myhunterxh.hunt.HuntEvents;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.hunt.Trick;
import com.myhunterxh.hunt.Wounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.TrackerPacket;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;

/** El Ojo rastreador: dónde está la presa sin estudiar más cercana y qué letra daría ahora cada parte de la que se está cazando. */
public final class Tracker {

    /** Más lejos que esto, o pasado este tiempo sin tocarla, ya no se la está cazando. */
    private static final double CHASE = 40;
    private static final int CHASE_TICKS = 200;

    /** A quién se le ha mandado algo por última vez: para callarse una sola vez cuando deja de haberlo. */
    private static final Map<ServerPlayer, Boolean> SHOWN = new WeakHashMap<>();

    private Tracker() {}

    /** Dos veces por segundo. */
    static void tick(ServerPlayer p, INenCapability cap) {
        TrackerPacket now = cap.prestige().uses(PrestigeTool.OJO) ? look(p, cap) : TrackerPacket.NOTHING;
        boolean any = !now.near().isEmpty() || !now.foe().isEmpty();
        if (any || SHOWN.getOrDefault(p, false)) PacketDistributor.sendToPlayer(p, now);
        SHOWN.put(p, any);
    }

    public static TrackerPacket look(ServerPlayer p, INenCapability cap) {
        LivingEntity near = p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(NenConfig.COMMON.trackerRadius.get()),
                e -> isPrey(e) && !cap.hunt().isStudied(PreyBook.of(e))).stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
        LivingEntity foe = p.getLastHurtMob();
        if (foe != null && (!isPrey(foe) || !Wounds.isOpen(foe) || !p.getUUID().equals(Wounds.hunter(foe)) || foe.level() != p.level()
                || p.distanceTo(foe) > CHASE || p.tickCount - p.getLastHurtMobTimestamp() > CHASE_TICKS)) foe = null;
        return new TrackerPacket(near == null ? "" : PreyBook.of(near).id(), near == null ? 0 : near.getX(), near == null ? 0 : near.getY(0.5),
                near == null ? 0 : near.getZ(), foe == null ? "" : PreyBook.of(foe).id(), foe == null ? new int[0] : grades(p, foe));
    }

    private static boolean isPrey(LivingEntity e) {
        Prey prey = e instanceof Player || !e.isAlive() || e.isBaby() ? null : PreyBook.of(e);
        return prey != null && !StoryEncounters.belongsToStory(e)
                && (prey.kind() != Prey.Kind.PERSON || NenCapabilityProvider.get(e).isNenUnlocked());
    }

    /** La letra que daría cada parte con un pulso perfecto si cayera ahora mismo; -1 si se perdería. */
    private static int[] grades(Player p, LivingEntity foe) {
        double spoil = Trick.spoil(p, NenConfig.COMMON.huntSpoil.get());
        Prey prey = PreyBook.of(foe);
        Grade ceiling = Grade.ceiling(HuntEvents.levelOf(foe, prey));
        return prey.parts().stream().mapToInt(part -> {
            Grade g = ceiling.with(Harvest.note(part, 100, Wounds.of(foe), Wounds.unseen(foe), spoil));
            return g == null ? -1 : g.ordinal();
        }).toArray();
    }
}
