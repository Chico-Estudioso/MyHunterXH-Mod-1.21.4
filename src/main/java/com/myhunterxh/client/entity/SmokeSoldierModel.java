package com.myhunterxh.client.entity;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.SmokeSoldierEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

/**
 * Modelo GeckoLib del <b>soldado de humo</b>. Geometría propia; la textura es un color liso según el
 * tipo de Nen del invocador (constructo de aura, sin skin pintada).
 */
public class SmokeSoldierModel extends GeoModel<SmokeSoldierEntity> {

    private static final ResourceLocation MODEL = MyHunterXH.id("geo/entity/smoke_soldier.geo.json");
    private static final ResourceLocation ANIMATION = MyHunterXH.id("animations/entity/smoke_soldier.animation.json");
    private static final ResourceLocation ENHANCER = MyHunterXH.id("textures/entity/nen_solid_enhancer.png");
    private static final ResourceLocation TRANSMUTER = MyHunterXH.id("textures/entity/nen_solid_transmuter.png");
    private static final ResourceLocation EMITTER = MyHunterXH.id("textures/entity/nen_solid_emitter.png");
    private static final ResourceLocation CONJURER = MyHunterXH.id("textures/entity/nen_solid_conjurer.png");
    private static final ResourceLocation MANIPULATOR = MyHunterXH.id("textures/entity/nen_solid_manipulator.png");
    private static final ResourceLocation SPECIALIST = MyHunterXH.id("textures/entity/nen_solid_specialist.png");

    @Override
    public ResourceLocation getModelResource(SmokeSoldierEntity animatable, GeoRenderer<SmokeSoldierEntity> renderer) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(SmokeSoldierEntity animatable, GeoRenderer<SmokeSoldierEntity> renderer) {
        return switch (animatable.getColor() & 0xFFFFFF) {
            case 0xFFD700 -> ENHANCER;
            case 0x1E90FF -> TRANSMUTER;
            case 0xFF2020 -> EMITTER;
            case 0x32CD32 -> CONJURER;
            case 0xFF69B4 -> SPECIALIST;
            default -> MANIPULATOR; // 0x9B30FF y por defecto (técnica de Manipulador)
        };
    }

    @Override
    public ResourceLocation getAnimationResource(SmokeSoldierEntity animatable) {
        return ANIMATION;
    }
}
