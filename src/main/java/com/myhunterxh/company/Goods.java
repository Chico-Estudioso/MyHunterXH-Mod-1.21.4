package com.myhunterxh.company;

import com.myhunterxh.common.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/** Lo que se saca al día con cada oficio, a lo que se vende y lo que no se toca. */
public final class Goods {

    /** Lo que saca alguien en un día entero rindiendo como cien. */
    public record Yield(Item item, double perDay) {}

    /**
     * Lo que se vende en el mercado.
     *
     * @param price lo que dan por uno
     * @param keep  los que se guardan siempre, para obras y para comer
     */
    public record Ware(Item item, int price, int keep) {}

    /** Piezas que pasa por la fragua al día quien trabaja en ella, y cuántas funde cada carbón. */
    static final double SMELTED = 48;
    static final int PER_COAL = 4;
    /** Jenny que vende al día quien lleva el puesto. */
    static final double SOLD = 1_100;
    /** Raciones al día por cabeza. */
    static final int RATION = 2;

    private Goods() {}

    public static List<Yield> of(Job job) {
        return switch (job) {
            case LABRIEGO -> List.of(new Yield(Items.BREAD, 22), new Yield(Items.CARROT, 10));
            case LENADOR -> List.of(new Yield(Items.OAK_LOG, 96));
            case MINERO -> List.of(new Yield(Items.COBBLESTONE, 96), new Yield(Items.COAL, 24), new Yield(Items.RAW_IRON, 24),
                    new Yield(Items.RAW_GOLD, 8), new Yield(ModItems.RAW_NEN_CRYSTAL.get(), 1));
            default -> List.of();
        };
    }

    public static List<Item> food() { return List.of(Items.CARROT, Items.BREAD); }

    /** De lo que más se paga a lo que menos. El Nen en bruto no se vende: es para ti. */
    public static List<Ware> wares() {
        return List.of(new Ware(Items.GOLD_INGOT, 45, 0), new Ware(Items.IRON_INGOT, 24, 48), new Ware(Items.RAW_GOLD, 20, 8),
                new Ware(Items.RAW_IRON, 10, 24), new Ware(Items.COAL, 5, 16), new Ware(Items.OAK_LOG, 5, 96), new Ware(Items.BREAD, 4, 48),
                new Ware(Items.CARROT, 3, 16), new Ware(Items.COBBLESTONE, 1, 96));
    }

    static Item smelted(Item raw) { return raw == Items.RAW_IRON ? Items.IRON_INGOT : Items.GOLD_INGOT; }
}
