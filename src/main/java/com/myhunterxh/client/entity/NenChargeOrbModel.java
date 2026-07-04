package com.myhunterxh.client.entity;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Geometría del <b>orbe de carga</b> (la misma gema facetada GEM7 del proyectil) como
 * {@link LayerDefinition} de Minecraft, para dibujarlo tintado con {@code ModelPart#render(..., color)}.
 * Se usa en {@link NenChargeOrbRenderer} para el orbe de aura que crece en la mano al cargar/canalizar.
 */
public final class NenChargeOrbModel {

    private NenChargeOrbModel() {}

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        float s = 7.0F, d = 6.3F;
        root.addOrReplaceChild("c0",
                CubeListBuilder.create().texOffs(0, 0).addBox(-s / 2, -s / 2, -s / 2, s, s, s),
                PartPose.ZERO);
        float[][] rots = {{45, 0, 0}, {0, 45, 0}, {0, 0, 45}, {45, 45, 0}, {45, 0, 45}, {0, 45, 45}};
        int i = 1;
        for (float[] r : rots) {
            root.addOrReplaceChild("c" + (i++),
                    CubeListBuilder.create().texOffs(0, 0).addBox(-d / 2, -d / 2, -d / 2, d, d, d),
                    PartPose.offsetAndRotation(0, 0, 0,
                            (float) Math.toRadians(r[0]), (float) Math.toRadians(r[1]), (float) Math.toRadians(r[2])));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }
}
