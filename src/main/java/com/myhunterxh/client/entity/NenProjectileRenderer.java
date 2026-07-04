package com.myhunterxh.client.entity;

import com.myhunterxh.entity.NenProjectile;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/**
 * Renderer GeckoLib del proyectil de aura: dibuja el modelo 3D ({@link NenProjectileModel}) en el mundo,
 * <b>tintado del color del tipo de Nen</b> del proyectil. La estela de partículas se mantiene aparte.
 */
public class NenProjectileRenderer extends GeoEntityRenderer<NenProjectile> {

    public NenProjectileRenderer(EntityRendererProvider.Context context) {
        super(context, new NenProjectileModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public Color getRenderColor(NenProjectile animatable, float partialTick, int packedLight) {
        return Color.ofOpaque(animatable.getColor() & 0xFFFFFF);
    }
}
