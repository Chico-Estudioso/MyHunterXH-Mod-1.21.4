package com.myhunterxh.client.fusion;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * Los tres efectos de pantalla de la fusión, en un solo sombreador nuestro: una burbuja que crece y deja el mundo en gris, la imagen que
 * ondula y una onda que dobla el aire. Se pintan antes que la mano, así que con el tiempo parado quien juega sigue en color.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class FusionScreenFx {

    private static final ResourceLocation EFFECT = MyHunterXH.id("shaders/post/fusion.json");
    /** Ticks que tarda la burbuja en llenar la pantalla, y en recogerse. */
    private static final int GROW = 12;

    private static PostChain chain;
    private static boolean broken;
    /** Para qué tamaño de ventana está preparado. */
    private static int width, height;
    private static int still, stillOf, wave, waveFade, lens, lensOf;

    private FusionScreenFx() {}

    static void still(int ticks) { still = stillOf = ticks; }
    static void wave(int ticks) { wave = ticks; }
    static void lens(int ticks) { lens = lensOf = ticks; }

    @SubscribeEvent
    public static void onTick(final ClientTickEvent.Post event) {
        if (Minecraft.getInstance().isPaused()) return;
        if (still > 0) still--;
        if (lens > 0) lens--;
        if (wave > 0) wave--;
        waveFade = Mth.clamp(waveFade + (wave > 0 ? 1 : -1), 0, 8);
        if (Minecraft.getInstance().level == null) still = lens = wave = waveFade = 0;
    }

    /** El efecto ya cargado, o null si no se ha podido. */
    @Nullable
    public static PostChain chain() {
        if (chain == null && !broken) {
            Minecraft mc = Minecraft.getInstance();
            try {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), EFFECT);
                width = height = 0;
            } catch (IOException | RuntimeException e) {
                broken = true;
                MyHunterXH.LOGGER.error("No se puede cargar el sombreador de la fusión", e);
            }
        }
        return chain;
    }

    /** Al cargar los recursos y con F3+T: se vuelve a leer la próxima vez que haga falta. */
    public static void reload() {
        if (chain != null) chain.close();
        chain = null;
        broken = false;
    }

    @SubscribeEvent
    public static void onStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || still + lens + waveFade == 0 || !NenConfig.COMMON.fusionScreen.get()) return;
        Minecraft mc = Minecraft.getInstance();
        PostChain chain = chain();
        if (chain == null || mc.level == null) return;
        RenderTarget screen = mc.getMainRenderTarget();
        if (screen.width != width || screen.height != height) chain.resize(width = screen.width, height = screen.height);
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float gone = stillOf - still + partial, reach = Math.min(gone, Math.max(0, still - partial)) / GROW;
        chain.setUniform("Still", still > 0 ? 1 : 0);
        chain.setUniform("Reach", 1.4F * Math.min(1, reach));
        chain.setUniform("Wave", waveFade / 8.0F);
        chain.setUniform("Lens", lens > 0 ? lens / (float) lensOf : 0);
        chain.setUniform("LensReach", lens > 0 ? 1.1F * (1 - (lens - partial) / lensOf) : 0);
        chain.setUniform("Clock", mc.level.getGameTime() % 24000 + partial);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();
        chain.process(partial);
        RenderSystem.enableDepthTest();
        screen.bindWrite(true);
    }
}
