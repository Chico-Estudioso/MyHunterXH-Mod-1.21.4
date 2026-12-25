package com.myhunterxh.company;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.Locale;

/**
 * Los edificios del clan. Tres niveles cada uno, siempre sobre la misma huella: se coloca una vez y crece en su sitio. Cada
 * columna de números es un nivel. Las formas están en {@link Plans}.
 */
public enum BuildingKind {
    //            huella    nivel de clan   Jenny                       madera                piedra              hierro            plazas
    SEDE(1, 15, 13, new int[] {1, 4, 7}, new int[] {0, 30_000, 90_000}, new int[] {0, 96, 192}, new int[] {0, 128, 256}, new int[] {0, 16, 48}, new int[] {1, 2, 3}),
    CASA(5, 9, 9, new int[] {1, 2, 5}, new int[] {3_000, 6_000, 14_000}, new int[] {32, 64, 128}, new int[] {16, 32, 64}, new int[] {0, 0, 8}, new int[] {2, 3, 4}),
    HUERTO(1, 13, 11, new int[] {1, 2, 5}, new int[] {2_000, 5_000, 12_000}, new int[] {24, 48, 96}, new int[] {0, 16, 32}, new int[] {0, 4, 8}, new int[] {1, 2, 3}),
    ASERRADERO(1, 11, 9, new int[] {1, 3, 5}, new int[] {3_000, 7_000, 15_000}, new int[] {16, 48, 96}, new int[] {24, 48, 96}, new int[] {0, 8, 16}, new int[] {1, 2, 3}),
    MINA(1, 11, 11, new int[] {2, 3, 6}, new int[] {4_000, 9_000, 20_000}, new int[] {48, 96, 160}, new int[] {16, 32, 64}, new int[] {0, 12, 24}, new int[] {1, 2, 3}),
    MERCADO(1, 13, 9, new int[] {2, 4, 6}, new int[] {5_000, 10_000, 22_000}, new int[] {48, 96, 160}, new int[] {16, 48, 96}, new int[] {0, 8, 16}, new int[] {1, 2, 3}),
    DOJO(1, 17, 17, new int[] {2, 4, 7}, new int[] {8_000, 20_000, 50_000}, new int[] {64, 128, 256}, new int[] {48, 96, 192}, new int[] {0, 16, 32}, new int[] {3, 5, 8}),
    FRAGUA(1, 9, 9, new int[] {3, 4, 6}, new int[] {5_000, 10_000, 22_000}, new int[] {32, 48, 96}, new int[] {64, 128, 256}, new int[] {8, 24, 48}, new int[] {1, 2, 2}),
    ENFERMERIA(1, 11, 9, new int[] {3, 5, 7}, new int[] {6_000, 12_000, 25_000}, new int[] {48, 96, 160}, new int[] {32, 64, 128}, new int[] {4, 12, 24}, new int[] {1, 1, 2}),
    EMBARCADERO(1, 13, 13, new int[] {6, 7, 9}, new int[] {25_000, 50_000, 90_000}, new int[] {128, 192, 256}, new int[] {64, 128, 256}, new int[] {32, 64, 96}, new int[] {0, 0, 0}),
    /** Donde Mauro enseña y compra. No da puestos de trabajo. */
    PABELLON(1, 11, 11, new int[] {1, 3, 5}, new int[] {2_500, 8_000, 18_000}, new int[] {32, 64, 128}, new int[] {16, 48, 96}, new int[] {0, 8, 16}, new int[] {0, 0, 0});

    public static final int LEVELS = 3;

    public final String id = name().toLowerCase(Locale.ROOT);
    /** Cuántos puede haber. */
    public final int most;
    /** Huella, con la puerta mirando al norte. */
    public final int width, depth;
    private final int[] clanLevel, jenny, wood, stone, iron, places;

    BuildingKind(int most, int width, int depth, int[] clanLevel, int[] jenny, int[] wood, int[] stone, int[] iron, int[] places) {
        this.most = most;
        this.width = width;
        this.depth = depth;
        this.clanLevel = clanLevel;
        this.jenny = jenny;
        this.wood = wood;
        this.stone = stone;
        this.iron = iron;
        this.places = places;
    }

    /** Lo que cuesta un nivel. */
    public record Cost(int jenny, int wood, int stone, int iron) {}

    public Cost cost(int level) { return new Cost(jenny[level - 1], wood[level - 1], stone[level - 1], iron[level - 1]); }

    /** Nivel del clan con el que se puede levantar ese nivel del edificio. */
    public int needs(int level) { return clanLevel[level - 1]; }

    /** Camas de una casa; en los demás, cuánta gente puede trabajar. */
    public int places(int level) { return level < 1 ? 0 : places[level - 1]; }

    public Component label() { return Component.translatable("clan.myhunterxh.building." + id); }
    public Component what() { return Component.translatable("clan.myhunterxh.building." + id + ".what"); }

    public Item icon() {
        return switch (this) {
            case SEDE -> Items.PURPLE_BANNER;
            case CASA -> Items.PURPLE_BED;
            case HUERTO -> Items.WHEAT;
            case ASERRADERO -> Items.IRON_AXE;
            case MINA -> Items.IRON_PICKAXE;
            case MERCADO -> Items.EMERALD;
            case DOJO -> Items.TARGET;
            case FRAGUA -> Items.ANVIL;
            case ENFERMERIA -> Items.GOLDEN_APPLE;
            case EMBARCADERO -> Items.FEATHER;
            case PABELLON -> Items.LEATHER;
        };
    }

    public static BuildingKind byId(String id) {
        for (BuildingKind k : values()) if (k.id.equals(id)) return k;
        return null;
    }
}
