package com.myhunterxh.items;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.OpenCharacterCreationPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Perfil de Cazador: al usarlo abre la interfaz de creación de personaje (test de
 * personalidad → clan → resumen) si aún no se ha completado. Sirve para rehacer/abrir la
 * creación manualmente además del auto-abrir al entrar a un mundo nuevo.
 */
public class HunterProfileItem extends Item {

    public HunterProfileItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            INenCapability cap = NenCapabilityProvider.get(sp);
            if (cap.isCharacterCreated()) {
                sp.displayClientMessage(Component.translatable("character.myhunterxh.already"), true);
            } else {
                PacketDistributor.sendToPlayer(sp, new OpenCharacterCreationPacket());
            }
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.myhunterxh.hunter_profile.use"));
        Lore.add(tooltip, Component.translatable("item.myhunterxh.hunter_profile.desc"));
    }
}
