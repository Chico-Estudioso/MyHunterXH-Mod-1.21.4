package com.myhunterxh.company;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;

/**
 * El plano de un nivel de un edificio: qué bloque va en cada hueco, dónde se trabaja y dónde se duerme. La puerta mira al norte (z = 0) y
 * la capa 0 es el suelo que se pisa. Un hueco sin bloque por encima del suelo se despeja; en el suelo, se deja como está.
 */
public final class Plan {

    /** Un sitio donde ponerse, y hacia dónde se mira. */
    public record Spot(int x, int y, int z, Direction face) {}

    public final int width, height, depth;
    private final BlockState[] cells;
    /** Los puestos de trabajo, en orden, y los sitios donde se pasa la noche. */
    public final List<Spot> stations = new ArrayList<>(), rests = new ArrayList<>();
    /** De dónde cuelga el estandarte del clan, y hacia dónde mira. No son bloques del plano: los pone {@link Works#hang} al final. */
    public final List<Spot> flags = new ArrayList<>();
    /** El bloque sin el que no se puede trabajar. */
    public int coreX, coreY, coreZ;

    Plan(int width, int height, int depth) {
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.cells = new BlockState[width * height * depth];
    }

    public BlockState get(int x, int y, int z) {
        return x < 0 || y < 0 || z < 0 || x >= width || y >= height || z >= depth ? null : cells[(y * depth + z) * width + x];
    }

    public BlockState core() { return get(coreX, coreY, coreZ); }

    // ── Dibujar ───────────────────────────────────────────────────────────────

    Plan set(int x, int y, int z, BlockState s) {
        if (x >= 0 && y >= 0 && z >= 0 && x < width && y < height && z < depth) cells[(y * depth + z) * width + x] = s;
        return this;
    }

    Plan set(int x, int y, int z, Block b) { return set(x, y, z, b.defaultBlockState()); }

    Plan fill(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) set(x, y, z, b);
        return this;
    }

    Plan core(int x, int y, int z, Block b) {
        coreX = x;
        coreY = y;
        coreZ = z;
        return set(x, y, z, b);
    }

    Plan station(int x, int y, int z, Direction face) {
        stations.add(new Spot(x, y, z, face));
        return this;
    }

    Plan flag(int x, int y, int z, Direction face) {
        flags.add(new Spot(x, y, z, face));
        return this;
    }

    Plan lamp(int x, int y, int z) { return set(x, y, z, Blocks.LANTERN); }
    Plan hang(int x, int y, int z) { return set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)); }

    /** Cama con la almohada hacia {@code face}, y a su lado donde sentarse. */
    Plan bed(int x, int y, int z, Direction face, Block bed, int restX, int restZ) {
        BlockState s = bed.defaultBlockState().setValue(BedBlock.FACING, face);
        set(x, y, z, s.setValue(BedBlock.PART, BedPart.FOOT));
        set(x + face.getStepX(), y, z + face.getStepZ(), s.setValue(BedBlock.PART, BedPart.HEAD));
        rests.add(new Spot(restX, y, restZ, face.getOpposite()));
        return this;
    }

    /** Sala: suelo, postes en las esquinas y cada cuatro, zócalo de madera, paredes claras con ventanas y techo. */
    Plan hall(int x0, int z0, int x1, int z1, int y, int high) {
        fill(x0, y, z0, x1, y, z1, Blocks.SPRUCE_PLANKS);
        fill(x0, y + high + 1, z0, x1, y + high + 1, z1, Blocks.SPRUCE_PLANKS);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean sideX = x == x0 || x == x1, sideZ = z == z0 || z == z1;
            if (!sideX && !sideZ) continue;
            int along = sideX && sideZ ? 0 : sideX ? Math.min(z - z0, z1 - z) : Math.min(x - x0, x1 - x);
            for (int h = 1; h <= high; h++) {
                set(x, y + h, z, along % 4 == 0 ? Blocks.STRIPPED_DARK_OAK_LOG : h == 1 ? Blocks.DARK_OAK_PLANKS
                        : h == high || along % 4 != 2 ? Blocks.WHITE_TERRACOTTA : Blocks.WHITE_STAINED_GLASS_PANE);
            }
        }
        return this;
    }

    /** Hueco de puerta en la pared {@code z}, de dos de alto. */
    Plan door(int x0, int x1, int y, int z) { return fill(x0, y + 1, z, x1, y + 2, z, Blocks.AIR); }

    /** Tejado a cuatro aguas: anillos de escalones cada vez más pequeños. */
    Plan hip(int x0, int z0, int x1, int z1, int y) {
        Block stairs = Blocks.DEEPSLATE_TILE_STAIRS;
        for (; x0 <= x1 && z0 <= z1; x0++, z0++, x1--, z1--, y++) {
            if (x0 == x1 || z0 == z1) {
                for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) set(x, y, z, Blocks.DEEPSLATE_TILE_SLAB);
                return this;
            }
            fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, Blocks.AIR);
            for (int x = x0; x <= x1; x++) {
                set(x, y, z0, stair(stairs, Direction.SOUTH));
                set(x, y, z1, stair(stairs, Direction.NORTH));
            }
            for (int z = z0 + 1; z < z1; z++) {
                set(x0, y, z, stair(stairs, Direction.EAST));
                set(x1, y, z, stair(stairs, Direction.WEST));
            }
        }
        return this;
    }

    /** Escalón que sube hacia {@code up}. */
    static BlockState stair(Block stairs, Direction up) { return stairs.defaultBlockState().setValue(StairBlock.FACING, up); }

    static BlockState topSlab(Block slab) { return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP); }
}
