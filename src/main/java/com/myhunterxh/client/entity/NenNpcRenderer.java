package com.myhunterxh.client.entity;

import com.myhunterxh.entity.AbstractNenNpc;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Renderer GeckoLib compartido por todos los NPC del mod. */
public class NenNpcRenderer<T extends AbstractNenNpc> extends GeoEntityRenderer<T> {

    public NenNpcRenderer(EntityRendererProvider.Context context) {
        super(context, new NenNpcModel<>());
        this.shadowRadius = 0.4F;
    }
}
