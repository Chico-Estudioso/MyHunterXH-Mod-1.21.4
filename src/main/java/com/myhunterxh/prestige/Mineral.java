package com.myhunterxh.prestige;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Los cinco minerales, uno por cada vez que se renace. Están en el mundo para todos, pero quien no ha llegado solo ve piedra. */
public enum Mineral {
    ECOLITA("ecolita", 1, 0x6FE0CF),
    BRASALMA("brasalma", 2, 0xFF8040),
    PURPURITA("purpurita", 3, 0xB95AFF),
    VACUITA("vacuita", 4, 0x6C86FF),
    ALBORITA("alborita", 5, 0xFFE9A8);

    public final String id;
    /** Cuántas veces hay que haber renacido para reconocerlo. */
    public final int prestige;
    public final int color;

    Mineral(String id, int prestige, int color) {
        this.id = id;
        this.prestige = prestige;
        this.color = color;
    }

    /** La piedra en la que se esconde: es lo que ve, y lo que saca, quien no lo reconoce. */
    public Block base() {
        return switch (this) {
            case ECOLITA -> Blocks.DEEPSLATE;
            case BRASALMA -> Blocks.NETHERRACK;
            case PURPURITA, ALBORITA -> ModBlocks.PORPORA_STONE.get();
            case VACUITA -> Blocks.END_STONE;
        };
    }

    public Block ore() { return ModBlocks.MINERAL_ORES.get(this).get(); }

    public Item item() { return ModItems.MINERALS.get(this).get(); }

    public boolean isKnownWith(int rebirths) { return rebirths >= prestige; }

    public String key() { return "mineral.myhunterxh." + id; }

    /** El que se empieza a reconocer con ese prestigio, o null. */
    public static Mineral of(int prestige) { return prestige >= 1 && prestige <= values().length ? values()[prestige - 1] : null; }
}
