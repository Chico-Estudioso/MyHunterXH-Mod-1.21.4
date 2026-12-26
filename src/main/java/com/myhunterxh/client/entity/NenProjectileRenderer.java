package com.myhunterxh.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myhunterxh.entity.NenProjectile;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderer GeckoLib del proyectil de aura: dibuja el modelo 3D ({@link NenProjectileModel}) en el mundo.
 * El color por tipo de Nen lo aporta la textura, elegida en {@link NenProjectileModel#getTextureResource}.
 * La escala del proyectil (mayor si se cargó más) se aplica en {@link #scaleModelForRender}.
 */
public class NenProjectileRenderer extends GeoEntityRenderer<NenProjectile> {

    public NenProjectileRenderer(EntityRendererProvider.Context context) {
        super(context, new NenProjectileModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(NenProjectile entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double camX, double camY, double camZ) {
        // Modo purista: si los efectos 3D están desactivados, no se dibuja el modelo (solo las partículas).
        if (!com.myhunterxh.common.config.NenConfig.COMMON.enable3dModels.get()) return false;
        if (entity.isHiddenAura() && !com.myhunterxh.client.InSight.sees(entity.getOwner())) return false;
        return super.shouldRender(entity, frustum, camX, camY, camZ);
    }

    @Override
    public void scaleModelForRender(float widthScale, float heightScale, PoseStack poseStack,
                                    NenProjectile animatable, BakedGeoModel model, boolean isReRender,
                                    float partialTick, int packedLight, int packedOverlay) {
        float s = animatable.getRenderScale();
        // La bola/orbe se veía demasiado grande y tosca (poco realista): la contenemos manteniendo la
        // forma de gema que ya gustaba. Rayos/lanzas/discos conservan su tamaño (deben leerse como arma).
        String shape = animatable.getShape();
        if ("orb".equals(shape) || "bomb".equals(shape)) {
            s *= 0.6F;
        }
        super.scaleModelForRender(widthScale * s, heightScale * s, poseStack, animatable, model,
                isReRender, partialTick, packedLight, packedOverlay);
    }
}
