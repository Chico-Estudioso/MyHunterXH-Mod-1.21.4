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
                player.displayClientMessage(Component.literal(
                        "§bPrueba de Ren: §fnuevo récord §a" + seconds(heldTicks) + "s"), true);
            }
            return;
        }

        int xp = gained * NenConfig.COMMON.renTestXpPerMilestone.get();
        if (xp > 0) {
            cap.addHunterXP(xp);
        }

        float auraCap = NenConfig.COMMON.essenceAuraBonusCap.get().floatValue();
        float auraInc = gained * NenConfig.COMMON.renTestAuraPerMilestone.get().floatValue();
        float before = cap.getBonusMaxAura();
        float gainedAura = cap.addBonusMaxAura(auraInc, auraCap) - before;

        StringBuilder msg = new StringBuilder("§b¡Prueba de Ren superada! §fRécord: §a")
                .append(seconds(heldTicks)).append("s §7(");
        boolean any = false;
        if (xp > 0) { msg.append("+").append(xp).append(" XP"); any = true; }
        if (gainedAura >= 0.5F) {
            if (any) msg.append(", ");
            msg.append("+").append((int) gainedAura).append(" aura máx");
            any = true;
        } else if (auraInc > 0.0F) {
            if (any) msg.append(", ");
            msg.append("aura máx al tope");
        }
        msg.append("§7)");
        player.displayClientMessage(Component.literal(msg.toString()), true);

        player.level().playSound(null, player.blockPosition(),
                ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.6F, 1.4F);
    }

    private static int seconds(int ticks) {
        return ticks / 20;
    }
}
