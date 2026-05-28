package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.items.HunterCard;
import com.myhunterxh.items.NenBook;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.items.SilverCupLeafItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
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

    public static final DeferredItem<Item> EXAMINER_SPAWN_EGG =
            ITEMS.registerItem("examiner_spawn_egg",
                    props -> new DeferredSpawnEggItem(com.myhunterxh.common.registry.ModEntities.EXAMINER,
                            0x2C3E50, 0xE74C3C, props));

    public static final DeferredItem<Item> CANDIDATE_SPAWN_EGG =
            ITEMS.registerItem("candidate_spawn_egg",
                    props -> new DeferredSpawnEggItem(com.myhunterxh.common.registry.ModEntities.CANDIDATE,
                            0x7F8C8D, 0x95A5A6, props));

    public static final DeferredItem<Item> NETERO_SPAWN_EGG =
            ITEMS.registerItem("netero_spawn_egg",
                    props -> new DeferredSpawnEggItem(com.myhunterxh.common.registry.ModEntities.NETERO,
                            0xECF0F1, 0xBDC3C7, props));

    public static final Supplier<CreativeModeTab> NEN_TAB = TABS.register("nen_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.myhunterxh.nen_tab"))
                    .icon(() -> SILVER_CUP_LEAF.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(SILVER_CUP_LEAF.get());
                        output.accept(HUNTER_CARD.get());
                        output.accept(NEN_BOOK.get());
                        output.accept(NEN_IMBUED_TOKEN.get());
                        output.accept(EXAMINER_SPAWN_EGG.get());
                        output.accept(CANDIDATE_SPAWN_EGG.get());
                        output.accept(NETERO_SPAWN_EGG.get());
                    })
                    .build());

    private ModItems() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
    }
}
