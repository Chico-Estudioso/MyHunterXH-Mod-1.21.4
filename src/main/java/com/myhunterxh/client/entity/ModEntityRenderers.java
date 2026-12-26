package com.myhunterxh.client.entity;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.render.ClanBannerRenderer;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.WorldNpcEntity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.util.function.Supplier;

/** Registro de los renderers de entidad (cliente, bus del mod). */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ModEntityRenderers {

    private ModEntityRenderers() {}

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.EXAMINER.get(), NenNpcRenderer::new);
        event.registerEntityRenderer(ModEntities.CANDIDATE.get(), NenNpcRenderer::new);
        event.registerEntityRenderer(ModEntities.NETERO.get(), NenNpcRenderer::new);
        event.registerEntityRenderer(ModEntities.NEN_BEAST.get(), NenBeastRenderer::new);
        // El proyectil de aura se dibuja como orbe 3D GeckoLib (NenProjectileRenderer); la estela de
        // partículas del servidor sigue emitiéndose aparte y lo complementa.
        event.registerEntityRenderer(ModEntities.NEN_PROJECTILE.get(), NenProjectileRenderer::new);
        event.registerEntityRenderer(ModEntities.CLAN_MEMBER.get(), ClanMemberRenderer::new);
        event.registerEntityRenderer(ModEntities.SMOKE_SOLDIER.get(), SmokeSoldierRenderer::new);
        event.registerEntityRenderer(ModEntities.CARCASS.get(), CarcassRenderer::new);
        ModEntities.ALPHAS.forEach((kind, type) -> event.registerEntityRenderer(type.get(), context -> new AlphaRenderer(context, kind)));
        for (Supplier<EntityType<MentorEntity>> mentor : ModEntities.mentorTypes()) {
            event.registerEntityRenderer(mentor.get(), NenNpcRenderer::new);
        }
        for (Supplier<EntityType<WorldNpcEntity>> npc : ModWorldNpcs.npcTypes()) {
            event.registerEntityRenderer(npc.get(), NenNpcRenderer::new);
        }
        event.registerEntityRenderer(ModWorldNpcs.JEFE_MAFIOSO.get(), NenNpcRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.CLAN_BANNER_ENTITY.get(), ClanBannerRenderer::new);
    }
}
