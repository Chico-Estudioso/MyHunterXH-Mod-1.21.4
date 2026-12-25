package com.myhunterxh.robe;

import java.util.Locale;

/** Dibujos ya hechos, para empezar por algo que quede bien sin saber pintar. Usan dos colores: el fondo y el dibujo. */
public enum RobeMotif {
    LISA {
        @Override boolean at(RobeZone z, int x, int y) { return false; }
    },
    /** Filo en el bajo, los puños, el cierre de delante, la capucha y el cuello. */
    RIBETE {
        @Override boolean at(RobeZone z, int x, int y) {
            return switch (z) {
                case BODY -> y >= z.h - 3 || x == 15 || x == 16;
                case RIGHT_SLEEVE, LEFT_SLEEVE -> y >= z.h - 3;
                case HOOD -> y >= 16 && x >= 16 && x < 32 && (x < 18 || x >= 30 || y < 21) || y >= 30;
                case COLLAR -> y == 0 || x == 29 || x == 30;
            };
        }
    },
    NUBES {
        @Override boolean at(RobeZone z, int x, int y) {
            if (z == RobeZone.COLLAR) return y == 0;
            // Nubes de panza plana, en filas alternas.
            int row = Math.floorDiv(y, 14), cx = Math.floorMod(x + row * 8 + 4, 16), cy = Math.floorMod(y, 14) - 4;
            return cy >= 0 && cy < CLOUD.length && CLOUD[cy].charAt(cx) == '#';
        }
    },
    /** Suben desde el bajo y desde los puños. */
    LLAMAS {
        @Override boolean at(RobeZone z, int x, int y) {
            if (z == RobeZone.COLLAR) return y >= 3;
            x = Math.floorMod(x + (z.h - y) / 4, z.w); // las lenguas se tuercen al subir
            double off = Math.abs((x % 8 + 0.5) / 4 - 1), tongue = switch (x / 8 & 3) { case 0 -> 0.50; case 1 -> 0.26; case 2 -> 0.40; default -> 0.20; };
            return y >= z.h - z.h * (0.10 + tongue * Math.pow(1 - off, 1.5));
        }
    },
    RAYAS {
        @Override boolean at(RobeZone z, int x, int y) { return Math.floorMod(x, 8) >= 6; }
    },
    /** De un color a otro, con trama. */
    DEGRADADO {
        @Override boolean at(RobeZone z, int x, int y) {
            if (z == RobeZone.COLLAR) return false;
            int[] dither = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
            double t = (y - z.h * 0.3) / (z.h * 0.7);
            return t * 22 > dither[(y & 3) * 4 + (x & 3)] + 1;
        }
    };

    private static final String[] CLOUD = {
            ".....###........",
            "...######.##....",
            "..###########...",
            ".#############..",
            "..###########...",
            "................",
    };

    /** ¿Va ahí el color del dibujo? */
    abstract boolean at(RobeZone z, int x, int y);

    void paint(RobeDraft draft, byte base, byte drawing) {
        for (RobeZone z : RobeZone.values()) {
            for (int y = 0; y < z.h; y++) for (int x = 0; x < z.w; x++) draft.put(z, x, y, at(z, x, y) ? drawing : base);
        }
    }

    public String key() { return "screen.myhunterxh.robe.motif." + name().toLowerCase(Locale.ROOT); }
}
