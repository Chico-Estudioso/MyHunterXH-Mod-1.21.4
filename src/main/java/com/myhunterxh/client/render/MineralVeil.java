package com.myhunterxh.client.render;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.prestige.Mineral;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.List;
import java.util.Map;

/** El disfraz de los minerales: quien no los reconoce ve en su sitio la piedra en la que se esconden. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class MineralVeil {

    /** Con cuántos renaceres se está dibujando el mundo. Lo leen los hilos que montan los trozos. */
    private static volatile int rebirths;

    private MineralVeil() {}

    /** Cada tick: si ha cambiado lo que reconoce, el mundo se vuelve a dibujar. */
    public static void tick(Minecraft mc) {
        INenCapability cap = ClientNenData.localPlayer();
        int now = cap == null ? 0 : cap.innate().rebirths();
        if (now == rebirths) return;
        rebirths = now;
        mc.levelRenderer.allChanged();
    }

    @SubscribeEvent
    public static void onModels(final ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        for (Mineral m : Mineral.values()) {
            BlockState base = m.base().defaultBlockState();
            ModelResourceLocation key = BlockModelShaper.stateToModelLocation(m.ore().defaultBlockState());
            BakedModel ore = models.get(key), stone = models.get(BlockModelShaper.stateToModelLocation(base));
            if (ore != null && stone != null) models.put(key, new Veiled(ore, stone, base, m));
            else MyHunterXH.LOGGER.warn("Falta el modelo de {} o el de su piedra: se verá a simple vista", m.id);
        }
    }

    private static final class Veiled extends BakedModelWrapper<BakedModel> {

        private final BakedModel stone;
        private final BlockState base;
        private final Mineral mineral;

        Veiled(BakedModel ore, BakedModel stone, BlockState base, Mineral mineral) {
            super(ore);
            this.stone = stone;
            this.base = base;
            this.mineral = mineral;
        }

        private boolean known() { return mineral.isKnownWith(rebirths); }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            return known() ? originalModel.getQuads(state, side, random) : stone.getQuads(base, side, random);
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
            return known() ? originalModel.getQuads(state, side, random, data, type) : stone.getQuads(base, side, random, ModelData.EMPTY, null);
        }

        @Override
        public TextureAtlasSprite getParticleIcon() { return (known() ? originalModel : stone).getParticleIcon(); }

        @Override
        public TextureAtlasSprite getParticleIcon(ModelData data) { return getParticleIcon(); }
    }
}
