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
    private static final ResourceLocation TEXTURE = MyHunterXH.id("textures/entity/nen_orb.png");
    private static final ResourceLocation ANIMATION = MyHunterXH.id("animations/entity/nen_orb.animation.json");

    @Override
    public ResourceLocation getModelResource(NenProjectile animatable, GeoRenderer<NenProjectile> renderer) {
        return switch (animatable.getShape()) {
            case "disc" -> DISC;
            case "bomb" -> BOMB;
            case "dart" -> DART;
            case "lance" -> LANCE;
            case "star" -> STAR;
            default -> MODEL; // "orb"
        };
    }

    @Override
    public ResourceLocation getTextureResource(NenProjectile animatable, GeoRenderer<NenProjectile> renderer) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(NenProjectile animatable) {
        return ANIMATION;
    }
}
