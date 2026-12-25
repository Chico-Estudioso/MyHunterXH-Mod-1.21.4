package com.myhunterxh.client.fusion;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Los tres efectos de pantalla de la fusión, en un solo sombreador nuestro: una burbuja que crece y deja el mundo en gris, la imagen que
 * ondula y una onda que dobla el aire. Se pintan antes que la mano, así que con el tiempo parado quien juega sigue en color.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class FusionScreenFx {

    private static final ResourceLocation EFFECT = MyHunterXH.id("fusion");
    /** Ticks que tarda la burbuja en llenar la pantalla, y en recogerse. */
    private static final int GROW = 12;

    private static final CrossFrameResourcePool POOL = new CrossFrameResourcePool(3);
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
    public static PostChain chain() { return Minecraft.getInstance().getShaderManager().getPostChain(EFFECT, LevelTargetBundle.MAIN_TARGETS); }

    @SubscribeEvent
    public static void onStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || still + lens + waveFade == 0 || !NenConfig.COMMON.fusionScreen.get()) return;
        Minecraft mc = Minecraft.getInstance();
        PostChain chain = chain();
        if (chain == null || mc.level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float gone = stillOf - still + partial, reach = Math.min(gone, Math.max(0, still - partial)) / GROW;
        chain.setUniform("Still", still > 0 ? 1 : 0);
        chain.setUniform("Reach", 1.4F * Math.min(1, reach));
        chain.setUniform("Wave", waveFade / 8.0F);
        chain.setUniform("Lens", lens > 0 ? lens / (float) lensOf : 0);
        chain.setUniform("LensReach", lens > 0 ? 1.1F * (1 - (lens - partial) / lensOf) : 0);
        chain.setUniform("Clock", mc.level.getGameTime() % 24000 + partial);
        chain.process(mc.getMainRenderTarget(), POOL);
        POOL.endFrame();
        mc.getMainRenderTarget().bindWrite(false);
    }
}
