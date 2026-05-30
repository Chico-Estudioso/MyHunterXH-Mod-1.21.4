package com.myhunterxh.nen.mau;

import com.myhunterxh.nen.NenType;

import java.util.EnumMap;
import java.util.Map;

/**
 * Registro de las tecnicas Mau por tipo de Nen. Cada tipo tiene exactamente una Mau
 * (el Transmutador despacha internamente segun su afinidad elemental).
 */
public final class MauRegistry {

    private static final Map<NenType, MauTechnique> BY_TYPE = new EnumMap<>(NenType.class);

    private MauRegistry() {}

    public static void register(NenType type, MauTechnique technique) {
        BY_TYPE.put(type, technique);
    }

    public static MauTechnique forType(NenType type) {
        return BY_TYPE.get(type);
    }
}
