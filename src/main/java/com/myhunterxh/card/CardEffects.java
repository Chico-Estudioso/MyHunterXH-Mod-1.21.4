package com.myhunterxh.card;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Relative;

import java.util.Set;

/** Efectos concretos de las cartas de utilidad. Cada método es un {@link CardEffect}. */
public final class CardEffects {

    private CardEffects() {}

    /** Regreso: teletransporta al jugador al spawn del mundo (base). */
    public static boolean returnHome(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5,
                Set.<Relative>of(), player.getYRot(), player.getXRot(), true);
        player.displayClientMessage(Component.translatable("card.effect.myhunterxh.return"), true);
        return true;
    }

    /** Segundo aire: recarga el aura del jugador al máximo (no afecta a la vida). */
    public static boolean secondWind(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (cap == null || !cap.isNenUnlocked()) {
            player.displayClientMessage(Component.translatable("boss.myhunterxh.locked"), true);
            return false;
        }
        cap.setCurrentAura(cap.getMaxAura());
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(Component.translatable("card.effect.myhunterxh.second_wind"), true);
        return true;
    }

    /** Aplica un efecto de poción leve y utilitario. */
    public static boolean potion(ServerPlayer player, Holder<MobEffect> effect, int durationTicks, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, durationTicks, amplifier));
        return true;
    }
}
