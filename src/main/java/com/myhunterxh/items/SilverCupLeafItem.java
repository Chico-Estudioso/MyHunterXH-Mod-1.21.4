package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        INenCapability cap = NenCapabilityProvider.get(player);

        if (!cap.isNenUnlocked()) {
            if (!level.isClientSide()) {
                player.displayClientMessage(
                        Component.translatable("item.myhunterxh.silver_cup_leaf.locked"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }

        // Toda la logica (asignacion del tipo) corre en servidor; el cliente solo
        // abre la pantalla cuando recibe el paquete con el tipo ya resuelto.
        if (!level.isClientSide() && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            // Primera vez: el tipo aun esta oculto -> la copa lo determina ahora.
            if (cap.getNenType() == com.myhunterxh.nen.NenType.UNKNOWN) {
                com.myhunterxh.nen.NenType rolled =
                        com.myhunterxh.nen.system.NenAssignment.roll(serverPlayer.getRandom());
                cap.setNenType(rolled);
                // El Transmutador despierta ademas una afinidad elemental aleatoria
                // (inspirado en Killua y su afinidad al rayo); determina su tecnica Mau.
                if (rolled == com.myhunterxh.nen.NenType.TRANSMUTER) {
                    cap.setElementAffinity(
                            com.myhunterxh.nen.ElementAffinity.rollReal(serverPlayer.getRandom()));
                }
                com.myhunterxh.nen.capability.NenCapabilityProvider.sync(serverPlayer);
            }
            level.playSound(null, player.blockPosition(),
                    ModSounds.REVEAL_TYPE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            // Abre la revelacion con el tipo ya resuelto en servidor.
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(serverPlayer,
                    new com.myhunterxh.network.OpenNenRevealPacket(cap.getNenType().getSerialName()));
            // Entrega automatica del NenBook personalizado del tipo.
            ItemStack book = NenBook.createFor(cap.getNenType());
            if (!player.getInventory().add(book)) {
                player.drop(book, false);
            }
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}
