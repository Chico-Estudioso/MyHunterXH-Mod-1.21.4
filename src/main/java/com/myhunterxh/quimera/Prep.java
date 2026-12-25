package com.myhunterxh.quimera;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.NenType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/** Lo que uno lleva puesto por haberlo tomado o vendado: cinco preparados y una venda de ligamento por tipo. Solo uno a la vez. */
public enum Prep {
    /** No se pasa hambre. */
    ARROZ("rice_ball", null, 0xF2EAD0),
    /** Los atributos se entrenan más deprisa. */
    PAN("aura_bread", null, 0xE8B45A),
    /** Quita lo malo al tomarlo, y meditar cunde más. */
    TE("jasmine_tea", null, 0xBFE08A),
    /** El En llega más lejos. */
    LENTE("silver_lens", null, 0xC8D4E8),
    /** La maestría de Shu sube más. */
    GOMINOLA("quetelin_gum", null, 0xFF8AC0),

    VENDA_POTENCIADOR(NenType.ENHANCER),
    VENDA_TRANSMUTADOR(NenType.TRANSMUTER),
    VENDA_EMISOR(NenType.EMITTER),
    VENDA_CONJURADOR(NenType.CONJURER),
    VENDA_MANIPULADOR(NenType.MANIPULATOR),
    VENDA_ESPECIALISTA(NenType.SPECIALIST);

    /** El id de su objeto. */
    public final String id;
    /** El tipo cuyos Hatsus abarata, o null si no es una venda. */
    public final NenType type;
    public final int color;

    Prep(String id, NenType type, int color) {
        this.id = id;
        this.type = type;
        this.color = color;
    }

    Prep(NenType type) { this("ligament_wrap_" + type.getSerialName(), type, type.getColor() & 0xFFFFFF); }

    public Item item() { return ModItems.PREPS.get(this).get(); }

    public Component label() { return Component.translatable("item.myhunterxh." + id); }

    /** Lo que hace. */
    public Component text() {
        return type == null ? Component.translatable("item.myhunterxh." + id + ".desc")
                : Component.translatable("prep.myhunterxh.wrap", Component.translatable("nen.myhunterxh.type." + type.getSerialName()));
    }

    /** Cuánto queda, en las recargas del jugador: así se guarda, baja solo y llega al cliente. */
    public String key() { return "prep_" + id; }

    public static Prep wrap(NenType type) {
        for (Prep p : values()) if (p.type == type) return p;
        return null;
    }
}
