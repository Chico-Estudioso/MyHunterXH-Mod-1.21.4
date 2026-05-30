package com.myhunterxh.client;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.hud.NenHudRenderer;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.NenType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Registros de cliente en el bus del mod: capa de HUD, teclas y colores de items. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class NenClientModEvents {

    private NenClientModEvents() {}

    @SubscribeEvent
    public static void onRegisterGuiLayers(final RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL,
                MyHunterXH.id("nen_hud"), new NenHudRenderer());
    }

    @SubscribeEvent
    public static void onRegisterKeys(final RegisterKeyMappingsEvent event) {
        event.register(NenKeyMappings.TOGGLE_AURA);
        event.register(NenKeyMappings.TEN);
        event.register(NenKeyMappings.REN);
        event.register(NenKeyMappings.ZETSU);
        event.register(NenKeyMappings.KO);
        event.register(NenKeyMappings.KEN);
        event.register(NenKeyMappings.EN);
        event.register(NenKeyMappings.GYO);
    }

    /**
     * Registra un handler de color para TODOS los items: cuando un item está imbuido
     * de Nen, su textura se tiñe con el color del tipo (layer 0), igual que el Haki
     * en MinePiece. El color se multiplica pixel a pixel con la textura original.
     */
    @SubscribeEvent
    public static void onRegisterItemColors(final RegisterColorHandlersEvent.Items event) {
        Item[] allItems = BuiltInRegistries.ITEM.stream().toArray(Item[]::new);
        event.register((stack, tintIndex) -> {
            if (tintIndex != 0) return -1;
            Minecraft mc = Minecraft.getInstance();
            long gt = mc.level != null ? mc.level.getGameTime() : 0;
            if (!NenImbuedItem.isImbued(stack, gt)) return -1;
            NenType type = NenImbuedItem.imbuedType(stack);
            return 0xFF000000 | type.getColor();
        }, allItems);
    }
}
