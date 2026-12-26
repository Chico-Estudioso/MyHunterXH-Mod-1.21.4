package com.myhunterxh.block;

import com.myhunterxh.network.OpenAlchemyTablePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Mesa de Alquimia de la <b>Ciencia Quimera</b>: al interactuar abre su interfaz propia. Se recibe
 * al desbloquear el árbol de Hatsus y se replica con su propio crafteo (ver diseño). La lógica de
 * viales/recetas se irá añadiendo por fases; de momento abre el panel.
 */
public class AlchemyTableBlock extends Block {

    public AlchemyTableBlock(Properties properties) {
        super(properties);
    }

    private static void open(Level level, Player player) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayer(sp, new OpenAlchemyTablePacket());
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        open(level, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        open(level, player);
        return ItemInteractionResult.SUCCESS;
    }
}
