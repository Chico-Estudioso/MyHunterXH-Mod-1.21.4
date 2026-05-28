package com.myhunterxh.client.entity;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.AbstractNenNpc;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

/**
 * Modelo GeckoLib compartido por todos los NPC del mod. Geometria y animaciones
 * comunes; la textura la aporta cada entidad.
 */
public class NenNpcModel<T extends AbstractNenNpc> extends GeoModel<T> {

    private static final ResourceLocation MODEL = MyHunterXH.id("geo/entity/nen_npc.geo.json");
    private static final ResourceLocation ANIMATION = MyHunterXH.id("animations/entity/nen_npc.animation.json");

    @Override
    public ResourceLocation getModelResource(T animatable, GeoRenderer<T> renderer) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(T animatable, GeoRenderer<T> renderer) {
        return animatable.getTextureLocation();
    }

    @Override
    public ResourceLocation getAnimationResource(T animatable) {
        return ANIMATION;
    }
}
