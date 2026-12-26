package com.myhunterxh.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/** Teclas del Nen. Se registran en el bus del mod (lado cliente). */
public final class NenKeyMappings {

    private static final String CATEGORY = "key.categories.myhunterxh";

    // Teclas definitivas de las tecnicas base (sin conflicto con Minecraft vanilla).
    public static final KeyMapping TOGGLE_AURA = make("toggle_aura", GLFW.GLFW_KEY_V);
    public static final KeyMapping TEN = make("ten", GLFW.GLFW_KEY_X);
    public static final KeyMapping REN = make("ren", GLFW.GLFW_KEY_R);
    public static final KeyMapping ZETSU = make("zetsu", GLFW.GLFW_KEY_Z);
    public static final KeyMapping KO = make("ko", GLFW.GLFW_KEY_G);
    public static final KeyMapping KEN = make("ken", GLFW.GLFW_KEY_K);
    public static final KeyMapping EN = make("en", GLFW.GLFW_KEY_N);
    public static final KeyMapping GYO = make("gyo", GLFW.GLFW_KEY_C);
    public static final KeyMapping RYU = make("ryu", GLFW.GLFW_KEY_Y);
    public static final KeyMapping IN = make("in", GLFW.GLFW_KEY_I);
    // Barra de combate de Hatsu (modo Nen): alterna la hotbar entre objetos y la barra de
    // Hatsus equipados (por defecto LALT). En modo Nen, las teclas 1-8 lanzan el hatsu de la
    // ranura. Las tecnicas base (Ten/Ren/...) tienen su propia tecla, no van en la barra.
    public static final KeyMapping HATSU_BAR = make("hatsu_bar", GLFW.GLFW_KEY_LEFT_ALT);
    // Abre la pantalla de loadout para equipar Hatsus por paginas/categorias (por defecto H).
    public static final KeyMapping HATSU_LOADOUT = make("hatsu_loadout", GLFW.GLFW_KEY_H);

    // Bestia de Nen: conjura/despide al familiar. Con Sneak (Shift) + tecla, le ordena
    // atacar a lo que el dueno este mirando. Requiere el aura activada para conjurar.
    public static final KeyMapping NEN_BEAST = make("nen_beast", GLFW.GLFW_KEY_O);

    /** Habilidad nata (arco 4): lo que hace depende de cuál se eligió al renacer. */
    public static final KeyMapping INNATE = make("innate", GLFW.GLFW_KEY_J);

    /** Equipo del Cazador (los objetos de los minerales) y cambio de barra de Hatsus con la Memoria de combate. */
    public static final KeyMapping GEAR = make("gear", GLFW.GLFW_KEY_U);
    public static final KeyMapping LOADOUT = make("loadout", GLFW.GLFW_KEY_B);

    /** Encender o apagar la Mau y el Shu. Sin tecla puesta, para no chocar con ningún mod. */
    public static final KeyMapping QUICK_MAU = make("quick_mau", InputConstants.UNKNOWN.getValue());
    public static final KeyMapping QUICK_SHU = make("quick_shu", InputConstants.UNKNOWN.getValue());

    /** Acaba de escribir lo que te dicen y pasa a la siguiente frase. */
    public static final KeyMapping SPEECH_NEXT = make("speech_next", GLFW.GLFW_KEY_ENTER);

    private NenKeyMappings() {}

    private static KeyMapping make(String name, int key) {
        return new KeyMapping("key.myhunterxh." + name, InputConstants.Type.KEYSYM, key, CATEGORY);
    }
}
