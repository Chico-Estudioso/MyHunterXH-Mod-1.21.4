package com.myhunterxh.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

import java.util.OptionalDouble;

/**
 * Tipos de render propios del mod.
 *
 * <p>{@link #ORE_REVEAL_LINES} dibuja lineas que ATRAVIESAN los bloques (sin test de
 * profundidad), para resaltar la mena de Nen con En/Gyo a traves del terreno. Es como
 * {@code RenderType.lines()} pero con {@code NO_DEPTH_TEST}.
 */
public final class NenRenderTypes extends RenderType {

    // Constructor heredado obligatorio (RenderType no tiene constructor sin argumentos).
    // No se instancia nunca: solo existe para poder llamar a create(...) y a las shards
    // protegidas de RenderStateShard desde esta subclase.
    private NenRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                           boolean affectsCrumbling, boolean sortOnUpload,
                           Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    /** Láminas de energía: suman luz sobre lo que tengan detrás y se ven igual de noche. */
    private static final java.util.function.Function<net.minecraft.resources.ResourceLocation, RenderType> ENERGY =
            net.minecraft.Util.memoize(texture -> create(
                    "myhunterxh_energy",
                    DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_EYES_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)));

    public static RenderType energy(net.minecraft.resources.ResourceLocation texture) {
        return ENERGY.apply(texture);
    }

    /** Aura que se siente a través de la roca: suma luz y no mira si hay algo delante. */
    public static final RenderType AURA_THROUGH = create(
            "myhunterxh_aura_through",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                    .setLayeringState(new LayeringStateShard("myhunterxh_aura_through_rock", RenderSystem::disableDepthTest, RenderSystem::enableDepthTest))
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setOutputState(ITEM_ENTITY_TARGET)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .setCullState(NO_CULL)
                    .createCompositeState(false));

    public static final RenderType ORE_REVEAL_LINES = create(
            "myhunterxh_ore_reveal_lines",
            DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES,
            1536,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_LINES_SHADER)
                    .setLineState(new LineStateShard(OptionalDouble.of(3.0)))
                    // NO_DEPTH_TEST no apaga la profundidad: solo da por hecho que lo está.
                    .setLayeringState(new LayeringStateShard("myhunterxh_through_rock", RenderSystem::disableDepthTest, RenderSystem::enableDepthTest))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setOutputState(ITEM_ENTITY_TARGET)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .setCullState(NO_CULL)
                    .createCompositeState(false));
}
