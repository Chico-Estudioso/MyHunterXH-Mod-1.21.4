package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.quimera.Preps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Meditacion sobre la Piedra de Meditacion: si el jugador esta <b>agachado y quieto</b>
 * junto a una {@link ModBlocks#MEDITATION_STONE}, regenera aura y gana XP de Cazador en
 * intervalos. La XP tiene un <b>tope diario</b> (por dia de juego) para evitar el farmeo
 * dejandolo en AFK. Solo servidor; valores en {@link NenConfig}.
 */
public final class NenMeditation {

    private NenMeditation() {}

    /** Avanza un intervalo de meditacion. Devuelve true si cambio algo (para sincronizar). */
    public static boolean tick(ServerPlayer player, INenCapability cap) {
        if (!player.isShiftKeyDown()) return false;
        if (NenRegeneration.isMoving(player)) return false;
        int interval = NenConfig.COMMON.meditationIntervalTicks.get();
        if (interval <= 0 || player.tickCount % interval != 0) return false;
        if (!nearMeditationStone(player)) return false;

        // Reinicio del contador diario al cambiar de dia de juego.
        long day = player.serverLevel().getDayTime() / 24000L;
        if (cap.getMeditationDay() != day) {
            cap.setMeditationDay(day);
            cap.setMeditationXpToday(0);
        }

        boolean changed = false;
        HunterAttributes.train(player, cap, com.myhunterxh.nen.HunterAttribute.CONTROL,
                NenConfig.COMMON.attrEffortMeditation.get());

        // Regen de aura (siempre que falte aura).
        float more = Preps.meditationMult(cap);
        float auraGain = NenConfig.COMMON.meditationAuraPerInterval.get().floatValue() * more;
        if (auraGain > 0.0F && cap.getCurrentAura() < cap.getMaxAura()) {
            cap.addAura(auraGain);
            changed = true;
        }

        // XP de Cazador, limitada por el tope diario.
        int dailyCap = NenConfig.COMMON.meditationDailyXpCap.get();
        int perInterval = Math.round(NenConfig.COMMON.meditationXpPerInterval.get() * more);
        if (perInterval > 0 && cap.getMeditationXpToday() < dailyCap) {
            int grant = Math.min(perInterval, dailyCap - cap.getMeditationXpToday());
            if (grant > 0) {
                cap.addHunterXP(grant);
                cap.addMeditationXpToday(grant);
                cap.addMeditationXpTotal(grant); // metrica de logros de Nen
                NenProgression.recalculate(cap);
                changed = true;
            }
        }

        if (changed) {
            boolean capped = cap.getMeditationXpToday() >= dailyCap;
            player.displayClientMessage(Component.translatable(
                    capped ? "nen.myhunterxh.meditating.capped" : "nen.myhunterxh.meditating"),
                    true);
        }
        return changed;
    }

    private static boolean nearMeditationStone(ServerPlayer player) {
        BlockPos base = player.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-1, -1, -1), base.offset(1, 1, 1))) {
            if (player.level().getBlockState(p).is(ModBlocks.MEDITATION_STONE.get())) {
                return true;
            }
        }
        return false;
    }
}
