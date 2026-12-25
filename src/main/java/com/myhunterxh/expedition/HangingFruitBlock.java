package com.myhunterxh.expedition;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** El fruto del árbol del aliento. Se coge maduro y vuelve a salir. */
public class HangingFruitBlock extends Block {

    public static final BooleanProperty RIPE = BooleanProperty.create("ripe");

    private static final VoxelShape GROWN = Block.box(4, 4, 4, 12, 16, 12), YOUNG = Block.box(6, 9, 6, 10, 16, 10);

    public HangingFruitBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(RIPE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(RIPE); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(RIPE) ? GROWN : YOUNG;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.above()).getBlock() instanceof LeavesBlock;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos otherPos,
                                     BlockState other, RandomSource random) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(RIPE) && random.nextDouble() < NenConfig.COMMON.fruitRipen.get()) level.setBlockAndUpdate(pos, state.setValue(RIPE, true));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(RIPE)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            server.setBlockAndUpdate(pos, state.setValue(RIPE, false));
            ItemStack fruit = new ItemStack(ModItems.BREATH_FRUIT.get());
            if (!player.getInventory().add(fruit)) player.drop(fruit, false);
            server.playSound(null, pos, ModSounds.vanilla("block.cave_vines.pick_berries"), SoundSource.BLOCKS, 1.0F, 0.9F);
        }
        return InteractionResult.SUCCESS;
    }
}
