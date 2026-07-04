package com.myhunterxh.client.entity;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.NenBeastEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

/**
 * Modelo GeckoLib de la <b>bestia de Nen</b> (cuadrúpedo propio en vez del humanoide). Constructo de aura:
 * la textura es un color liso según el color de aura del dueño ({@link NenBeastEntity#getAuraColor}).
 */
public class NenBeastModel extends GeoModel<NenBeastEntity> {

    private static final ResourceLocation MODEL = MyHunterXH.id("geo/entity/nen_beast_quad.geo.json");
    private static final ResourceLocation ANIMATION = MyHunterXH.id("animations/entity/nen_beast_quad.animation.json");
    private static final ResourceLocation ENHANCER = MyHunterXH.id("textures/entity/nen_solid_enhancer.png");
    private static final ResourceLocation TRANSMUTER = MyHunterXH.id("textures/entity/nen_solid_transmuter.png");
    private static final ResourceLocation EMITTER = MyHunterXH.id("textures/entity/nen_solid_emitter.png");
    private static final ResourceLocation CONJURER = MyHunterXH.id("textures/entity/nen_solid_conjurer.png");
    private static final ResourceLocation MANIPULATOR = MyHunterXH.id("textures/entity/nen_solid_manipulator.png");
    private static final ResourceLocation SPECIALIST = MyHunterXH.id("textures/entity/nen_solid_specialist.png");

    @Override
    public ResourceLocation getModelResource(NenBeastEntity animatable, GeoRenderer<NenBeastEntity> renderer) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(NenBeastEntity animatable, GeoRenderer<NenBeastEntity> renderer) {
        return switch (animatable.getAuraColor() & 0xFFFFFF) {
            case 0x1E90FF -> TRANSMUTER;
            case 0xFF2020 -> EMITTER;
            case 0x32CD32 -> CONJURER;
            case 0x9B30FF -> MANIPULATOR;
            case 0xFF69B4 -> SPECIALIST;
            default -> ENHANCER; // 0xFFD700 y por defecto
        };
    }

    @Override
    public ResourceLocation getAnimationResource(NenBeastEntity animatable) {
        return ANIMATION;
    }
}
