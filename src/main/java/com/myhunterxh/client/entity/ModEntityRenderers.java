package com.myhunterxh.client.entity;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Registro de los renderers de entidad (cliente, bus del mod). */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ModEntityRenderers {

    private ModEntityRenderers() {}

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.EXAMINER.get(), NenNpcRenderer::new);
        event.registerEntityRenderer(ModEntities.CANDIDATE.get(), NenNpcRenderer::new);
        event.registerEntityRenderer(ModEntities.NETERO.get(), NenNpcRenderer::new);
    }
}
