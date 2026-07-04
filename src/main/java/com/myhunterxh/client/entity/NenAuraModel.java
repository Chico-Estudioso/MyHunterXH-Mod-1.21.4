package com.myhunterxh.client.entity;

import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;

/**
 * Geometría del <b>aura de Nen</b> (un único cono continuo que va del suelo a una punta afilada sobre la
 * cabeza). Se construye como {@link LayerDefinition} de Minecraft para dibujarse como capa del jugador.
 * La forma replica exactamente el modelo aprobado en el previsualizador (paneles solapados en hélice).
 *
 * <p>Espacio de modelo de entidad: +Y es hacia ABAJO; los pies quedan en {@code y≈24} y la punta arriba
 * en {@code y} negativo. Por eso {@code vy = FEET - alturaBedrock}.</p>
 */
public final class NenAuraModel {

    private NenAuraModel() {}

    private static final float RBASE = 7.5F;   // radio de la base (en los pies)
    private static final float HTOP = 33.0F;   // altura a la que el cono se cierra en punta
    private static final float FEET = 24.0F;   // y de los pies en espacio de modelo

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        int idx = 0;
        for (float y = 0.0F; y < 29.0F; y += 3.0F) {
            float r = Math.max(0.0F, RBASE * (1.0F - y / HTOP));
            int n = Math.max(4, (int) (r * 1.3F));
            for (int k = 0; k < n; k++) {
                double th = 2.0 * Math.PI * k / n + y * 0.25; // ligera hélice: tapa costuras
                float cx = (float) (r * Math.cos(th));
                float cz = (float) (r * Math.sin(th));
                float w = (float) (2.0 * Math.PI * r / n * 1.3); // solape tangencial -> superficie continua
                float vy = FEET - (y + 2.4F);
                root.addOrReplaceChild("p" + (idx++),
                        CubeListBuilder.create().texOffs(0, 0).addBox(-w / 2.0F, -2.4F, -0.5F, w, 4.8F, 1.0F),
                        PartPose.offsetAndRotation(cx, vy, cz, 0.0F, (float) th + (float) (Math.PI / 2.0), 0.0F));
            }
        }
        // Punta única: pila corta que cierra a un pico fino.
        float[][] tip = {{29.0F, 1.6F}, {31.0F, 1.0F}, {32.5F, 0.5F}};
        for (float[] tp : tip) {
            float vy = FEET - tp[0];
            float s = tp[1];
            root.addOrReplaceChild("t" + (idx++),
                    CubeListBuilder.create().texOffs(0, 0).addBox(-s / 2.0F, -1.1F, -s / 2.0F, s, 2.2F, s),
                    PartPose.offset(0.0F, vy, 0.0F));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }
}
