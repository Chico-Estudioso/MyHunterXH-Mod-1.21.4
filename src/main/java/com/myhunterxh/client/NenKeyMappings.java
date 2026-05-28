package com.myhunterxh.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/** Teclas del Nen. Se registran en el bus del mod (lado cliente). */
public final class NenKeyMappings {

    private static final String CATEGORY = "key.categories.myhunterxh";

    public static final KeyMapping TOGGLE_AURA = make("toggle_aura", GLFW.GLFW_KEY_V);
    public static final KeyMapping TEN = make("ten", GLFW.GLFW_KEY_X);
    public static final KeyMapping REN = make("ren", GLFW.GLFW_KEY_R);
    public static final KeyMapping ZETSU = make("zetsu", GLFW.GLFW_KEY_Z);
    public static final KeyMapping KO = make("ko", GLFW.GLFW_KEY_G);
    public static final KeyMapping KEN = make("ken", GLFW.GLFW_KEY_K);

    private NenKeyMappings() {}

    private static KeyMapping make(String name, int key) {
        return new KeyMapping("key.myhunterxh." + name, InputConstants.Type.KEYSYM, key, CATEGORY);
    }
}
