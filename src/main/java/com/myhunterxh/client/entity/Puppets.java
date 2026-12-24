package com.myhunterxh.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Consumer;

/** Criaturas que no están en el mundo y solo sirven para dibujar otra con su aspecto. */
final class Puppets {

    private Puppets() {}

    /** Crea una con ese aspecto (color, pelaje, tamaño...). Null si no se puede. */
    static LivingEntity create(EntityType<?> type, CompoundTag look) {
        try {
            if (Minecraft.getInstance().level == null
                    || !(type.create(Minecraft.getInstance().level, EntitySpawnReason.LOAD) instanceof LivingEntity living)) return null;
            if (!look.isEmpty()) living.load(look);
            living.setYRot(0);
            living.yRotO = living.yBodyRot = living.yBodyRotO = living.yHeadRot = living.yHeadRotO = 0;
            return living;
        } catch (RuntimeException e) {
            MyHunterXH.LOGGER.warn("No se puede dibujar {}", type, e);
            return null;
        }
    }

    /** La dibuja donde esté {@code pose}. {@code tweak} retoca su estado antes: cómo anda, hacia dónde mira... */
    static void draw(LivingEntity puppet, float partial, PoseStack pose, MultiBufferSource buffer, int light, Consumer<EntityRenderState> tweak) {
        EntityRenderer<? super LivingEntity, ?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(puppet);
        paint(renderer, puppet, partial, pose, buffer, light, tweak);
    }

    private static <S extends EntityRenderState> void paint(EntityRenderer<? super LivingEntity, S> renderer, LivingEntity puppet, float partial,
                                                            PoseStack pose, MultiBufferSource buffer, int light, Consumer<EntityRenderState> tweak) {
        S state = renderer.createRenderState(puppet, partial);
        tweak.accept(state);
        renderer.render(state, pose, buffer, light);
    }

    /** Lo mismo, teñido de un color. */
    static MultiBufferSource tinted(MultiBufferSource buffer, int rgb) {
        return type -> new Tint(buffer.getBuffer(type), rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255);
    }

    private record Tint(VertexConsumer to, int red, int green, int blue) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            to.setColor(r * red / 255, g * green / 255, b * blue / 255, a);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }
    }
}
