package com.myhunterxh.client.entity;

import com.myhunterxh.entity.NenBeastEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Renderer GeckoLib de la bestia de Nen (cuadrúpedo propio, color liso por tipo de Nen del dueño). */
public class NenBeastRenderer extends GeoEntityRenderer<NenBeastEntity> {

    public NenBeastRenderer(EntityRendererProvider.Context context) {
        super(context, new NenBeastModel());
        this.shadowRadius = 0.5F;
    }
}
