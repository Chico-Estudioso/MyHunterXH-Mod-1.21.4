package com.myhunterxh.client.robe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.entity.ClanMemberEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * La túnica de quien fundó el clan, sobre su gente. Su cuerpo ({@code nen_npc.geo.json}) mide lo mismo que el de un jugador, así que valen
 * las mismas cajas: se apunta dónde queda cada hueso ya movido y, cuando están los seis, se dibujan todas de una vez.
 */
public final class UniformLayer extends GeoRenderLayer<ClanMemberEntity> {

    private record Spot(Matrix4f pose, Matrix3f normal) {}

    private static final RobeModel MODEL = new RobeModel();

    private final Map<RobeModel.Bone, Spot> spots = new EnumMap<>(RobeModel.Bone.class);

    public UniformLayer(GeoRenderer<ClanMemberEntity> renderer) { super(renderer); }

    @Override
    public void renderForBone(PoseStack pose, ClanMemberEntity who, GeoBone geo, RenderType type, MultiBufferSource buffers, VertexConsumer buffer,
                              float partial, int light, int overlay, int color) {
        if (geo.getName().equals("root")) spots.clear();
        RobeModel.Bone bone = bone(geo.getName());
        RobeLooks.Uniform robe = bone == null || who.isInvisible() ? null : RobeLooks.uniform(who.robe());
        if (robe == null) return;

        pose.pushPose();
        // Dónde nace ese hueso en el cuerpo de un jugador, en píxeles y contando desde los pies.
        double side = Math.signum(geo.getPivotX()), x = switch (bone) {
            case HEAD, BODY -> 0;
            case RIGHT_ARM, LEFT_ARM -> 5 * side;
            case RIGHT_LEG, LEFT_LEG -> 1.9 * side;
        }, y = switch (bone) {
            case HEAD, BODY -> 24;
            case RIGHT_ARM, LEFT_ARM -> 22;
            case RIGHT_LEG, LEFT_LEG -> 12;
        };
        pose.translate(x / 16, y / 16, 0);
        pose.scale(-1, -1, 1); // las cajas de Minecraft cuelgan hacia abajo
        spots.put(bone, new Spot(new Matrix4f(pose.last().pose()), new Matrix3f(pose.last().normal())));
        pose.popPose();
        if (spots.size() < RobeModel.Bone.values().length) return;

        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(robe.id()));
        PoseStack at = new PoseStack();
        spots.forEach((each, spot) -> {
            at.last().pose().set(spot.pose());
            at.last().normal().set(spot.normal());
            MODEL.renderOn(each, robe.cut(), robe.collar(), at, out, light, overlay);
        });
        spots.clear();
    }

    private static RobeModel.Bone bone(String name) {
        for (RobeModel.Bone b : RobeModel.Bone.values()) if (b.name().toLowerCase(Locale.ROOT).equals(name)) return b;
        return null;
    }
}
