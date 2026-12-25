package com.myhunterxh.common.registry;

import com.myhunterxh.expedition.BreathSaplingBlock;
import com.myhunterxh.expedition.HangingFruitBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.LinkedHashMap;
import java.util.Map;

/** Los bloques del Continente Oscuro. Sus texturas llevan el mismo nombre en {@code textures/block}. */
public final class ContinentBlocks {

    /** Todos, en el orden en que salen en la pestaña del creativo. */
    public static final Map<String, DeferredBlock<? extends Block>> ALL = new LinkedHashMap<>();

    // El Confín y lo que guarda no se rompe: si no, bastaría un pico para saltarse las Puertas.
    /** Con estos se habla con la mano: el altar de una guarida, el fuego de un faro y lo que queda de quien no volvió. */
    public static final DeferredBlock<Block> CALAMITY_ALTAR, EXPEDITION_BEACON, MEMORY_PLATE;

    static {
        fixed("confin_rock", MapColor.COLOR_GRAY, 0);
        fixed("confin_brick", MapColor.COLOR_GRAY, 0);
        fixed("confin_door", MapColor.COLOR_BLACK, 0);
        fixed("confin_rune", MapColor.COLOR_CYAN, 13);
        fixed("seal_stone", MapColor.COLOR_CYAN, 11);
        CALAMITY_ALTAR = fixed("calamity_altar", MapColor.GOLD, 9);
        EXPEDITION_BEACON = fixed("expedition_beacon", MapColor.COLOR_ORANGE, 15);
        MEMORY_PLATE = fixed("memory_plate", MapColor.GOLD, 7);

        stone("umbra_stone", MapColor.COLOR_GRAY, 1.6F, SoundType.DEEPSLATE, 0);
        soil("umbra_soil", MapColor.COLOR_BLACK, SoundType.ROOTED_DIRT);
        soil("umbra_moss", MapColor.WARPED_NYLIUM, SoundType.MOSS);
        stone("red_rock", MapColor.CRIMSON_NYLIUM, 1.6F, SoundType.BASALT, 0);
        soil("red_loam", MapColor.TERRACOTTA_ORANGE, SoundType.PACKED_MUD);
        stone("titan_bone", MapColor.SAND, 2.2F, SoundType.BONE_BLOCK, 0);
        soil("bone_dust", MapColor.SAND, SoundType.SAND);
        soil("mute_moss", MapColor.EMERALD, SoundType.WOOL);
        // La Selva Muda no hace ruido: ni al romperla.
        add("mute_log", Block::new, props(MapColor.WARPED_STEM, 2.0F).sound(SoundType.WOOL));
        add("mute_leaves", LeavesBlock::new, props(MapColor.EMERALD, 0.2F).sound(SoundType.WOOL).noOcclusion().randomTicks()
                .isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)
                .pushReaction(PushReaction.DESTROY));
        add("mute_lamp", Block::new, props(MapColor.COLOR_LIGHT_GREEN, 0.6F).sound(SoundType.WOOL).lightLevel(s -> 14));
        stone("rift_stone", MapColor.COLOR_PURPLE, 1.6F, SoundType.TUFF, 0);
        soil("rift_dust", MapColor.TERRACOTTA_PURPLE, SoundType.SAND);
        stone("rift_crystal", MapColor.COLOR_MAGENTA, 1.5F, SoundType.AMETHYST, 9);
        stone("salt_crust", MapColor.SNOW, 0.9F, SoundType.CALCITE, 0);
        stone("white_monolith", MapColor.QUARTZ, 8.0F, SoundType.CALCITE, 0);
        soil("ash", MapColor.COLOR_BLACK, SoundType.SAND);
        stone("cinder_rock", MapColor.NETHER, 1.8F, SoundType.BASALT, 9);
        stone("living_flesh", MapColor.CRIMSON_HYPHAE, 1.0F, SoundType.SLIME_BLOCK, 0);
        stone("vein_flesh", MapColor.COLOR_PINK, 1.0F, SoundType.SLIME_BLOCK, 7);
    }

    // El árbol del aliento. El brote y el fruto no tienen objeto de bloque: se plantan con la semilla y se cogen con la mano.
    public static final DeferredBlock<Block> BREATH_LOG = add("breath_log", Block::new, props(MapColor.QUARTZ, 2.0F).sound(SoundType.CHERRY_WOOD).lightLevel(s -> 5));
    public static final DeferredBlock<LeavesBlock> BREATH_LEAVES = add("breath_leaves", LeavesBlock::new, props(MapColor.COLOR_LIGHT_GREEN, 0.2F)
            .sound(SoundType.CHERRY_LEAVES).noOcclusion().randomTicks().lightLevel(s -> 7).isValidSpawn((s, l, p, t) -> false)
            .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<BreathSaplingBlock> BREATH_SAPLING = ModBlocks.BLOCKS.registerBlock("breath_sapling", BreathSaplingBlock::new,
            props(MapColor.COLOR_LIGHT_GREEN, 0.4F).noCollission().noOcclusion().sound(SoundType.CHERRY_SAPLING)
                    .lightLevel(s -> 5 + s.getValue(BreathSaplingBlock.FED) * 2).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<HangingFruitBlock> HANGING_FRUIT = ModBlocks.BLOCKS.registerBlock("hanging_fruit", HangingFruitBlock::new,
            props(MapColor.COLOR_LIGHT_GREEN, 0.2F).noCollission().noOcclusion().randomTicks().sound(SoundType.CHERRY_LEAVES)
                    .lightLevel(s -> s.getValue(HangingFruitBlock.RIPE) ? 12 : 4).pushReaction(PushReaction.DESTROY));

    private ContinentBlocks() {}

    /** Basta con llamarlo para que se registren. */
    static void init() {}

    private static BlockBehaviour.Properties props(MapColor color, float hard) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(hard);
    }

    private static DeferredBlock<Block> fixed(String name, MapColor color, int light) {
        return add(name, Block::new, props(color, 1).strength(-1.0F, 3600000.0F).noLootTable().sound(SoundType.POLISHED_DEEPSLATE).lightLevel(s -> light));
    }

    private static void stone(String name, MapColor color, float hard, SoundType sound, int light) {
        add(name, Block::new, props(color, hard).strength(hard, 6.0F).requiresCorrectToolForDrops().sound(sound).lightLevel(s -> light));
    }

    private static void soil(String name, MapColor color, SoundType sound) {
        add(name, Block::new, props(color, 0.6F).sound(sound));
    }

    private static <B extends Block> DeferredBlock<B> add(String name, java.util.function.Function<BlockBehaviour.Properties, B> make, BlockBehaviour.Properties props) {
        DeferredBlock<B> block = ModBlocks.BLOCKS.registerBlock(name, make, props);
        ModItems.ITEMS.registerSimpleBlockItem(name, block);
        ALL.put(name, block);
        return block;
    }
}
