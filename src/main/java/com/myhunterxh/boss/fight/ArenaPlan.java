package com.myhunterxh.boss.fight;

import com.myhunterxh.boss.BossMode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * La arena de un combate de jefe: su sitio y su decorado. Cada jefe tiene el suyo, y no es solo pintura: los pilares de
 * Illumi cortan sus agujas y los muros paran la carga de Uvogin. Se limpia el hueco entero antes de construir, así que
 * vale cualquier arena vieja.
 */
public final class ArenaPlan {

    public static final int HALF = 15;
    private static final int TOP = 12;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState BARRIER = Blocks.BARRIER.defaultBlockState();

    private final BlockPos center;

    private ArenaPlan(BlockPos center) {
        this.center = center;
    }

    /** Solo el sitio, sin construir nada (pruebas). */
    public static ArenaPlan bare(BlockPos center) { return new ArenaPlan(center); }

    /** Centro del suelo, a la altura de los pies. */
    public Vec3 center() {
        return new Vec3(center.getX() + 0.5, floor(), center.getZ() + 0.5);
    }

    public double floor() {
        return center.getY() + 1.0;
    }

    public boolean contains(Vec3 p) {
        Vec3 c = center();
        double in = HALF - 0.6;
        return Math.abs(p.x - c.x) <= in && Math.abs(p.z - c.z) <= in && p.y > floor() - 1.5 && p.y < floor() + TOP;
    }

    /** El punto más cercano que queda dentro, a {@code margin} bloques del muro. */
    public Vec3 clamp(Vec3 p, double margin) {
        Vec3 c = center();
        double in = HALF - 0.5 - margin;
        return new Vec3(Mth.clamp(p.x, c.x - in, c.x + in), p.y, Mth.clamp(p.z, c.z - in, c.z + in));
    }

    public Vec3 playerSpawn() {
        return center().add(0, 0, 8);
    }

    public Vec3 bossSpawn() {
        return center().add(0, 0, -7);
    }

    /** Si Minecraft ya mueve lo que haya en cualquier punto de la arena, que ocupa varios chunks. */
    public boolean isAwake(ServerLevel level) {
        for (int dx = -HALF; dx <= HALF; dx += HALF) {
            for (int dz = -HALF; dz <= HALF; dz += HALF) {
                if (!level.isPositionEntityTicking(center.offset(dx, 1, dz))) return false;
            }
        }
        return true;
    }

    // ── Construir ─────────────────────────────────────────────────────────────

    public static ArenaPlan build(ServerLevel level, BlockPos center, String boss, BossMode mode) {
        ArenaPlan plan = new ArenaPlan(center);
        ArenaGuard.build(level, center.offset(-HALF, -1, -HALF), center.offset(HALF, TOP, HALF), () -> {
            plan.shell(level, boss, mode);
            plan.props(level, boss);
        });
        return plan;
    }

    private void set(ServerLevel level, int dx, int dy, int dz, BlockState state) {
        BlockPos pos = center.offset(dx, dy, dz);
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private void shell(ServerLevel level, String boss, BossMode mode) {
        int wallTop = wallHeight(boss);
        for (int dx = -HALF; dx <= HALF; dx++) {
            for (int dz = -HALF; dz <= HALF; dz++) {
                boolean border = Math.abs(dx) == HALF || Math.abs(dz) == HALF;
                set(level, dx, -1, dz, BARRIER);
                set(level, dx, 0, dz, floor(boss, dx, dz));
                for (int dy = 1; dy < TOP; dy++) {
                    set(level, dx, dy, dz, !border ? AIR : dy > wallTop ? BARRIER : wall(boss, mode, dx, dy, dz, wallTop));
                }
                set(level, dx, TOP, dz, BARRIER);
            }
        }
    }

    private static int wallHeight(String boss) {
        return switch (boss) {
            case "razor", "hisoka" -> 3;
            case "uvogin", "meruem" -> 6;
            default -> 5;
        };
    }

    private static BlockState wall(String boss, BossMode mode, int dx, int dy, int dz, int top) {
        int along = Math.abs(dx) == HALF ? dz : dx;
        // A máximo poder, el mismo sitio con las juntas de la Pórpora.
        if (mode == BossMode.EMPOWERED && (Math.floorMod(along, 5) == 0 || dy == top)) {
            return dy == top && Math.floorMod(along, 5) == 0 ? Blocks.SEA_LANTERN.defaultBlockState()
                    : Blocks.PURPUR_PILLAR.defaultBlockState();
        }
        Block b = switch (boss) {
            case "illumi" -> dy == 1 || dy == top ? Blocks.DARK_OAK_PLANKS
                    : Math.floorMod(along, 6) == 0 ? Blocks.DARK_OAK_LOG : Math.floorMod(along, 6) == 3 ? Blocks.BOOKSHELF : Blocks.DEEPSLATE_TILES;
            case "hisoka" -> Math.floorMod(along, 4) < 2 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL;
            case "razor" -> dy == top ? Blocks.CUT_SANDSTONE : Blocks.SANDSTONE;
            case "pouf" -> noise(along, dy) < 3 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES;
            case "uvogin" -> dy > 3 + noise(along, 7) % 3 ? Blocks.ORANGE_TERRACOTTA : dy == 2 ? Blocks.TERRACOTTA : Blocks.RED_SANDSTONE;
            case "neferpitou" -> Math.floorMod(along, 5) == 0 ? Blocks.QUARTZ_PILLAR : Blocks.QUARTZ_BRICKS;
            default -> Math.floorMod(along, 6) == 3 && dy < top ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS;
        };
        BlockState s = b.defaultBlockState();
        return s.hasProperty(LeavesBlock.PERSISTENT) ? s.setValue(LeavesBlock.PERSISTENT, true) : s;
    }

    private static BlockState floor(String boss, int dx, int dz) {
        int ring = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
        int far = Math.max(Math.abs(dx), Math.abs(dz));
        Block b = switch (boss) {
            case "illumi" -> Math.abs(dx) <= 2 ? Blocks.PURPLE_WOOL : (dx + dz & 1) == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES;
            case "hisoka" -> ring % 6 < 3 ? Blocks.WHITE_TERRACOTTA : Blocks.BLUE_TERRACOTTA;
            case "razor" -> far == 12 || dz == 0 && far < 12 || ring == 4 ? Blocks.WHITE_CONCRETE : Blocks.SMOOTH_SANDSTONE;
            case "pouf" -> ring % 9 == 8 ? Blocks.DIRT_PATH : noise(dx, dz) < 3 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
            case "uvogin" -> switch (noise(dx, dz)) {
                case 0, 1 -> Blocks.COARSE_DIRT;
                case 2 -> Blocks.GRANITE;
                default -> Blocks.PACKED_MUD;
            };
            case "neferpitou" -> noise(dx, dz) == 0 ? Blocks.CALCITE : (dx + dz) % 6 == 0 ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.SMOOTH_QUARTZ;
            // Tablero: las mismas casillas que usa su Gungi.
            default -> (cell(dx) + cell(dz) & 1) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_BLACKSTONE;
        };
        return b.defaultBlockState();
    }

    /** Casilla del tablero de Meruem a la que pertenece una columna (0-4, de seis bloques). */
    private static int cell(int d) {
        return Math.min(4, (d + HALF) / 6);
    }

    /** Medio lado de una casilla y centro de la casilla {@code i} (0-4), en bloques desde el centro. */
    public static double cellHalf() { return 3.0; }
    public static double cellCenter(int i) { return -12.5 + i * 6.0; }

    private void props(ServerLevel level, String boss) {
        switch (boss) {
            case "illumi" -> {
                for (int sx : new int[]{-8, 7}) {
                    for (int sz : new int[]{-8, 7}) {
                        fill(level, sx, 1, sz, sx + 1, 6, sz + 1, Blocks.DARK_OAK_LOG.defaultBlockState());
                        set(level, sx, 7, sz, Blocks.SOUL_LANTERN.defaultBlockState());
                    }
                }
            }
            case "hisoka", "razor" -> {
                for (int sx : new int[]{-13, 13}) {
                    for (int sz : new int[]{-13, 13}) {
                        fill(level, sx, 1, sz, sx, 3, sz, Blocks.OAK_FENCE.defaultBlockState());
                        set(level, sx, 4, sz, Blocks.LANTERN.defaultBlockState());
                    }
                }
            }
            case "pouf" -> {
                BlockState hedge = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
                fill(level, -10, 1, -5, -7, 2, -5, hedge);
                fill(level, 7, 1, 5, 10, 2, 5, hedge);
                fill(level, -5, 1, 7, -5, 2, 10, hedge);
                fill(level, 5, 1, -10, 5, 2, -7, hedge);
                Block[] flowers = {Blocks.PINK_TULIP, Blocks.ALLIUM, Blocks.WHITE_TULIP, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER};
                for (int dx = -HALF + 1; dx < HALF; dx++) {
                    for (int dz = -HALF + 1; dz < HALF; dz++) {
                        int n = noise(dx * 3, dz * 5);
                        BlockPos above = center.offset(dx, 1, dz);
                        if (n < 2 && level.getBlockState(above).isAir() && !level.getBlockState(above.below()).is(Blocks.DIRT_PATH)) {
                            set(level, dx, 1, dz, flowers[Math.floorMod(dx * 7 + dz * 13, flowers.length)].defaultBlockState());
                        }
                    }
                }
            }
            case "uvogin" -> {
                boulder(level, -9, -7);
                boulder(level, 8, -9);
                boulder(level, 9, 8);
                boulder(level, -8, 9);
            }
            case "neferpitou" -> {
                int[][] columns = {{-9, -9, 5}, {9, -9, 2}, {-10, 0, 3}, {10, 1, 5}, {-9, 9, 2}, {9, 9, 4}};
                BlockState pillar = Blocks.QUARTZ_PILLAR.defaultBlockState();
                for (int[] c : columns) fill(level, c[0], 1, c[1], c[0], c[2], c[1], pillar);
                // Una caída en el suelo.
                BlockState lying = pillar.setValue(RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.X);
                fill(level, 5, 1, -11, 8, 1, -11, lying);
            }
            default -> {
                fill(level, -2, 1, -13, 2, 1, -13, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
                fill(level, -1, 1, -14, 1, 2, -14, Blocks.GOLD_BLOCK.defaultBlockState());
                for (int sx : new int[]{-13, 13}) {
                    for (int sz : new int[]{-13, 0, 13}) {
                        set(level, sx, 1, sz, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
                        set(level, sx, 2, sz, Blocks.SHROOMLIGHT.defaultBlockState());
                    }
                }
            }
        }
    }

    private void boulder(ServerLevel level, int x, int z) {
        BlockState rock = Blocks.RED_SANDSTONE.defaultBlockState();
        fill(level, x - 1, 1, z - 1, x + 1, 2, z + 1, rock);
        fill(level, x, 3, z, x, 3, z, Blocks.TERRACOTTA.defaultBlockState());
        set(level, x - 1, 2, z - 1, AIR);
        set(level, x + 1, 2, z + 1, AIR);
    }

    private void fill(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) set(level, x, y, z, state);
    }

    /** Un número de 0 a 9 que siempre es el mismo para la misma casilla. */
    private static int noise(int a, int b) {
        int h = a * 374_761_393 + b * 668_265_263;
        h = (h ^ h >>> 13) * 1_274_126_177;
        return Math.floorMod(h ^ h >>> 16, 10);
    }
}
