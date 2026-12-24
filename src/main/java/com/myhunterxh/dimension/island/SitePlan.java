package com.myhunterxh.dimension.island;

/**
 * Planos de los lugares de la isla. Cada plano dice qué bloque va en cada punto, contado desde el centro del lugar:
 * {@code y = 0} es donde se pisa y {@code y = -1} el suelo. Sin clases de Minecraft, para poder dibujarlos fuera del
 * juego; los coloca {@code IslandSitePiece}.
 */
public final class SitePlan {

    /** Dónde se dibuja el plano. */
    public interface Canvas {
        /** {@code block}: id con sus propiedades, como en {@code /setblock}. Sin prefijo, es de Minecraft. */
        void set(int x, int y, int z, String block);

        /** @param role qué hace al hablarle ({@code IslandFolk}); vacío = lo que ya hiciera esa entidad */
        void npc(int x, int y, int z, String entity, String role, String name, int yaw);

        void chest(int x, int y, int z, String facing);
    }

    /** Punto {x, z} donde aparece el jugador al viajar a un lugar, desde su centro. Siempre despejado. */
    public static int[] arrival(IslandSite site) {
        return switch (site) {
            case MERCADO -> new int[]{0, 11};
            case PUERTO -> new int[]{0, 7};
            case CONTRATOS -> new int[]{0, 7};
            case CARRERA, CACERIA -> new int[]{0, 3};
            case CIENAGA -> new int[]{0, 3};
            case PALACIO -> new int[]{0, PalacePlan.ARRIVAL_Z};
            default -> new int[]{0, 0};
        };
    }

    private static final String GRASS = "myhunterxh:porpora_grass_block";
    private static final String ROCK = "myhunterxh:porpora_rock";
    private static final String STONE = "myhunterxh:porpora_stone";
    private static final String LOG = "myhunterxh:porpora_log";
    private static final String LEAVES = "myhunterxh:porpora_leaves";
    private static final String LAMP = "myhunterxh:aura_lantern";
    private static final String CRYSTAL = "myhunterxh:refined_nen_crystal_block";
    private static final String AIR = "air";

    /** Distancia del centro a cada roca de la cantera, y cuántas hay. */
    public static final int QUARRY_RADIUS = 9;
    public static final int QUARRY_ROCKS = 8;
    /** Radio del círculo que no se puede pisar fuera en la playa y en la corriente. */
    public static final int BEACH_RING = 6;
    public static final int WIND_RING = 5;
    /** Faroles de la ciénaga, desde el centro. */
    private static final int[][] SWAMP_LAMPS = {{-6, -9}, {9, -14}, {16, 2}, {4, 8}, {-10, 15}, {-19, -1}};

    /** Medio lado y altura de la caja que ocupa un plano. */
    static final int REACH = 40;
    public static final int DEPTH = 12;

    public static int reach(IslandSite site) {
        return site == IslandSite.PALACIO ? 62 : REACH;
    }

    public static int height(IslandSite site) {
        return site == IslandSite.PALACIO ? 50 : 26;
    }

    private SitePlan() {}

    public static void draw(IslandSite site, Canvas c) {
        switch (site) {
            case SANTUARIO -> sanctuary(c);
            case MERCADO -> market(c);
            case PUERTO -> harbour(c);
            case CONTRATOS -> contracts(c);
            case CARRERA -> race(c);
            case CACERIA -> hunt(c);
            case CANTERA -> quarry(c);
            case PLAYA -> beach(c);
            case CIENAGA -> swamp(c);
            case CORRIENTE -> wind(c);
            case PALACIO -> PalacePlan.draw(c);
        }
    }

    // ── Puntos que también usan los entrenamientos ────────────────────────────

    /** Posición {x, z} de la roca {@code i} de la cantera, desde el centro. */
    public static int[] quarryRock(int i) {
        double a = Math.toRadians(i * 360.0 / QUARRY_ROCKS + 22.5);
        return new int[]{(int) Math.round(Math.cos(a) * QUARRY_RADIUS), (int) Math.round(Math.sin(a) * QUARRY_RADIUS)};
    }

    public static int[][] swampLamps() {
        return SWAMP_LAMPS;
    }

    // ── Santuario de llegada ──────────────────────────────────────────────────

    private static void sanctuary(Canvas c) {
        clear(c, 18, 20);
        disc(c, 0, -1, 0, 18, (d, x, z) -> d > 16.6 ? STONE : d > 12.5 ? GRASS : d > 11.3 ? "purpur_block"
                : d < 3.2 ? "chiseled_stone_bricks" : (x + z & 1) == 0 ? ROCK : "purpur_block");
        c.set(0, -1, 0, "sea_lantern");
        // Anillo de columnas con dosel.
        int n = 8;
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(i * 360.0 / n + 22.5);
            int x = round(Math.cos(a) * 11), z = round(Math.sin(a) * 11);
            for (int y = 0; y < 8; y++) c.set(x, y, z, y == 0 || y == 7 ? "purpur_block" : "purpur_pillar");
            c.set(x, 8, z, LAMP);
            double b = Math.toRadians((i + 1) * 360.0 / n + 22.5);
            int x2 = round(Math.cos(b) * 11), z2 = round(Math.sin(b) * 11);
            for (int s = 1; s < 8; s++) {
                int lx = x + round((x2 - x) * s / 8.0), lz = z + round((z2 - z) * s / 8.0);
                c.set(lx, 7, lz, s == 4 ? "purpur_block" : LEAVES);
                if (s == 4) c.set(lx, 6, lz, "lantern[hanging=true]");
            }
        }
        // Agujas de cristal en los cuatro puntos cardinales: se ven desde lejos.
        for (int[] d : new int[][]{{15, 0}, {-15, 0}, {0, 15}, {0, -15}}) {
            int ox = Integer.signum(d[0]), oz = Integer.signum(d[1]);
            for (int side = -1; side <= 1; side += 2) {
                int x = d[0] + oz * side * 3, z = d[1] + ox * side * 3;
                for (int y = 0; y < 13; y++) c.set(x, y, z, y < 4 ? STONE : y < 10 ? "purpur_pillar" : CRYSTAL);
                c.set(x, 13, z, "end_rod");
                c.set(x + ox, 0, z + oz, STONE);
                c.set(x - ox, 0, z - oz, STONE);
            }
            for (int k = 13; k <= 18; k++) {
                for (int s = -2; s <= 2; s++) c.set(ox * k + oz * s, -1, oz * k + ox * s, ROCK);
            }
        }
        c.set(5, 0, -5, "myhunterxh:meditation_stone");
        c.set(-5, 0, -5, "myhunterxh:meditation_stone");
    }

    // ── Mercado Naipe ─────────────────────────────────────────────────────────

    private static void market(Canvas c) {
        clear(c, 30, 18);
        disc(c, 0, -1, 0, 30, (d, x, z) -> d > 28.7 ? STONE : d <= 14.5 && d > 13.2 ? "purpur_block"
                : d <= 13.2 ? ((x >> 1) + (z >> 1) & 1) == 0 ? "purpur_block" : "white_terracotta"
                : Math.abs(x) <= 2 || Math.abs(z) <= 2 ? ROCK : GRASS);
        fountain(c, 0, 0);
        // La Casa Naipe: dos cartas apoyadas una en otra, como un castillo de naipes.
        cardHouse(c, 0, -21);
        c.npc(0, 0, -16, "mercader_tematico", "naipe", "§dNaipe", 0);
        // Puestos alrededor de la plaza.
        stall(c, 11, -7, "red_wool", "white_wool");
        c.npc(11, 0, -7, "comerciante_ambulante", "", "§6Comerciante", 90);
        stall(c, 11, 7, "purple_wool", "white_wool");
        c.npc(11, 0, 7, "mercader_tematico", "", "§5Mercader", 90);
        stall(c, -11, -7, "blue_wool", "white_wool");
        c.set(-11, 0, -7, "myhunterxh:alchemy_table");
        stall(c, -11, 7, "yellow_wool", "white_wool");
        c.set(-11, 0, 7, "myhunterxh:jenny_vault");
        house(c, 21, -15, 4, 4, 5, 'w', "magenta_terracotta");
        house(c, -21, -15, 4, 4, 5, 'e', "purple_terracotta");
        house(c, 21, 15, 4, 4, 6, 'w', "purple_terracotta");
        house(c, -21, 15, 4, 4, 6, 'e', "magenta_terracotta");
        c.npc(4, 0, 9, "aldeano_cazador", "vecino", "", 200);
        c.npc(-5, 0, -9, "periodista", "vecino", "", 20);
        gate(c, 0, 28, true);
        gate(c, 28, 0, false);
        gate(c, -28, 0, false);
        lampRing(c, 17, 8);
    }

    /** Dos cartas gigantes en tienda de campaña, con un corazón pintado. */
    private static void cardHouse(Canvas c, int cx, int cz) {
        for (int x = -6; x <= 6; x++) for (int z = -4; z <= 4; z++) c.set(cx + x, -1, cz + z, "purpur_block");
        for (int y = 0; y <= 12; y++) {
            int half = 6 - y / 2;
            for (int z = -4; z <= 4; z++) {
                boolean border = z == -4 || z == 4 || y == 0 || y == 12;
                boolean heart = heart(z, y - 5);
                String card = border ? "gold_block" : heart ? "red_concrete" : "white_concrete";
                c.set(cx + half, y, cz + z, card);
                c.set(cx - half, y, cz + z, card);
            }
            // El fondo se cierra; por delante se entra.
            for (int x = -half + 1; x < half; x++) c.set(cx + x, y, cz - 3, y % 4 == 3 ? "purpur_block" : "purple_terracotta");
        }
        c.set(cx, 8, cz + 1, "chain");
        c.set(cx, 7, cz + 1, "lantern[hanging=true]");
        for (int x = -2; x <= 2; x++) c.set(cx + x, 0, cz - 1, "chiseled_bookshelf[facing=south]");
        c.chest(cx + 3, 0, cz - 2, "south");
    }

    private static boolean heart(int z, int y) {
        int a = Math.abs(z);
        return switch (y) {
            case 3 -> a == 1 || a == 2;
            case 2, 1 -> a <= 2;
            case 0 -> a <= 1;
            case -1 -> a == 0;
            default -> false;
        };
    }

    // ── Puerto Retorno ────────────────────────────────────────────────────────

    private static void harbour(Canvas c) {
        clear(c, 26, 18);
        disc(c, 0, -1, 0, 26, (d, x, z) -> z > 16 ? "spruce_planks" : Math.abs(x) <= 3 ? "spruce_planks"
                : z > 13 ? "stripped_spruce_log[axis=x]" : d > 24.8 ? STONE : (x * 7 + z * 3 & 7) == 0 ? "gravel" : "smooth_sandstone");
        // Muelle hasta agua profunda.
        for (int z = 17; z <= REACH - 1; z++) {
            for (int x = -3; x <= 3; x++) {
                c.set(x, -1, z, Math.abs(x) == 3 ? "stripped_spruce_log[axis=z]" : "spruce_planks");
                for (int y = 0; y <= 4; y++) c.set(x, y, z, AIR);
            }
            if (z % 5 == 0) {
                for (int side = -3; side <= 3; side += 6) {
                    for (int y = -DEPTH; y <= 0; y++) c.set(side, y, z, "spruce_log");
                    c.set(side, 1, z, "spruce_fence");
                    c.set(side, 2, z, "lantern");
                }
            }
        }
        boat(c, 9, 32);
        // Faro.
        int fx = -15, fz = 12;
        for (int y = 0; y <= 17; y++) {
            double r = y < 2 ? 3.4 : y < 14 ? 2.5 : y == 14 ? 3.6 : 2.0;
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                double d = Math.hypot(x, z);
                if (d > r) continue;
                String b = y >= 15 && y < 17 ? (d > 1.3 ? "magenta_stained_glass" : "sea_lantern")
                        : y == 17 || y == 14 ? "purpur_block"
                        : d > r - 1 ? (y / 3 % 2 == 0 ? "white_concrete" : "purple_concrete") : AIR;
                c.set(fx + x, y, fz + z, b);
            }
        }
        for (int y = 0; y < 14; y++) c.set(fx, y, fz + 1, "ladder[facing=north]");
        for (int y = 0; y < 15; y++) c.set(fx, y, fz + 2, y < 14 ? "purple_concrete" : "purpur_block");
        c.set(fx, 14, fz + 1, AIR);
        c.set(fx + 2, 0, fz, AIR);
        c.set(fx + 3, 0, fz, AIR);
        c.set(fx + 2, 1, fz, AIR);
        c.set(fx + 3, 1, fz, AIR);
        house(c, 14, -10, 5, 4, 5, 'w', "light_blue_terracotta");
        house(c, -14, -10, 5, 4, 5, 'e', "white_terracotta");
        stall(c, 13, 7, "cyan_wool", "white_wool");
        c.npc(13, 0, 7, "comerciante_ambulante", "", "§6Comerciante", 90);
        // Mercancía apilada.
        for (int[] b : new int[][]{{7, 12}, {8, 12}, {8, 13}, {-7, 9}, {-8, 9}}) c.set(b[0], 0, b[1], "barrel[facing=up]");
        c.set(8, 1, 12, "barrel[facing=up]");
        c.set(-8, 1, 9, "barrel[facing=up]");
        c.chest(-9, 0, 9, "east");
        c.npc(0, 0, 14, "aldeano_cazador", "barquero", "§bBarquero", 180);
        gate(c, 0, -24, true);
        lampRing(c, 21, 6);
    }

    /** Barca amarrada, con vela. */
    private static void boat(Canvas c, int cx, int cz) {
        for (int z = -6; z <= 6; z++) {
            int half = Math.abs(z) == 6 ? 0 : Math.abs(z) >= 4 ? 1 : 2;
            for (int x = -half; x <= half; x++) {
                c.set(cx + x, -2, cz + z, "dark_oak_planks");
                boolean side = Math.abs(x) == half;
                c.set(cx + x, -1, cz + z, side ? "dark_oak_planks" : AIR);
                if (side) c.set(cx + x, 0, cz + z, "dark_oak_slab");
            }
        }
        for (int y = -1; y <= 9; y++) c.set(cx, y, cz, "dark_oak_fence");
        for (int y = 3; y <= 8; y++) {
            int w = 1 + (8 - y) / 2;
            for (int z = 1; z <= w + 1; z++) c.set(cx, y, cz + z, y == 6 ? "purple_wool" : "white_wool");
        }
        c.set(cx, 10, cz, "end_rod");
    }

    // ── Villa Pacto ───────────────────────────────────────────────────────────

    private static void contracts(Canvas c) {
        clear(c, 28, 20);
        disc(c, 0, -1, 0, 28, (d, x, z) -> d > 26.7 ? STONE : Math.abs(x) <= 2 || Math.abs(z) <= 2 || d < 9
                ? ((x * 5 + z * 11 & 3) == 0 ? STONE : "deepslate_tiles") : GRASS);
        // Empalizada con cuatro salidas.
        for (int deg = 0; deg < 360; deg += 2) {
            int x = round(Math.cos(Math.toRadians(deg)) * 27), z = round(Math.sin(Math.toRadians(deg)) * 27);
            if (Math.abs(x) <= 4 || Math.abs(z) <= 4) continue;
            int h = (deg / 2) % 3 == 0 ? 4 : 3;
            for (int y = 0; y < h; y++) c.set(x, y, z, LOG);
        }
        gate(c, 0, 27, true);
        gate(c, 0, -27, true);
        gate(c, 27, 0, false);
        gate(c, -27, 0, false);
        // Lonja de contratos: nave alta con el tablón a la vista.
        hall(c, 0, -15);
        // Tablones en la plaza y maniquíes para calentar.
        for (int s = -1; s <= 1; s += 2) {
            c.set(s * 5, 0, 3, "dark_oak_fence");
            c.set(s * 5, 1, 3, "myhunterxh:mission_board");
            c.set(s * 5, 2, 3, "dark_oak_slab");
        }
        for (int i = 0; i < 3; i++) c.set(16 + i * 3, 0, 9, "myhunterxh:training_dummy");
        house(c, 17, -13, 4, 4, 5, 'w', "purple_terracotta");
        house(c, -17, -13, 4, 4, 5, 'e', "gray_terracotta");
        house(c, -17, 13, 4, 4, 6, 'e', "purple_terracotta");
        c.set(17, 0, 14, "myhunterxh:nen_forge");
        c.npc(0, 0, -9, "cazador_elite", "contratos", "§eEscribano", 0);
        c.npc(-6, 0, 8, "comerciante_ambulante", "", "§6Comerciante", 300);
        c.npc(7, 0, 6, "cazador_novel", "vecino", "", 120);
        lampRing(c, 12, 6);
    }

    private static void hall(Canvas c, int cx, int cz) {
        int hx = 8, hz = 5;
        for (int x = -hx; x <= hx; x++) for (int z = -hz; z <= hz; z++) {
            boolean ex = Math.abs(x) == hx, ez = Math.abs(z) == hz;
            c.set(cx + x, -1, cz + z, "dark_oak_planks");
            for (int y = 0; y < 7; y++) {
                boolean post = (ex && (ez || z == 0)) || ez && x % 4 == 0;
                boolean open = z == hz && Math.abs(x) <= 2 && y < 4;
                boolean window = !post && y >= 2 && y <= 4 && (ex || ez);
                c.set(cx + x, y, cz + z, !ex && !ez || open ? AIR : post ? LOG : window ? "purple_stained_glass_pane" : STONE);
            }
        }
        // Tejado a dos aguas.
        for (int k = 0; k <= hz + 1; k++) {
            int z = hz + 1 - k;
            for (int x = -hx - 1; x <= hx + 1; x++) {
                c.set(cx + x, 7 + k, cz + z, "deepslate_tile_stairs[facing=north]");
                c.set(cx + x, 7 + k, cz - z, k == hz + 1 ? "deepslate_tiles" : "deepslate_tile_stairs[facing=south]");
                if (Math.abs(x) == hx) for (int w = -z + 1; w < z; w++) c.set(cx + x, 7 + k, cz + w, "purple_terracotta");
            }
        }
        for (int s = -1; s <= 1; s++) c.set(cx + s * 3, 1, cz - hz + 1, "myhunterxh:reinforced_mission_board");
        for (int x = -4; x <= 4; x++) c.set(cx + x, 0, cz - 1, Math.abs(x) == 4 ? "dark_oak_planks" : "dark_oak_slab[type=top]");
        for (int s = -1; s <= 1; s += 2) {
            c.set(cx + s * 5, 6, cz, "chain");
            c.set(cx + s * 5, 5, cz, "lantern[hanging=true]");
        }
        c.chest(cx - hx + 1, 0, cz - hz + 1, "south");
    }

    // ── Entrenamientos ────────────────────────────────────────────────────────

    /** Arco de salida. El recorrido no se construye: lo marca el entrenamiento. */
    private static void race(Canvas c) {
        clear(c, 10, 9);
        disc(c, 0, -1, 0, 10, (d, x, z) -> d > 8.8 ? STONE : d < 7 && (x + z & 1) == 0 ? "white_concrete" : d < 7 ? "black_concrete" : ROCK);
        for (int s = -1; s <= 1; s += 2) {
            for (int y = 0; y < 6; y++) {
                c.set(s * 5, y, 0, "purpur_pillar");
                c.set(s * 6, y, 0, y < 3 ? STONE : AIR);
            }
            c.set(s * 5, 7, 0, LAMP);
        }
        for (int x = -5; x <= 5; x++) c.set(x, 6, 0, (x & 1) == 0 ? "white_wool" : "black_wool");
        c.npc(4, 0, 5, "killua", "maestro", "", 150);
    }

    /** Círculo de piedras en el bosque. */
    private static void hunt(Canvas c) {
        clear(c, 16, 12);
        disc(c, 0, -1, 0, 16, (d, x, z) -> d > 14.6 ? LEAVES : d < 4 ? "chiseled_deepslate" : (x * 3 + z * 5 & 7) == 0 ? "moss_block" : GRASS);
        for (int i = 0; i < 10; i++) {
            double a = Math.toRadians(i * 36);
            int x = round(Math.cos(a) * 12), z = round(Math.sin(a) * 12);
            int h = 3 + (i * 7) % 4;
            for (int y = 0; y < h; y++) {
                c.set(x, y, z, y == h - 1 ? "chiseled_deepslate" : "deepslate_tiles");
                c.set(x + (Math.abs(z) > 8 ? 1 : 0), y, z + (Math.abs(z) > 8 ? 0 : 1), y < h - 1 ? "deepslate_tiles" : AIR);
            }
            if (i % 5 == 0) c.set(x, h, z, "soul_lantern");
        }
        for (int[] t : new int[][]{{15, 8}, {-15, 6}, {9, -15}, {-8, -15}}) tree(c, t[0], t[1], 9);
        c.npc(0, 0, 6, "kurapika", "maestro", "", 180);
    }

    /** Pedestales donde salen las rocas de aura. */
    private static void quarry(Canvas c) {
        clear(c, 18, 14);
        disc(c, 0, -1, 0, 18, (d, x, z) -> d > 16.6 ? ROCK : (x * 5 + z * 3 & 7) < 2 ? "cobbled_deepslate" : d < 4 ? "polished_deepslate" : "tuff");
        for (int i = 0; i < QUARRY_ROCKS; i++) {
            int[] p = quarryRock(i);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                c.set(p[0] + dx, -1, p[1] + dz, dx == 0 && dz == 0 ? "chiseled_deepslate" : "polished_deepslate");
            }
        }
        // Grúa y escombros.
        for (int y = 0; y < 9; y++) c.set(14, y, -8, "stripped_dark_oak_log");
        for (int k = 1; k <= 6; k++) c.set(14 - k, 8, -8, "stripped_dark_oak_log[axis=x]");
        for (int y = 5; y < 8; y++) c.set(8, y, -8, "chain");
        c.set(8, 4, -8, STONE);
        for (int[] r : new int[][]{{-14, 6, 3}, {-12, 9, 2}, {-15, 8, 2}, {13, 9, 2}, {15, 6, 3}, {-3, -15, 2}, {1, -16, 3}}) {
            for (int y = 0; y < r[2]; y++) c.set(r[0], y, r[1], y == r[2] - 1 ? ROCK : STONE);
        }
        c.set(-13, 0, 7, CRYSTAL);
        c.npc(0, 0, 14, "biscuit", "maestro", "", 180);
    }

    /** Cancha de balón prisionero. */
    private static void beach(Canvas c) {
        clear(c, 18, 12);
        disc(c, 0, -1, 0, 18, (d, x, z) -> Math.abs(d - BEACH_RING) < 0.6 ? "red_concrete" : d < BEACH_RING ? "smooth_sandstone" : "sand");
        for (int[] p : new int[][]{{-14, -9}, {14, -9}, {-14, 9}, {14, 9}}) {
            for (int y = 0; y < 6; y++) c.set(p[0], y, p[1], "stripped_oak_log");
            c.set(p[0], 6, p[1], LAMP);
        }
        for (int x = -13; x <= 13; x++) {
            if ((x & 1) == 0) c.set(x, 5, -9, "white_wool");
            else c.set(x, 5, -9, "red_wool");
        }
        for (int s = -1; s <= 1; s += 2) for (int z = -5; z <= 5; z++) {
            c.set(s * 15, 0, z, "oak_stairs[facing=" + (s > 0 ? "east" : "west") + "]");
            c.set(s * 16, 0, z, "oak_planks");
            c.set(s * 16, 1, z, "oak_stairs[facing=" + (s > 0 ? "east" : "west") + "]");
        }
        c.npc(0, 0, -13, "razor", "maestro", "", 0);
    }

    private static void swamp(Canvas c) {
        clear(c, 24, 14);
        disc(c, 0, -1, 0, 24, (d, x, z) -> {
            if (d < 3.5) return "polished_deepslate";
            int k = (x * x * 3 + z * z * 5 + x * z * 7) & 15;
            return k < 5 ? "mud" : k < 7 ? "muddy_mangrove_roots" : k < 10 ? "moss_block" : k < 12 ? "clay" : "water";
        });
        disc(c, 0, -2, 0, 24, (d, x, z) -> "mud");
        for (int[] l : SWAMP_LAMPS) {
            c.set(l[0], -1, l[1], "mud_bricks");
            c.set(l[0], 0, l[1], "mud_brick_wall");
            c.set(l[0], 1, l[1], "soul_lantern");
        }
        for (int[] t : new int[][]{{-17, -13}, {18, -10}, {14, 15}, {-20, 9}}) tree(c, t[0], t[1], 7);
        c.npc(0, 0, 0, "morel", "maestro", "", 0);
    }

    /** Plataforma en lo alto, con mangas de viento. */
    private static void wind(Canvas c) {
        clear(c, 18, 16);
        disc(c, 0, -1, 0, 18, (d, x, z) -> Math.abs(d - WIND_RING) < 0.6 ? "gold_block" : d < WIND_RING ? "calcite"
                : d > 16.6 ? "orange_terracotta" : (int) (d / 2) % 2 == 0 ? "terracotta" : "smooth_red_sandstone");
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + 30);
            int x = round(Math.cos(a) * 14), z = round(Math.sin(a) * 14);
            for (int y = 0; y < 10; y++) c.set(x, y, z, y < 2 ? "chiseled_red_sandstone" : "stripped_acacia_log");
            for (int k = 1; k <= 4; k++) c.set(x + k, 9, z, k % 2 == 0 ? "white_wool" : "orange_wool");
            c.set(x, 10, z, "lightning_rod");
        }
        c.npc(0, 0, 9, "gon", "maestro", "", 180);
    }

    // ── Piezas ────────────────────────────────────────────────────────────────

    private interface Floor {
        String at(double distance, int x, int z);
    }

    private static int round(double v) {
        return (int) Math.round(v);
    }

    private static void clear(Canvas c, int radius, int height) {
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            if (Math.hypot(x, z) > radius + 0.5) continue;
            for (int y = 0; y < height; y++) c.set(x, y, z, AIR);
        }
    }

    /** Suelo redondo, con dos bloques de cimiento. */
    private static void disc(Canvas c, int cx, int y, int cz, int radius, Floor floor) {
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            double d = Math.hypot(x, z);
            if (d > radius + 0.5) continue;
            c.set(cx + x, y, cz + z, floor.at(d, x, z));
            c.set(cx + x, y - 1, cz + z, STONE);
            c.set(cx + x, y - 2, cz + z, STONE);
        }
    }

    private static void fountain(Canvas c, int cx, int cz) {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            double d = Math.hypot(x, z);
            if (d > 4.4) continue;
            c.set(cx + x, -1, cz + z, "purpur_block");
            c.set(cx + x, 0, cz + z, d > 3.3 ? "purpur_block" : d < 1 ? "purpur_pillar" : "water");
        }
        for (int y = 1; y <= 4; y++) c.set(cx, y, cz, "purpur_pillar");
        c.set(cx, 5, cz, CRYSTAL);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) c.set(cx + d[0], 5, cz + d[1], LAMP);
    }

    /** Puesto de 5×5 con toldo a rayas. El tendero se pone en el centro. */
    private static void stall(Canvas c, int cx, int cz, String a, String b) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
            if (corner) for (int y = 0; y < 3; y++) c.set(cx + x, y, cz + z, "dark_oak_fence");
            c.set(cx + x, 3, cz + z, (x & 1) == 0 ? a : b);
        }
        for (int z = -1; z <= 1; z++) {
            c.set(cx - Integer.signum(cx) * 2, 0, cz + z, "dark_oak_slab[type=top]");
            c.set(cx + Integer.signum(cx) * 2, 0, cz + z, "barrel[facing=up]");
        }
        c.set(cx, 2, cz + 1, "lantern[hanging=true]");
    }

    /** Casa con tejado a cuatro aguas y puerta en un lado (n, s, e, w). */
    private static void house(Canvas c, int cx, int cz, int hx, int hz, int h, char door, String wall) {
        for (int x = -hx; x <= hx; x++) for (int z = -hz; z <= hz; z++) {
            boolean ex = Math.abs(x) == hx, ez = Math.abs(z) == hz;
            c.set(cx + x, -1, cz + z, "dark_oak_planks");
            for (int y = 0; y < h; y++) {
                boolean corner = ex && ez;
                boolean window = !corner && (ex || ez) && y >= 1 && y <= 2 && (ex ? Math.abs(z) == 2 : Math.abs(x) == 2);
                c.set(cx + x, y, cz + z, !ex && !ez ? AIR : corner ? LOG : window ? "glass_pane" : y == 0 ? STONE : wall);
            }
        }
        for (int k = 0; k <= Math.min(hx, hz) + 1; k++) {
            int rx = hx + 1 - k, rz = hz + 1 - k;
            for (int x = -rx; x <= rx; x++) for (int z = -rz; z <= rz; z++) {
                boolean ex = Math.abs(x) == rx, ez = Math.abs(z) == rz;
                if (!ex && !ez) continue;
                String stair = ex && ez || rx == 0 || rz == 0 ? "purpur_slab"
                        : ez ? "purpur_stairs[facing=" + (z > 0 ? "north" : "south") + "]"
                        : "purpur_stairs[facing=" + (x > 0 ? "west" : "east") + "]";
                c.set(cx + x, h + k, cz + z, stair);
            }
        }
        int dx = door == 'e' ? hx : door == 'w' ? -hx : 0, dz = door == 's' ? hz : door == 'n' ? -hz : 0;
        c.set(cx + dx, 0, cz + dz, AIR);
        c.set(cx + dx, 1, cz + dz, AIR);
        c.set(cx + dx + Integer.signum(dx), 2, cz + dz + Integer.signum(dz), "wall_torch[facing="
                + (door == 'e' ? "east" : door == 'w' ? "west" : door == 's' ? "south" : "north") + "]");
        c.set(cx, h - 1, cz, "lantern[hanging=true]");
        c.set(cx, h, cz, "dark_oak_planks");
        c.set(cx - Integer.signum(dx) * (hx - 1), 0, cz - Integer.signum(dz) * (hz - 1) + 1, "crafting_table");
        c.set(cx - Integer.signum(dx) * (hx - 1), 0, cz - Integer.signum(dz) * (hz - 1) - 1, "bookshelf");
    }

    /** Arco de entrada. {@code alongX}: el arco cruza de este a oeste. */
    private static void gate(Canvas c, int cx, int cz, boolean alongX) {
        for (int s = -4; s <= 4; s++) {
            int x = cx + (alongX ? s : 0), z = cz + (alongX ? 0 : s);
            boolean post = Math.abs(s) >= 3;
            for (int y = 0; y < 6; y++) c.set(x, y, z, post ? (y == 0 ? STONE : "purpur_pillar") : AIR);
            c.set(x, 6, z, "purpur_block");
            if (post) c.set(x, 7, z, Math.abs(s) == 3 ? LAMP : "purpur_slab");
        }
        c.set(cx, 5, cz, "lantern[hanging=true]");
    }

    private static void lampRing(Canvas c, int radius, int n) {
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(i * 360.0 / n + 180.0 / n);
            int x = round(Math.cos(a) * radius), z = round(Math.sin(a) * radius);
            c.set(x, 0, z, STONE);
            c.set(x, 1, z, "purpur_pillar");
            c.set(x, 2, z, "purpur_pillar");
            c.set(x, 3, z, LAMP);
        }
    }

    private static void tree(Canvas c, int cx, int cz, int h) {
        for (int y = 0; y < h; y++) c.set(cx, y, cz, LOG);
        for (int y = h - 3; y <= h + 1; y++) {
            double r = y >= h ? 1.6 : 2.8;
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                if (Math.hypot(x, z) <= r && (x != 0 || z != 0 || y >= h)) c.set(cx + x, y, cz + z, LEAVES);
            }
        }
    }
}
