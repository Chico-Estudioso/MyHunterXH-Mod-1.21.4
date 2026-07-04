package com.myhunterxh.client.entity;

import com.myhunterxh.entity.SmokeSoldierEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Renderer GeckoLib del soldado de humo (modelo propio, color liso por tipo de Nen). */
public class SmokeSoldierRenderer extends GeoEntityRenderer<SmokeSoldierEntity> {

    public SmokeSoldierRenderer(EntityRendererProvider.Context context) {
        super(context, new SmokeSoldierModel());
        this.shadowRadius = 0.4F;
    }
}
