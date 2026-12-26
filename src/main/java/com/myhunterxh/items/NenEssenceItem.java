package com.myhunterxh.items;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Esencia de Nen: consumible raro que AUMENTA de forma permanente el aura maxima del
 * usuario (config: cantidad por uso y tope acumulable). Al usarla recalcula el pool y lo
 * deja lleno. No hace nada si ya se alcanzo el tope. Solo con el Nen desbloqueado.
 */
public class NenEssenceItem extends DescribedItem {

    public NenEssenceItem(Properties properties) {
        super(() -> Component.translatable("item.myhunterxh.nen_essence.desc", Math.round(NenConfig.COMMON.essenceAuraBonus.get()), Math.round(NenConfig.COMMON.essenceAuraBonusCap.get())), properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        INenCapability cap = NenCapabilityProvider.get(player);

        if (cap == null || !cap.isNenUnlocked()) {
            if (!level.isClientSide()) {
                player.displayClientMessage(
                        Component.translatable("item.myhunterxh.nen_essence.locked"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            float bonusCap = NenConfig.COMMON.essenceAuraBonusCap.get().floatValue();
            float before = cap.getBonusMaxAura();
            float after = cap.addBonusMaxAura(
                    NenConfig.COMMON.essenceAuraBonus.get().floatValue(), bonusCap);
            if (after <= before) {
                player.displayClientMessage(
                        Component.translatable("item.myhunterxh.nen_essence.max"), true);
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            NenProgression.recalculate(cap);
            cap.setCurrentAura(cap.getMaxAura());
            NenCapabilityProvider.sync(serverPlayer);
            player.displayClientMessage(
                    Component.translatable("item.myhunterxh.nen_essence.used",
                            (int) cap.getMaxAura()), true);
            level.playSound(null, player.blockPosition(),
                    ModSounds.vanilla("item.totem.use"), SoundSource.PLAYERS, 0.7F, 1.2F);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}
