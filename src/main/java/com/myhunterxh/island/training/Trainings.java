package com.myhunterxh.island.training;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.island.IslandAccess;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Los entrenamientos en marcha (uno por campo), sus reglas de entrada y sus premios. */
public final class Trainings {

    private static final Map<IslandTraining, Training> ACTIVE = new EnumMap<>(IslandTraining.class);

    private Trainings() {}

    public static boolean isTraining(ServerPlayer p) {
        return find(p) != null;
    }

    private static IslandTraining find(ServerPlayer p) {
        for (var e : ACTIVE.entrySet()) if (e.getValue().player == p) return e.getKey();
        return null;
    }

    /** Empieza un entrenamiento. Coloca al jugador en la salida. False si no puede (y le dice por qué). */
    public static boolean start(ServerPlayer p, IslandTraining training) {
        INenCapability cap = NenCapabilityProvider.get(p);
        IslandSite site = training.site();
        if (!Porpora.isInside(p) || BossArena.isInFight(p.getUUID()) || isTraining(p)) return false;
        if (!IslandAccess.isOpen(cap, training.zone)) {
            p.displayClientMessage(IslandAccess.lockedMessage(training.zone), true);
            return false;
        }
        if (ACTIVE.containsKey(training)) {
            p.displayClientMessage(Component.translatable("training.myhunterxh.occupied"), true);
            return false;
        }
        Porpora.travel(p, site);
        ACTIVE.put(training, training.create(p));
        return true;
    }

    public static void tick() {
        if (ACTIVE.isEmpty()) return;
        for (var e : List.copyOf(ACTIVE.entrySet())) {
            Training t = e.getValue();
            if (t.lost()) {
                stop(e.getKey());
                if (!t.player.hasDisconnected()) {
                    t.player.displayClientMessage(Component.translatable("training.myhunterxh.cancelled"), true);
                }
            } else if (t.tick()) {
                stop(e.getKey());
                reward(t.player, e.getKey(), t.grade(), t.score());
            }
        }
    }

    private static void stop(IslandTraining training) {
        Training t = ACTIVE.remove(training);
        if (t != null) t.close();
    }

    /** Lo deja a medias, sin premio. */
    public static void cancel(ServerPlayer p) {
        IslandTraining training = find(p);
        if (training != null) stop(training);
    }

    public static void cancelAll() {
        for (IslandTraining t : List.copyOf(ACTIVE.keySet())) stop(t);
    }

    /** Un puñetazo a un bloque. True si lo ha recibido una roca del entrenamiento del jugador. */
    public static boolean punch(ServerPlayer p, BlockPos pos) {
        return ACTIVE.get(IslandTraining.SIERRA) instanceof QuarryTraining q && q.player == p && q.punch(pos);
    }

    /** Ecos que le faltan al jugador en el bosque, del más cercano al más lejano. */
    public static List<Vec3> echoes(ServerPlayer p) {
        if (!(ACTIVE.get(IslandTraining.BOSQUE) instanceof HuntTraining h) || h.player != p) return List.of();
        return h.remaining().stream().sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p.position()))).toList();
    }

    public static long today(ServerPlayer p) {
        return p.server.overworld().getDayTime() / 24000L;
    }

    /** Reparte el premio. Esfuerzo y Jenny una vez al día por zona; la carta, con el primer oro. */
    public static void reward(ServerPlayer p, IslandTraining training, int grade, int score) {
        INenCapability cap = NenCapabilityProvider.get(p);
        String zone = training.zone.id;
        String mark = score == Integer.MAX_VALUE ? "—" : training.mark(score);
        if (grade == 0) {
            p.sendSystemMessage(Component.translatable("training.myhunterxh.failed", mark, training.marksText()));
            p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8F, 0.9F);
            return;
        }
        p.sendSystemMessage(Component.translatable("training.myhunterxh.done",
                Component.translatable("training.myhunterxh.grade" + grade), mark));
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 0.9F + grade * 0.1F);

        boolean firstGold = grade == 3 && cap.getTrainingBest(zone) < 3;
        cap.setTrainingBest(zone, Math.max(grade, cap.getTrainingBest(zone)));
        if (firstGold) {
            cap.addCard(training.card, 1);
            p.sendSystemMessage(Component.translatable("training.myhunterxh.card",
                    Component.translatable("item.myhunterxh.card_" + training.card)));
        }
        if (cap.getTrainingDay(zone) == today(p)) {
            p.sendSystemMessage(Component.translatable("training.myhunterxh.already_today"));
        } else {
            NenConfig c = NenConfig.COMMON;
            int effort = c.trainEffort[grade - 1].get();
            int jenny = (int) Math.round(c.trainJenny[grade - 1].get()
                    * (1 + c.trainJennyPerZone.get() * training.zone.ordinal()));
            int before = HunterAttributes.value(cap, training.attribute);
            cap.setTrainingDay(zone, today(p));
            cap.addJenny(jenny);
            HunterAttributes.award(p, cap, training.attribute, effort);
            p.sendSystemMessage(Component.translatable("training.myhunterxh.reward", jenny,
                    Component.translatable(training.attribute.key()), before, HunterAttributes.value(cap, training.attribute)));
        }
        NenCapabilityProvider.sync(p);
    }
}
