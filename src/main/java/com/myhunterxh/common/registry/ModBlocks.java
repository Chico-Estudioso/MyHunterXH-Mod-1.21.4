package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.block.MissionBoardBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Bloques del mod (tablon de misiones). */
public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MyHunterXH.MOD_ID);

    public static final DeferredBlock<MissionBoardBlock> MISSION_BOARD = BLOCKS.register("mission_board",
            () -> new MissionBoardBlock(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.WOOD).noLootTable()));

    public static final DeferredItem<BlockItem> MISSION_BOARD_ITEM =
            ModItems.ITEMS.registerSimpleBlockItem("mission_board", MISSION_BOARD);

    private ModBlocks() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
