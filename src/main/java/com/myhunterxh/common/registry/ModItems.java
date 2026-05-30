package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.items.HunterCard;
import com.myhunterxh.items.JennyItem;
import com.myhunterxh.items.NenBook;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.items.SilverCupLeafItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** Registro de items del mod y de la pestania creativa. */
public final class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(MyHunterXH.MOD_ID);

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MyHunterXH.MOD_ID);

    public static final DeferredHolder<Item, SilverCupLeafItem> SILVER_CUP_LEAF =
            ITEMS.registerItem("silver_cup_leaf", SilverCupLeafItem::new,
                    new Item.Properties().stacksTo(1));

    public static final DeferredHolder<Item, HunterCard> HUNTER_CARD =
            ITEMS.registerItem("hunter_card", HunterCard::new,
                    new Item.Properties().stacksTo(1));

    public static final DeferredHolder<Item, NenBook> NEN_BOOK =
            ITEMS.registerItem("nen_book", NenBook::new,
                    new Item.Properties().stacksTo(1));

    public static final DeferredHolder<Item, NenImbuedItem> NEN_IMBUED_TOKEN =
            ITEMS.registerItem("nen_imbued_token", NenImbuedItem::new,
                    new Item.Properties());

    public static final DeferredHolder<Item, Item> SILVA_CARD =
            ITEMS.registerItem("silva_card", Item::new, new Item.Properties().stacksTo(16));

    /** Pistola de Nen conjurada por la Mau del Conjurador (5 balas, se disipa al vaciarse). */
    public static final DeferredHolder<Item, com.myhunterxh.items.ConjuredNenPistolItem> NEN_PISTOL =
            ITEMS.registerItem("nen_pistol",
                    com.myhunterxh.items.ConjuredNenPistolItem::new,
                    new Item.Properties().stacksTo(1));

    /** Moneda del mundo HxH. Se obtiene completando misiones y se gasta en NPCs. */
    public static final DeferredHolder<Item, JennyItem> JENNY =
            ITEMS.registerItem("jenny", JennyItem::new, new Item.Properties().stacksTo(64));

    // ── Colores recurrentes de los huevos (tono base · tono de moteado) ──────────
    // El moteado de cada usuario de Nen reutiliza el color de su tipo (coherencia con
    // el HUD); la asociacion de cazadores usa su dorado y la mafia su rojo oscuro.
    private static final int HUNTER_GOLD = 0xE8C24A;
    private static final int ENH  = 0xFFD700; // Potenciador
    private static final int TRA  = 0x1E90FF; // Transmutador
    private static final int EMI  = 0xFF2020; // Emisor
    private static final int CON  = 0x32CD32; // Conjurador
    private static final int MAN  = 0x9B30FF; // Manipulador
    private static final int SPE  = 0xFF69B4; // Especialista

    // ── Huevos de entidades del examen ───────────────────────────────────────────
    public static final DeferredItem<SpawnEggItem> EXAMINER_SPAWN_EGG =
            ITEMS.registerItem("examiner_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModEntities.EXAMINER, 0x2B2B33, HUNTER_GOLD, props));

    public static final DeferredItem<SpawnEggItem> CANDIDATE_SPAWN_EGG =
            ITEMS.registerItem("candidate_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModEntities.CANDIDATE, 0x9AA0A6, 0xCFD6DC, props));

    public static final DeferredItem<SpawnEggItem> NETERO_SPAWN_EGG =
            ITEMS.registerItem("netero_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModEntities.NETERO, 0x7A1F1F, HUNTER_GOLD, props));

    // Huevos de mentores PRINCIPIANTE (fase 4.2)
    public static final DeferredItem<SpawnEggItem> GON_SPAWN_EGG =
            ITEMS.registerItem("gon_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.GON, 0x2F7A2F, ENH, props));
    public static final DeferredItem<SpawnEggItem> KILLUA_SPAWN_EGG =
            ITEMS.registerItem("killua_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.KILLUA, 0x5B7FA6, TRA, props));
    public static final DeferredItem<SpawnEggItem> LEORIO_SPAWN_EGG =
            ITEMS.registerItem("leorio_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.LEORIO, 0x8A6E4B, EMI, props));
    public static final DeferredItem<SpawnEggItem> KURAPIKA_SPAWN_EGG =
            ITEMS.registerItem("kurapika_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.KURAPIKA, 0xCBA135, CON, props));
    public static final DeferredItem<SpawnEggItem> ILLUMI_SPAWN_EGG =
            ITEMS.registerItem("illumi_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.ILLUMI, 0x1A1A1F, MAN, props));
    public static final DeferredItem<SpawnEggItem> PAIRO_SPAWN_EGG =
            ITEMS.registerItem("pairo_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.PAIRO, 0x6B4A2F, SPE, props));

    // Huevos de mentores AVANZADO (fase 4.3)
    public static final DeferredItem<SpawnEggItem> BISCUIT_SPAWN_EGG =
            ITEMS.registerItem("biscuit_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.BISCUIT, 0xE89AB0, ENH, props));
    public static final DeferredItem<SpawnEggItem> HISOKA_SPAWN_EGG =
            ITEMS.registerItem("hisoka_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.HISOKA, 0xB02A5A, TRA, props));
    public static final DeferredItem<SpawnEggItem> RAZOR_SPAWN_EGG =
            ITEMS.registerItem("razor_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.RAZOR, 0x356E8F, EMI, props));
    public static final DeferredItem<SpawnEggItem> SHIZUKU_SPAWN_EGG =
            ITEMS.registerItem("shizuku_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.SHIZUKU, 0x2B2B33, CON, props));
    public static final DeferredItem<SpawnEggItem> KORTOPI_SPAWN_EGG =
            ITEMS.registerItem("kortopi_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.KORTOPI, 0x4A3A2A, CON, props));
    public static final DeferredItem<SpawnEggItem> POUF_SPAWN_EGG =
            ITEMS.registerItem("pouf_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.POUF, 0x2A2D6E, MAN, props));

    // Huevos de mentores MAESTRO (fase 4.4)
    public static final DeferredItem<SpawnEggItem> UVOGIN_SPAWN_EGG =
            ITEMS.registerItem("uvogin_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.UVOGIN, 0x6B4A2F, ENH, props));
    public static final DeferredItem<SpawnEggItem> SILVA_SPAWN_EGG =
            ITEMS.registerItem("silva_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.SILVA, 0xCFCFD6, TRA, props));
    public static final DeferredItem<SpawnEggItem> MERUEM_SPAWN_EGG =
            ITEMS.registerItem("meruem_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.MERUEM, 0x4B6B4B, EMI, props));
    public static final DeferredItem<SpawnEggItem> NEFERPITOU_SPAWN_EGG =
            ITEMS.registerItem("neferpitou_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.NEFERPITOU, 0xE6E6E6, CON, props));
    public static final DeferredItem<SpawnEggItem> MOREL_SPAWN_EGG =
            ITEMS.registerItem("morel_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.MOREL, 0x2A2A2A, MAN, props));
    public static final DeferredItem<SpawnEggItem> GING_SPAWN_EGG =
            ITEMS.registerItem("ging_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.GING, 0x4A6B2F, SPE, props));

    // Spawn eggs de NPCs del mundo (para testing y modo creativo)
    public static final DeferredItem<SpawnEggItem> CAZADOR_NOVEL_EGG =
            ITEMS.registerItem("cazador_novel_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.CAZADOR_NOVEL, 0x4B6B2F, HUNTER_GOLD, props));
    public static final DeferredItem<SpawnEggItem> CAZADOR_EXPERIMENTADO_EGG =
            ITEMS.registerItem("cazador_experimentado_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.CAZADOR_EXPERIMENTADO, 0x2F5F4F, HUNTER_GOLD, props));
    public static final DeferredItem<SpawnEggItem> CAZADOR_ELITE_EGG =
            ITEMS.registerItem("cazador_elite_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.CAZADOR_ELITE, 0x1E3A6E, ENH, props));
    public static final DeferredItem<SpawnEggItem> MAFIA_GUARD_EGG =
            ITEMS.registerItem("mafia_guard_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.MAFIA_GUARD, 0x1A1A1A, 0x8A0000, props));
    public static final DeferredItem<SpawnEggItem> JEFE_MAFIOSO_EGG =
            ITEMS.registerItem("jefe_mafioso_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.JEFE_MAFIOSO, 0x241A14, HUNTER_GOLD, props));
    public static final DeferredItem<SpawnEggItem> CAZADOR_RENEGADO_EGG =
            ITEMS.registerItem("cazador_renegado_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.CAZADOR_RENEGADO, 0x5A1E1E, EMI, props));

    public static final Supplier<CreativeModeTab> NEN_TAB = TABS.register("nen_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.myhunterxh.nen_tab"))
                    .icon(() -> HUNTER_CARD.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(SILVER_CUP_LEAF.get());
                        output.accept(HUNTER_CARD.get());
                        output.accept(NEN_BOOK.get());
                        output.accept(NEN_IMBUED_TOKEN.get());
                        output.accept(SILVA_CARD.get());
                        output.accept(JENNY.get());
                        output.accept(ModBlocks.MISSION_BOARD_ITEM.get());
                        output.accept(EXAMINER_SPAWN_EGG.get());
                        output.accept(CANDIDATE_SPAWN_EGG.get());
                        output.accept(NETERO_SPAWN_EGG.get());
                        output.accept(GON_SPAWN_EGG.get());
                        output.accept(KILLUA_SPAWN_EGG.get());
                        output.accept(LEORIO_SPAWN_EGG.get());
                        output.accept(KURAPIKA_SPAWN_EGG.get());
                        output.accept(ILLUMI_SPAWN_EGG.get());
                        output.accept(PAIRO_SPAWN_EGG.get());
                        output.accept(BISCUIT_SPAWN_EGG.get());
                        output.accept(HISOKA_SPAWN_EGG.get());
                        output.accept(RAZOR_SPAWN_EGG.get());
                        output.accept(SHIZUKU_SPAWN_EGG.get());
                        output.accept(KORTOPI_SPAWN_EGG.get());
                        output.accept(POUF_SPAWN_EGG.get());
                        output.accept(UVOGIN_SPAWN_EGG.get());
                        output.accept(SILVA_SPAWN_EGG.get());
                        output.accept(MERUEM_SPAWN_EGG.get());
                        output.accept(NEFERPITOU_SPAWN_EGG.get());
                        output.accept(MOREL_SPAWN_EGG.get());
                        output.accept(GING_SPAWN_EGG.get());
                        // NPCs del mundo
                        output.accept(CAZADOR_NOVEL_EGG.get());
                        output.accept(CAZADOR_EXPERIMENTADO_EGG.get());
                        output.accept(CAZADOR_ELITE_EGG.get());
                        output.accept(MAFIA_GUARD_EGG.get());
                        output.accept(JEFE_MAFIOSO_EGG.get());
                        output.accept(CAZADOR_RENEGADO_EGG.get());
                    })
                    .build());

    private ModItems() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
    }
}
