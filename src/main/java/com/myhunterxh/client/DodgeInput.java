package com.myhunterxh.client;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.network.AttributeActionPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Doble toque de izquierda, derecha o atrás para esquivar (Agilidad 60). Adelante no: ese doble toque ya es correr.
 * Aquí solo se detecta el gesto; si se puede esquivar lo decide el servidor.
 */
final class DodgeInput {

    private DodgeInput() {}

    /** Ticks como mucho entre los dos toques. */
    private static final int WINDOW = 6;
    /** Lado que se envía por cada tecla: izquierda, derecha, atrás. */
    private static final int[] SIDES = {-1, 1, 0};

    private static final boolean[] wasDown = new boolean[3];
    private static final int[] sinceTap = {WINDOW + 1, WINDOW + 1, WINDOW + 1};

    static void tick(Minecraft mc) {
        KeyMapping[] keys = {mc.options.keyLeft, mc.options.keyRight, mc.options.keyDown};
        for (int i = 0; i < keys.length; i++) {
            boolean down = mc.screen == null && keys[i].isDown();
            if (sinceTap[i] <= WINDOW) sinceTap[i]++;
            if (down && !wasDown[i]) {
                if (sinceTap[i] <= WINDOW && canDodge()) {
                    PacketDistributor.sendToServer(
                            new AttributeActionPacket(AttributeActionPacket.Action.DODGE, SIDES[i]));
                    sinceTap[i] = WINDOW + 1;
                } else {
                    sinceTap[i] = 0;
                }
            }
            wasDown[i] = down;
        }
    }

    private static boolean canDodge() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap != null && cap.isNenActivated() && NenConfig.COMMON.attrDodgeEnabled.get()
                && HunterAttributes.has(cap, HunterAttribute.AGILIDAD, 2);
    }
}
