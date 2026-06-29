package com.myhunterxh.items;

import com.myhunterxh.network.OpenCardBookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** El Libro de cartas: al usarlo, abre la interfaz para ver y usar tu colección de cartas. */
public class CardBookItem extends Item {

    public CardBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayer(sp, new OpenCardBookPacket());
        }
        return InteractionResult.SUCCESS;
    }
}
