package com.myhunterxh.client.ui;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.NenType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Iconos de las técnicas Hatsu. Cada una usa {@code textures/gui/hatsu/<id>.png}; si no tiene dibujo propio
 * (los Hatsus creados por el jugador), usa el de su tipo de Nen, {@code type_<tipo>.png}. Para cambiar un
 * icono basta con sustituir su PNG, sin tocar código.
 */
public final class HatsuIcons {

    /** Lado del icono en la GUI. */
    public static final int SIZE = 16;

    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();

    private HatsuIcons() {}

    /** Dibuja el icono de 16x16 con la esquina superior izquierda en (x, y). */
    public static void draw(GuiGraphics g, HatsuTechnique tech, int x, int y) {
        // Con PNG declarado de SIZE x SIZE se dibuja la textura entera, mida lo que mida el archivo.
        g.blit(RenderType::guiTextured, resolve(tech), x, y, 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE);
    }

    /** El mismo icono, a cualquier tamaño. */
    public static void draw(GuiGraphics g, HatsuTechnique tech, int x, int y, int size) {
        g.blit(RenderType::guiTextured, resolve(tech), x, y, 0.0F, 0.0F, size, size, size, size);
    }

    private static ResourceLocation resolve(HatsuTechnique tech) {
        NenType type = tech.type();
        return CACHE.computeIfAbsent(tech.id() + "|" + type.name(), key -> {
            ResourceLocation own = path(tech.id().replace(':', '_'));
            return Minecraft.getInstance().getResourceManager().getResource(own).isPresent()
                    ? own : path("type_" + type.name().toLowerCase(java.util.Locale.ROOT));
        });
    }

    private static ResourceLocation path(String name) {
        return MyHunterXH.id("textures/gui/hatsu/" + name + ".png");
    }
}
