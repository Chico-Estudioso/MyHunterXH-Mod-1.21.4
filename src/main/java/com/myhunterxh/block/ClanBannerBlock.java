package com.myhunterxh.block;

import com.mojang.serialization.MapCodec;
import com.myhunterxh.company.Clans;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** El Estandarte del Clan: donde se funda y desde donde se lleva. Con un clan detrás no se puede romper: se recoge mudándose. */
public class ClanBannerBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public static final MapCodec<ClanBannerBlock> CODEC = simpleCodec(ClanBannerBlock::new);
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 16, 11);

    public ClanBannerBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ClanBannerEntity(pos, state); }

    @Override
    protected MapCodec<ClanBannerBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (level instanceof ServerLevel world && Clans.of(world.getServer()).at(pos) != null) return 0;
        return super.getDestroyProgress(state, player, level, pos);
    }

    /** En creativo se rompe de un toque sin pasar por lo de arriba. */
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean harvest, net.minecraft.world.level.material.FluidState fluid) {
        if (level instanceof ServerLevel world && Clans.of(world.getServer()).at(pos) != null) return false;
        return super.onDestroyedByPlayer(state, level, pos, player, harvest, fluid);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) Clans.use(p, pos);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof BannerItem && player instanceof ServerPlayer p
                && Clans.fly(p, pos, hand == InteractionHand.MAIN_HAND ? p.getInventory().selected : Inventory.SLOT_OFFHAND)) return ItemInteractionResult.SUCCESS;
        useWithoutItem(state, level, pos, player, hit);
        return ItemInteractionResult.SUCCESS;
    }
}
