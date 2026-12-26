package com.myhunterxh.client;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.hud.NenFeedbackOverlay;
import com.myhunterxh.client.hud.NenHudRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import com.myhunterxh.client.particle.AuraParticle;
import com.myhunterxh.common.registry.ModParticles;

/** Registros de cliente en el bus del mod: capa de HUD y teclas del Nen. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class NenClientModEvents {

    private NenClientModEvents() {}

    private static java.util.List<net.minecraft.world.item.Item> imbuable() {
        java.util.List<net.minecraft.world.item.Item> all = new java.util.ArrayList<>();
        for (String material : new String[] {"wooden", "stone", "iron", "golden", "diamond", "netherite"}) {
            for (String tool : new String[] {"sword", "pickaxe", "axe", "shovel", "hoe"}) {
                all.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(material + "_" + tool)));
            }
        }
        all.add(com.myhunterxh.common.registry.ModItems.NEN_IMBUED_TOKEN.get());
        return all;
    }

    @SubscribeEvent
    public static void onRegisterSkies(final net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent event) {
        event.register(MyHunterXH.id("sin_nombre"), new com.myhunterxh.client.render.NamelessSky());
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(final RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL,
                MyHunterXH.id("nen_hud"), new NenHudRenderer());
        // El feedback (toasts y destellos) se dibuja por encima del HUD.
        event.registerAbove(MyHunterXH.id("nen_hud"),
                MyHunterXH.id("nen_feedback"), new NenFeedbackOverlay());
        // Brújula del GPS del Teléfono.
        event.registerAbove(MyHunterXH.id("nen_feedback"),
                MyHunterXH.id("phone_compass"), new com.myhunterxh.client.hud.PhoneCompassOverlay());
        // Lectura del rival con Gyo.
        event.registerAbove(MyHunterXH.id("phone_compass"),
                MyHunterXH.id("gyo_reading"), new com.myhunterxh.client.hud.GyoReadingOverlay());
        // Nodos abiertos o cerrados por el Ojo de Aura.
        event.registerAbove(MyHunterXH.id("gyo_reading"),
                MyHunterXH.id("aura_eye"), new com.myhunterxh.client.hud.AuraEyeOverlay());
        // La punzada: el ojo del lado del que te esconden algo.
        event.registerAbove(MyHunterXH.id("aura_eye"),
                MyHunterXH.id("prick"), new com.myhunterxh.client.hud.PrickOverlay());
        // Quienes van en tu grupo, a la izquierda.
        event.registerAbove(MyHunterXH.id("prick"),
                MyHunterXH.id("party"), new com.myhunterxh.client.party.PartyOverlay());
        // El choque de Hatsus: cuándo soltar, el compás y cómo va.
        // Por encima del chat: un mensaje no puede tapar el aro.
        event.registerAbove(VanillaGuiLayers.CHAT,
                MyHunterXH.id("clash"), new com.myhunterxh.client.clash.ClashOverlay());
        // Quien te habla en la historia. El choque va por encima.
        event.registerAbove(VanillaGuiLayers.CHAT,
                MyHunterXH.id("speech"), new com.myhunterxh.client.speech.SpeechOverlay());
        // Habilidad nata: recarga y, con el Pulso, el aro de la mira.
        event.registerAbove(MyHunterXH.id("aura_eye"),
                MyHunterXH.id("innate"), new com.myhunterxh.client.hud.InnateOverlay());
        // Preparado o venda de la Ciencia Quimera, y lo que le queda.
        event.registerAbove(MyHunterXH.id("innate"),
                MyHunterXH.id("prep"), new com.myhunterxh.client.hud.PrepOverlay());
        // Ojo rastreador: la presa más cercana y cómo va la que se caza.
        event.registerAbove(MyHunterXH.id("innate"),
                MyHunterXH.id("tracker"), new com.myhunterxh.client.hud.TrackerOverlay());
        // El Continente: la presión del distrito y el sello que se está encendiendo.
        event.registerAbove(MyHunterXH.id("tracker"),
                MyHunterXH.id("pressure"), new com.myhunterxh.client.hud.PressureOverlay());
        // El Sin Nombre: hondura, ceniza y grieta; en la Fila, cuántos van.
        event.registerAbove(MyHunterXH.id("pressure"),
                MyHunterXH.id("nameless"), new com.myhunterxh.client.hud.NamelessOverlay());
        // Gyo dentro del Palacio: todo blanco.
        event.registerAbove(MyHunterXH.id("pressure"),
                MyHunterXH.id("palace"), new com.myhunterxh.client.hud.PalaceOverlay());
    }

    /** La letra de las piezas de caza, encima de su icono. */
    @SubscribeEvent
    public static void onItemDecorations(final net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent event) {
        net.neoforged.neoforge.client.IItemDecorator letter = (g, font, stack, x, y) -> {
            com.myhunterxh.hunt.Grade grade = com.myhunterxh.items.HuntGrade.of(stack);
            if (grade == null) return false;
            g.pose().pushPose();
            g.pose().translate(x, y, 200);
            g.pose().scale(0.7F, 0.7F, 1);
            g.drawString(font, grade.name(), 0, 0, 0xFF000000 | grade.color, true);
            g.pose().popPose();
            return true;
        };
        com.myhunterxh.common.registry.ModItems.HUNT_PARTS.values().forEach(i -> event.register(i.get(), letter));
        com.myhunterxh.common.registry.ModItems.HUNT_WEAPONS.values().forEach(i -> event.register(i.get(), letter));
        com.myhunterxh.common.registry.ModItems.HUNT_ARMOR.values().forEach(i -> event.register(i.get(), letter));
    }

    @SubscribeEvent
    public static void onRegisterParticleProviders(final RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.NEN_AURA.get(), AuraParticle.Provider::new);
        event.registerSpriteSet(ModParticles.NEN_GLOW.get(),
                com.myhunterxh.client.particle.GlowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.NEN_SPARK.get(),
                com.myhunterxh.client.particle.SparkParticle.Provider::new);
        event.registerSpriteSet(ModParticles.NEN_WAVE.get(),
                com.myhunterxh.client.particle.WaveParticle.Provider::new);
    }

    /** Lo que lleva aura de alguien se tiñe de su color: las herramientas de Minecraft y la ficha imbuida. */
    @SubscribeEvent
    public static void onItemColors(final net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 0 ? com.myhunterxh.items.NenImbuedItem.tint(stack) : -1,
                imbuable().toArray(net.minecraft.world.level.ItemLike[]::new));
    }

    /** Animaciones del jugador: se leen al arrancar y al recargar recursos. */
    @SubscribeEvent
    public static void onReloadListeners(final net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) com.myhunterxh.client.pose.CastPoses::reload);
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) com.myhunterxh.client.pose.RestPoses::reload);
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> {
            com.myhunterxh.client.robe.RobeLooks.reload();
            com.myhunterxh.client.fusion.FusionScreenFx.reload();
        });
    }

    @SubscribeEvent
    public static void onAddLayers(final net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers event) {
        for (net.minecraft.client.resources.PlayerSkin.Model skin : event.getSkins()) {
            net.minecraft.client.renderer.entity.player.PlayerRenderer renderer = event.getSkin(skin);
            if (renderer == null) continue;
            renderer.addLayer(new com.myhunterxh.client.robe.RobeLayer(renderer));
            renderer.addLayer(new com.myhunterxh.client.pose.CastEnergyLayer(renderer));
        }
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
        event.register(NenKeyMappings.RYU);
        event.register(NenKeyMappings.IN);
        event.register(NenKeyMappings.HATSU_BAR);
        event.register(NenKeyMappings.HATSU_LOADOUT);
        event.register(NenKeyMappings.NEN_BEAST);
        event.register(NenKeyMappings.INNATE);
        event.register(NenKeyMappings.GEAR);
        event.register(NenKeyMappings.LOADOUT);
        event.register(NenKeyMappings.SPEECH_NEXT);
        event.register(NenKeyMappings.QUICK_MAU);
        event.register(NenKeyMappings.QUICK_SHU);
    }
}
