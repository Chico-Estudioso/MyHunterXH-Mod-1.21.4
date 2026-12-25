package com.myhunterxh.company;

import java.util.Random;

/**
 * El aspecto de un miembro del clan, sacado de su semilla: piel, pelo, ojos y ropa. Las caras las pinta el cliente a partir de esto, así
 * que no hacen falta imágenes ni hay dos iguales. La ropa la pone el oficio. (Viene de Cari&amp;Company, del propio autor.)
 */
public record Look(int skin, int hair, int hairStyle, int eyes, int shirt, int pants, int shoes, boolean freckles) {

    public static final int[] SKINS = {0xFFF6D7C3, 0xFFEFC3A4, 0xFFD9A07A, 0xFFB97A56, 0xFF8D5A3B, 0xFF5E3A24};
    /** Los últimos, menos corrientes, salen poco. */
    public static final int[] HAIRS = {0xFF2B1B10, 0xFF1C1C22, 0xFF4A2E1A, 0xFF7A4A24, 0xFFB5823B, 0xFFE3C27A, 0xFF9C3A1E,
            0xFFD9DCE6, 0xFF3C5A9A, 0xFFC2588E, 0xFF3F7D5A};
    private static final int COMMON_HAIRS = 7;
    /** 0 rapado, 1 corto, 2 de punta, 3 media melena, 4 melena, 5 coleta. */
    public static final int HAIR_STYLES = 6;
    public static final int[] EYES = {0xFF3B2414, 0xFF2F5D8A, 0xFF3E7A3A, 0xFF6B4A2B, 0xFF7A3FA0};
    public static final int[] SHIRTS = {0xFFC0392B, 0xFF2980B9, 0xFF27AE60, 0xFF8E44AD, 0xFFF39C12, 0xFF16A085, 0xFFD35400, 0xFF7F8C8D,
            0xFFE84393, 0xFF34495E};
    public static final int[] PANTS = {0xFF2C3E50, 0xFF5D4037, 0xFF37474F, 0xFF1B4F72, 0xFF4E342E, 0xFF263238};
    public static final int[] SHOES = {0xFF3E2723, 0xFF212121, 0xFF5D4037, 0xFF455A64};

    public static Look of(long seed) {
        Random random = new Random(seed);
        int skin = random.nextInt(SKINS.length);
        int hair = random.nextInt(6) == 0 ? COMMON_HAIRS + random.nextInt(HAIRS.length - COMMON_HAIRS) : random.nextInt(COMMON_HAIRS);
        return new Look(skin, hair, random.nextInt(9) == 0 ? 0 : 1 + random.nextInt(HAIR_STYLES - 1), random.nextInt(EYES.length),
                random.nextInt(SHIRTS.length), random.nextInt(PANTS.length), random.nextInt(SHOES.length), random.nextInt(4) == 0);
    }

    public int skinColor() { return SKINS[skin]; }
    public int hairColor() { return HAIRS[hair]; }
    public int eyeColor() { return EYES[eyes]; }
    public int shoeColor() { return SHOES[shoes]; }

    /** La camisa del oficio, o la suya si no tiene. */
    public int shirtColor(Job job) {
        return switch (job) {
            case LABRIEGO -> 0xFFE9D8A6;     // camisa clara, con peto encima
            case LENADOR -> 0xFFB03A2E;      // cuadros rojos
            case MINERO -> 0xFF5C5148;       // de faena
            case HERRERO -> 0xFF7A6A5A;      // lino, con delantal de cuero
            case MERCADER -> 0xFF7B2D8E;     // túnica morada
            case SANADOR -> 0xFFEDF3F1;      // bata blanca
            case CONSTRUCTOR -> 0xFFD98A2B;  // chaleco naranja
            case INSTRUCTOR -> 0xFF23232E;   // kimono oscuro
            case ALUMNO -> 0xFFF2F0EA;       // kimono blanco
            case NINGUNO -> SHIRTS[shirt];
        };
    }

    public int pantsColor(Job job) {
        return switch (job) {
            case LABRIEGO -> 0xFF3A5A8C;
            case MINERO -> 0xFF3B3B3B;
            case SANADOR, ALUMNO -> 0xFFE4E2DA;
            case INSTRUCTOR -> 0xFF2D2D3A;
            default -> PANTS[pants];
        };
    }
}
