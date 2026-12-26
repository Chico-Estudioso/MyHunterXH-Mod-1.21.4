package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.block.AlchemyTableBlock;
import com.myhunterxh.block.ClanBannerEntity;
import com.myhunterxh.block.JennyVaultBlock;
import com.myhunterxh.block.MissionBoardBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Bloques del mod: tablon de misiones y lote decorativo del mundo HxH. */
public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MyHunterXH.MOD_ID);

    public static final DeferredBlock<MissionBoardBlock> MISSION_BOARD = BLOCKS.registerBlock("mission_board",
            MissionBoardBlock::new,
            BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.WOOD));

    public static final DeferredItem<BlockItem> MISSION_BOARD_ITEM =
            ModItems.ITEMS.registerSimpleBlockItem("mission_board", MISSION_BOARD);

    // --- Lote decorativo del mundo HxH ---
    // La mena de Nen emite un aura tenue (luz 5): visible a traves de bloques con En/Gyo.
    public static final DeferredBlock<Block> NEN_ORE = simple("nen_ore",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0F, 3.0F)
                    .requiresCorrectToolForDrops().sound(SoundType.STONE).lightLevel(s -> 5));

    public static final DeferredBlock<Block> NEN_CRYSTAL_BLOCK = simple("nen_crystal_block",
            BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).strength(2.5F)
                    .sound(SoundType.AMETHYST).lightLevel(s -> 6));

    /** Bloque de almacenamiento de Cristal de Nen refinado (9x). */
    public static final DeferredBlock<Block> REFINED_NEN_CRYSTAL_BLOCK = simple("refined_nen_crystal_block",
            BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).strength(3.0F, 6.0F)
                    .requiresCorrectToolForDrops().sound(SoundType.AMETHYST).lightLevel(s -> 10));

    public static final DeferredBlock<Block> HUNTER_ASSOCIATION_LAMP = simple("hunter_association_lamp",
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1.5F)
                    .sound(SoundType.LANTERN).lightLevel(s -> 15));

    public static final DeferredBlock<Block> EXAM_ARENA_TILE = simple("exam_arena_tile",
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(2.0F)
                    .requiresCorrectToolForDrops().sound(SoundType.STONE));

    public static final DeferredBlock<Block> MAFIA_FLOOR = simple("mafia_floor",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F)
                    .requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE_TILES));

    public static final DeferredBlock<Block> TRAINING_DUMMY = simple("training_dummy",
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F)
                    .sound(SoundType.WOOD));

    /** Estandarte del Clan: donde se funda. */
    public static final DeferredBlock<com.myhunterxh.block.ClanBannerBlock> CLAN_BANNER = BLOCKS.registerBlock("clan_banner",
            com.myhunterxh.block.ClanBannerBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5F, 1200.0F).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 9));

    /** El dibujo que lleva. */
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MyHunterXH.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ClanBannerEntity>> CLAN_BANNER_ENTITY = BLOCK_ENTITIES.register("clan_banner",
            () -> BlockEntityType.Builder.of(ClanBannerEntity::new, CLAN_BANNER.get()).build(null));

    public static final DeferredItem<BlockItem> CLAN_BANNER_ITEM = ModItems.ITEMS.registerSimpleBlockItem("clan_banner", CLAN_BANNER);

    /** Forja de Nen: hace armas y armaduras con las piezas de la caza. */
    public static final DeferredBlock<com.myhunterxh.block.NenForgeBlock> NEN_FORGE = BLOCKS.registerBlock("nen_forge",
            com.myhunterxh.block.NenForgeBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.5F)
                    .requiresCorrectToolForDrops().sound(SoundType.STONE).lightLevel(s -> 8));

    public static final DeferredItem<BlockItem> NEN_FORGE_ITEM =
            ModItems.ITEMS.registerSimpleBlockItem("nen_forge", NEN_FORGE);

    /** Cámara Acorazada de Jenny: cajero del Banco (monedero <-> monedas físicas). */
    public static final DeferredBlock<JennyVaultBlock> JENNY_VAULT = BLOCKS.registerBlock("jenny_vault",
            JennyVaultBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 6.0F)
                    .requiresCorrectToolForDrops().sound(SoundType.METAL));

    public static final DeferredItem<BlockItem> JENNY_VAULT_ITEM =
            ModItems.ITEMS.registerSimpleBlockItem("jenny_vault", JENNY_VAULT);

    /** Mesa de Alquimia de la Ciencia Quimera: se recibe al desbloquear los Hatsus. */
    public static final DeferredBlock<AlchemyTableBlock> ALCHEMY_TABLE = BLOCKS.registerBlock("alchemy_table",
            AlchemyTableBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3.5F, 6.0F)
                    .requiresCorrectToolForDrops().sound(SoundType.STONE).lightLevel(s -> 7));

    public static final DeferredItem<BlockItem> ALCHEMY_TABLE_ITEM =
            ModItems.ITEMS.registerSimpleBlockItem("alchemy_table", ALCHEMY_TABLE);

    public static final DeferredBlock<Block> AURA_LANTERN = simple("aura_lantern",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(1.5F)
                    .sound(SoundType.LANTERN).lightLevel(s -> 14));

    public static final DeferredBlock<Block> REINFORCED_MISSION_BOARD = simple("reinforced_mission_board",
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0F)
                    .sound(SoundType.WOOD));

    /** Piedra de Meditacion: medita encima (agachado y quieto) para regenerar aura y ganar XP. */
    public static final DeferredBlock<Block> MEDITATION_STONE = simple("meditation_stone",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.5F)
                    .requiresCorrectToolForDrops().sound(SoundType.AMETHYST).lightLevel(s -> 7));

    /** Los minerales de cada prestigio, en la piedra donde se esconden. */
    public static final java.util.Map<com.myhunterxh.prestige.Mineral, DeferredBlock<com.myhunterxh.block.MineralOreBlock>> MINERAL_ORES =
            new java.util.EnumMap<>(com.myhunterxh.prestige.Mineral.class);

    static {
        for (com.myhunterxh.prestige.Mineral m : com.myhunterxh.prestige.Mineral.values()) {
            DeferredBlock<com.myhunterxh.block.MineralOreBlock> ore = BLOCKS.registerBlock(m.id + "_ore",
                    props -> new com.myhunterxh.block.MineralOreBlock(m, props),
                    // Tan dura y con el mismo sonido y color en el mapa que la piedra en la que se esconde: si no, se la reconocería al picar.
                    switch (m) {
                        case ECOLITA -> BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.DEEPSLATE);
                        case BRASALMA -> BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.NETHERRACK);
                        case VACUITA -> BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.END_STONE);
                        case PURPURITA, ALBORITA -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5F, 6.0F)
                                .requiresCorrectToolForDrops().sound(SoundType.STONE);
                    });
            MINERAL_ORES.put(m, ore);
            ModItems.ITEMS.registerSimpleBlockItem(m.id + "_ore", ore);
        }
    }

    // --- Bloques de la Pórpora Dimensión (paleta del mundo púrpura) ---
    public static final DeferredBlock<Block> PORPORA_STONE = simple("porpora_stone",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5F, 6.0F)
                    .requiresCorrectToolForDrops().sound(SoundType.STONE));

    public static final DeferredBlock<Block> PORPORA_ROCK = simple("porpora_rock",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.0F, 6.0F)
                    .requiresCorrectToolForDrops().sound(SoundType.STONE));

    public static final DeferredBlock<Block> PORPORA_GRASS_BLOCK = simple("porpora_grass_block",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.6F)
                    .sound(SoundType.GRASS));

    public static final DeferredBlock<Block> PORPORA_LEAVES = simple("porpora_leaves",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.2F)
                    .sound(SoundType.GRASS));

    public static final DeferredBlock<Block> PORPORA_LOG = simple("porpora_log",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.0F)
                    .sound(SoundType.WOOD));

    /** Máquina del taller (capítulo 7 del arco 2). La pone y la quita el combate; no suelta nada. */
    public static final DeferredBlock<Block> AURA_EXTRACTOR = simple("aura_extractor",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(1.5F)
                    .noLootTable().sound(SoundType.COPPER).lightLevel(s -> 9));

    /** Roca de la cantera de Pórpora: no se pica, se rompe a puñetazos durante el entrenamiento. */
    public static final DeferredBlock<Block> AURA_ROCK = simple("aura_rock",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1.0F, 3600000.0F)
                    .noLootTable().sound(SoundType.AMETHYST).lightLevel(s -> 7));

    /** El corazón de una grieta del Sin Nombre: al tocarla empieza su prueba. */
    public static final DeferredBlock<Block> ECHO_RIFT = simple("echo_rift",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1.0F, 3600000.0F)
                    .noLootTable().noOcclusion().sound(SoundType.AMETHYST).lightLevel(s -> 15));

    /** La figura de cada jefe vencido en la Fila (id del jefe → bloque). */
    public static final java.util.Map<String, DeferredBlock<com.myhunterxh.block.TrophyBlock>> TROPHIES = trophies();

    private static java.util.Map<String, DeferredBlock<com.myhunterxh.block.TrophyBlock>> trophies() {
        java.util.Map<String, DeferredBlock<com.myhunterxh.block.TrophyBlock>> out = new java.util.LinkedHashMap<>();
        for (String boss : java.util.List.of("illumi", "hisoka", "razor", "pouf", "uvogin", "neferpitou", "meruem")) {
            DeferredBlock<com.myhunterxh.block.TrophyBlock> block = BLOCKS.registerBlock("trophy_" + boss, com.myhunterxh.block.TrophyBlock::new,
                    BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1.5F, 6.0F).noOcclusion().sound(SoundType.POLISHED_DEEPSLATE));
            ModItems.ITEMS.registerSimpleBlockItem("trophy_" + boss, block);
            out.put(boss, block);
        }
        return out;
    }

    private ModBlocks() {}

    /** Registra un bloque simple junto con su BlockItem (en ModItems.ITEMS). */
    private static DeferredBlock<Block> simple(String name, BlockBehaviour.Properties props) {
        DeferredBlock<Block> block = BLOCKS.registerBlock(name, Block::new, props);
        ModItems.ITEMS.registerSimpleBlockItem(name, block);
        return block;
    }

    public static void register(IEventBus modBus) {
        ContinentBlocks.init();
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}
