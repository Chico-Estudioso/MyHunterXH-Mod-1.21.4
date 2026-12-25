package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Prueba de Ren: al soltar (o caerse) el Ren se evalua cuanto se aguanto. Batir tu marca
 * personal otorga premios por <b>hito</b> de duracion superado: XP de Cazador y un pequeño
 * <b>bono permanente de aura maxima</b> que se acumula hasta un tope (compartido con las
 * Esencias de Nen). Solo premia hitos NUEVOS, asi que repetir la misma duracion no farmea:
 * hay que mejorar la marca. Valores en {@link NenConfig}.
 */
public final class NenRenTest {

    private NenRenTest() {}

    /** Evalua un Ren recien terminado de {@code heldTicks} de duracion y reparte premios. */
    public static void reward(ServerPlayer player, INenCapability cap, int heldTicks) {
        if (heldTicks <= 0) return;
        int milestone = NenConfig.COMMON.renTestMilestoneTicks.get();
        if (milestone <= 0) return;

        int oldMilestones = cap.getRenRecordTicks() / milestone;
        boolean newRecord = heldTicks > cap.getRenRecordTicks();
        if (newRecord) {
            cap.setRenRecordTicks(heldTicks);
        }

        int reachedMilestones = heldTicks / milestone;
        int gained = reachedMilestones - oldMilestones;
        if (gained <= 0) {
            if (newRecord) {
                player.displayClientMessage(Component.translatable("nen.myhunterxh.ren_test.record", seconds(heldTicks)), true);
            }
            return;
        }

        int xp = gained * NenConfig.COMMON.renTestXpPerMilestone.get();
        if (xp > 0) {
            xp = cap.addHunterXP(xp);
        }

        float auraCap = NenConfig.COMMON.essenceAuraBonusCap.get().floatValue();
        float auraInc = gained * NenConfig.COMMON.renTestAuraPerMilestone.get().floatValue();
        float before = cap.getBonusMaxAura();
        float gainedAura = cap.addBonusMaxAura(auraInc, auraCap) - before;

        Component aura = gainedAura >= 0.5F ? Component.translatable("nen.myhunterxh.ren_test.aura", (int) gainedAura)
                : Component.translatable("nen.myhunterxh.ren_test.capped");
        player.displayClientMessage(Component.translatable("nen.myhunterxh.ren_test.passed", seconds(heldTicks), xp, aura), true);

        player.level().playSound(null, player.blockPosition(),
                ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.6F, 1.4F);
    }

    private static int seconds(int ticks) {
        return ticks / 20;
    }
}
