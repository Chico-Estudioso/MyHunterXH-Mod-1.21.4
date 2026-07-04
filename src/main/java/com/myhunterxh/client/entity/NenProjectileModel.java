package com.myhunterxh.client.entity;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.NenProjectile;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

/**
 * Modelo GeckoLib del <b>orbe de aura</b> del proyectil de Nen: una gema facetada low-poly que gira
 * y late (animación "spin"). La textura base es blanca para poder teñirse por el color del tipo de Nen.
 */
public class NenProjectileModel extends GeoModel<NenProjectile> {

    private static final ResourceLocation MODEL = MyHunterXH.id("geo/entity/nen_orb.geo.json");
    private static final ResourceLocation DISC = MyHunterXH.id("geo/entity/nen_disc.geo.json");
    private static final ResourceLocation BOMB = MyHunterXH.id("geo/entity/nen_bomb.geo.json");
    private static final ResourceLocation DART = MyHunterXH.id("geo/entity/nen_dart.geo.json");
    private static final ResourceLocation LANCE = MyHunterXH.id("geo/entity/nen_lance.geo.json");
    private static final ResourceLocation STAR = MyHunterXH.id("geo/entity/nen_star.geo.json");
    private static final ResourceLocation BEAM = MyHunterXH.id("geo/entity/nen_beam.geo.json");
    private static final ResourceLocation TEXTURE = MyHunterXH.id("textures/entity/nen_orb.png");
    // Texturas tintadas por tipo de Nen (el color se sincroniza vía DATA_COLOR del proyectil).
    private static final ResourceLocation TEX_ENHANCER = MyHunterXH.id("textures/entity/nen_orb_enhancer.png");
    private static final ResourceLocation TEX_TRANSMUTER = MyHunterXH.id("textures/entity/nen_orb_transmuter.png");
    private static final ResourceLocation TEX_EMITTER = MyHunterXH.id("textures/entity/nen_orb_emitter.png");
    private static final ResourceLocation TEX_CONJURER = MyHunterXH.id("textures/entity/nen_orb_conjurer.png");
    private static final ResourceLocation TEX_MANIPULATOR = MyHunterXH.id("textures/entity/nen_orb_manipulator.png");
    private static final ResourceLocation TEX_SPECIALIST = MyHunterXH.id("textures/entity/nen_orb_specialist.png");
    private static final ResourceLocation ANIMATION = MyHunterXH.id("animations/entity/nen_orb.animation.json");

    @Override
    public ResourceLocation getModelResource(NenProjectile animatable, GeoRenderer<NenProjectile> renderer) {
        return switch (animatable.getShape()) {
            case "disc" -> DISC;
            case "bomb" -> BOMB;
            case "dart" -> DART;
            case "lance" -> LANCE;
            case "star" -> STAR;
            case "beam" -> BEAM;
            default -> MODEL; // "orb"
        };
    }

    @Override
    public ResourceLocation getTextureResource(NenProjectile animatable, GeoRenderer<NenProjectile> renderer) {
        // Tinte por color: cada tipo de Nen tiene su color fijo (ver NenType). Textura ya coloreada.
        return switch (animatable.getColor() & 0xFFFFFF) {
            case 0xFFD700 -> TEX_ENHANCER;
            case 0x1E90FF -> TEX_TRANSMUTER;
            case 0xFF2020 -> TEX_EMITTER;
            case 0x32CD32 -> TEX_CONJURER;
            case 0x9B30FF -> TEX_MANIPULATOR;
            case 0xFF69B4 -> TEX_SPECIALIST;
            default -> TEXTURE; // color desconocido/personalizado: aura blanca
        };
    }

    @Override
    public ResourceLocation getAnimationResource(NenProjectile animatable) {
        return ANIMATION;
    }
}
