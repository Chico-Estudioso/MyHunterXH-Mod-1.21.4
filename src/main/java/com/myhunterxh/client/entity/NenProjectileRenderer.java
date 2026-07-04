package com.myhunterxh.client.entity;

import com.myhunterxh.entity.NenProjectile;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderer GeckoLib del proyectil de aura: dibuja el modelo 3D ({@link NenProjectileModel}) en el mundo.
 * El color por tipo de Nen lo aporta la textura, elegida en {@link NenProjectileModel#getTextureResource}.
 */
public class NenProjectileRenderer extends GeoEntityRenderer<NenProjectile> {

    public NenProjectileRenderer(EntityRendererProvider.Context context) {
        super(context, new NenProjectileModel());
        this.shadowRadius = 0.0F;
    }
}
