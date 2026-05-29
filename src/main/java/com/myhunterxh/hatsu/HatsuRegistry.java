package com.myhunterxh.hatsu;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registro global de tecnicas Hatsu. Las tecnicas se registran una sola vez (al cargar
 * el mod) y desde entonces estan disponibles para aprender y para la rueda. Mantener el
 * orden de insercion da un orden estable en menus.
 */
public final class HatsuRegistry {

    private static final Map<String, HatsuTechnique> REGISTRY = new LinkedHashMap<>();

    private HatsuRegistry() {}

    public static <T extends HatsuTechnique> T register(T technique) {
        REGISTRY.put(technique.id(), technique);
        return technique;
    }

    @Nullable
    public static HatsuTechnique get(String id) {
        return REGISTRY.get(id);
    }

    public static boolean exists(String id) {
        return REGISTRY.containsKey(id);
    }

    public static Collection<HatsuTechnique> all() {
        return Collections.unmodifiableCollection(REGISTRY.values());
    }
}
