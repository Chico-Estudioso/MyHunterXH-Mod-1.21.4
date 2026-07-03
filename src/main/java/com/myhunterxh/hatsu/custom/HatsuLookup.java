package com.myhunterxh.hatsu.custom;

import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;

/**
 * Resolución de ids de Hatsu que tiene en cuenta los <b>Hatsus creados por el jugador</b>. Los ids
 * {@code custom:*} se construyen desde la definición guardada en la capability del jugador; el resto se
 * buscan en el {@link HatsuRegistry} global. Todos los puntos del pipeline que hoy hacen
 * {@code HatsuRegistry.get(id)} para <b>castear</b> deben pasar por aquí para que los Hatsus propios
 * funcionen.
 */
public final class HatsuLookup {

    public static final String CUSTOM_PREFIX = "custom:";

    private HatsuLookup() {}

    public static boolean isCustom(String id) {
        return id != null && id.startsWith(CUSTOM_PREFIX);
    }

    /** Id de slot de Hatsu propio (custom:0/1/2). */
    public static String slotId(int slot) {
        return CUSTOM_PREFIX + slot;
    }

    /** Resuelve un id a su técnica; {@code null} si no existe. */
    public static HatsuTechnique resolve(INenCapability cap, String id) {
        if (id == null || id.isEmpty()) return null;
        if (isCustom(id)) {
            if (cap == null) return null;
            CustomHatsuData data = cap.getCustomHatsu(id);
            return data == null ? null : new CustomHatsuTechnique(id, data);
        }
        return HatsuRegistry.get(id);
    }
}
