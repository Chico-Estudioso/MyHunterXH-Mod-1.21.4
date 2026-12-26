package com.myhunterxh.items;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Nucleo de Aura: consumible caro (9 Gemas de Nen) que RECARGA por completo el aura del
 * usuario al instante. Tras usarlo entra en un cooldown largo (config, 2 min por defecto)
 * antes de poder consumir otro. Solo funciona con el Nen desbloqueado.
 */
public class AuraCoreItem extends DescribedItem {

    public AuraCoreItem(Properties properties) {
        super(() -> Component.translatable("item.myhunterxh.aura_core.desc", NenConfig.COMMON.auraCoreCooldownTicks.get() / 1200), properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        INenCapability cap = NenCapabilityProvider.get(player);

        if (cap == null || !cap.isNenUnlocked()) {
            if (!level.isClientSide()) {
                player.displayClientMessage(
                        Component.translatable("item.myhunterxh.aura_core.locked"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        if (cap.getCurrentAura() >= cap.getMaxAura()) {
            if (!level.isClientSide()) {
                player.displayClientMessage(
                        Component.translatable("item.myhunterxh.aura_core.full"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            cap.setCurrentAura(cap.getMaxAura());
            NenCapabilityProvider.sync(serverPlayer);
            level.playSound(null, player.blockPosition(),
                    ModSounds.vanilla("block.beacon.activate"), SoundSource.PLAYERS, 0.8F, 1.4F);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        // El cooldown se aplica en ambos lados (el servidor lo sincroniza para la UI).
        player.getCooldowns().addCooldown(this, NenConfig.COMMON.auraCoreCooldownTicks.get());
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}
