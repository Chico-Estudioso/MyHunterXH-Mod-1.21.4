package com.myhunterxh.nen.mau;

import com.myhunterxh.nen.NenType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Registro de las técnicas Mau (触). Doble índice:
 * <ul>
 *   <li><b>por tipo</b>: cada tipo de Nen tiene su Mau <i>por defecto</i> (la que traes al
 *       desbloquear el Nen). El Transmutador despacha internamente según su afinidad elemental.</li>
 *   <li><b>por id</b>: todas las Maus (las 6 de tipo + las <i>nuevas diseñadas aparte</i>) se
 *       indexan por un id de texto, que es lo que el jugador tiene desbloqueado/equipado.</li>
 * </ul>
 * El id de una Mau de tipo es el nombre serializado de su tipo (p. ej. {@code "enhancer"}); las
 * Maus nuevas se registran con su propio id.
 */
public final class MauRegistry {

    private static final Map<NenType, MauTechnique> BY_TYPE = new EnumMap<>(NenType.class);
    private static final Map<String, MauTechnique> BY_ID = new LinkedHashMap<>();
    /** Tipo requerido de cada Mau por id (o {@code null} si es universal / sin tipo). */
    private static final Map<String, NenType> TYPE_OF = new LinkedHashMap<>();
    /** Rareza de cada Mau por id (por defecto {@link MauRarity#COMUN}). */
    private static final Map<String, MauRarity> RARITY_OF = new LinkedHashMap<>();

    private MauRegistry() {}

    /** Registra la Mau <b>por defecto</b> de un tipo (rareza común). Se indexa por id = tipo serializado. */
    public static void register(NenType type, MauTechnique technique) {
        register(type, MauRarity.COMUN, technique);
    }

    /** Registra la Mau <b>por defecto</b> de un tipo con su rareza. Se indexa por id = tipo serializado. */
    public static void register(NenType type, MauRarity rarity, MauTechnique technique) {
        BY_TYPE.put(type, technique);
        String id = type.getSerialName();
        BY_ID.put(id, technique);
        TYPE_OF.put(id, type);
        RARITY_OF.put(id, rarity == null ? MauRarity.COMUN : rarity);
    }

    /**
     * Registra una Mau <b>nueva</b> (diseñada aparte) con su propio id (rareza común). {@code requiredType}
     * puede ser {@code null} si cualquier tipo puede equiparla.
     */
    public static void register(String id, NenType requiredType, MauTechnique technique) {
        register(id, requiredType, MauRarity.COMUN, technique);
    }

    /** Registra una Mau nueva con su id, tipo requerido y rareza. */
    public static void register(String id, NenType requiredType, MauRarity rarity, MauTechnique technique) {
        BY_ID.put(id, technique);
        TYPE_OF.put(id, requiredType);
        RARITY_OF.put(id, rarity == null ? MauRarity.COMUN : rarity);
    }

    /** Rareza de una Mau por id (común si no consta). */
    public static MauRarity rarityOf(String id) {
        return RARITY_OF.getOrDefault(id, MauRarity.COMUN);
    }

    /** Mau por defecto de un tipo. */
    public static MauTechnique forType(NenType type) {
        return BY_TYPE.get(type);
    }

    /** Id de la Mau por defecto de un tipo (el que se equipa al desbloquear el Nen). */
    public static String defaultIdFor(NenType type) {
        return type == null ? NenType.ENHANCER.getSerialName() : type.getSerialName();
    }

    /** Mau por id, o {@code null} si no existe. */
    public static MauTechnique byId(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static boolean exists(String id) {
        return id != null && BY_ID.containsKey(id);
    }

    /** Tipo requerido de una Mau (o {@code null} si es universal / desconocida). */
    public static NenType requiredType(String id) {
        return TYPE_OF.get(id);
    }

    /** Todos los ids registrados (orden de inserción: primero las 6 de tipo). */
    public static Set<String> allIds() {
        return Collections.unmodifiableSet(BY_ID.keySet());
    }
}
