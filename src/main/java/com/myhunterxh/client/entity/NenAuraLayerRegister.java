package com.myhunterxh.client.entity;

import com.myhunterxh.MyHunterXH;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Añade la {@link NenAuraLayer} (aura de Nen 3D) a los renderers del jugador (skin normal y "slim").
 * Rollback: quitar este handler y las partículas de aura siguen funcionando tal cual.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class NenAuraLayerRegister {

    private NenAuraLayerRegister() {}

    @SubscribeEvent
    public static void onAddLayers(final EntityRenderersEvent.AddLayers event) {
        for (net.minecraft.client.resources.PlayerSkin.Model skin : event.getSkins()) {
            var renderer = event.getSkin(skin);
            if (renderer instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new NenAuraLayer(playerRenderer));
            }
        }
    }
}
