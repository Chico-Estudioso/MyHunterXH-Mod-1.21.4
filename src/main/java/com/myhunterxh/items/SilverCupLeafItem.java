package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Copa con Hoja: revela el tipo de Nen del jugador. Solo funciona si nenUnlocked=true.
 * En cliente abre {@code NenRevealScreen}; en servidor entrega el NenBook del tipo.
 */
public class SilverCupLeafItem extends Item {

    public SilverCupLeafItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        INenCapability cap = NenCapabilityProvider.get(player);

        if (!cap.isNenUnlocked()) {
            if (!level.isClientSide()) {
                player.displayClientMessage(
                        Component.translatable("item.myhunterxh.silver_cup_leaf.locked"), true);
            }
            return InteractionResult.FAIL;
        }

        if (level.isClientSide()) {
            com.myhunterxh.client.ClientScreenOpener.openReveal(cap.getNenType());
        } else {
            level.playSound(null, player.blockPosition(),
                    com.myhunterxh.common.registry.ModSounds.vanilla("item.totem.use"), SoundSource.PLAYERS, 1.0F, 1.0F);
            // Entrega automatica del NenBook personalizado del tipo.
            ItemStack book = NenBook.createFor(cap.getNenType());
            if (!player.getInventory().add(book)) {
                player.drop(book, false);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
