package com.myhunterxh.company;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

/** Dónde se puede levantar un edificio. Lo miran el cliente, para pintar el contorno, y el servidor, para aceptarlo. */
public final class Plots {

    /** Lo que puede variar el suelo bajo una huella, y el hueco que se deja entre edificios. */
    private static final int STEEP = 4, GAP = 2;

    private Plots() {}

    /** La esquina de la huella centrada en ese bloque de suelo. */
    public static BlockPos corner(BuildingKind kind, Rotation turn, BlockPos ground) {
        return ground.offset(-Building.sizeX(kind, turn) / 2, 0, -Building.sizeZ(kind, turn) / 2);
    }

    /** Por qué no cabe ahí, o null. */
    public static Component problem(Level level, Clan clan, BuildingKind kind, Rotation turn, BlockPos origin) {
        if (clan.banner == null) return Clan.tr("plot.far", Clan.RADIUS);
        int w = Building.sizeX(kind, turn), d = Building.sizeZ(kind, turn);
        for (int x = 0; x < w; x += w - 1) for (int z = 0; z < d; z += d - 1) {
            double dx = origin.getX() + x - clan.banner.getX(), dz = origin.getZ() + z - clan.banner.getZ();
            if (dx * dx + dz * dz > Clan.RADIUS * Clan.RADIUS) return Clan.tr("plot.far", Clan.RADIUS);
        }
        if (Math.abs(origin.getY() - clan.banner.getY()) > 24) return Clan.tr("plot.far", Clan.RADIUS);
        if (within(clan.banner, origin, w, d, GAP)) return Clan.tr("plot.banner");
        for (Building b : clan.buildings) {
            if (origin.getX() < b.origin.getX() + b.sizeX() + GAP && b.origin.getX() < origin.getX() + w + GAP
                    && origin.getZ() < b.origin.getZ() + b.sizeZ() + GAP && b.origin.getZ() < origin.getZ() + d + GAP) return Clan.tr("plot.busy", b.kind.label());
        }
        int wet = 0, top = Plans.height(kind);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            int floor = Integer.MIN_VALUE;
            for (int y = top - 1; y >= -STEEP; y--) {
                BlockState s = level.getBlockState(at.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z));
                if (!s.isAir() && !isWild(s) && !(y < 0 && s.is(net.minecraft.world.level.block.Blocks.BEDROCK))) return Clan.tr("plot.built", s.getBlock().getName());
                if (y == 0 && !s.getFluidState().isEmpty()) wet++;
                if (floor == Integer.MIN_VALUE && !s.canBeReplaced() && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS)) floor = y;
            }
            if (floor == Integer.MIN_VALUE || floor > STEEP) return Clan.tr("plot.steep");
        }
        return wet * 4 > w * d ? Clan.tr("plot.water") : null;
    }

    private static boolean within(BlockPos p, BlockPos origin, int w, int d, int gap) {
        return p.getX() >= origin.getX() - gap && p.getX() < origin.getX() + w + gap && p.getZ() >= origin.getZ() - gap && p.getZ() < origin.getZ() + d + gap;
    }

    /** ¿Lo ha puesto la naturaleza? Lo demás es de alguien y no se tira. */
    static boolean isWild(BlockState s) {
        Block b = s.getBlock();
        return s.canBeReplaced() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD)
                || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE)
                || s.is(Tags.Blocks.GRAVELS) || s.is(Tags.Blocks.ORES) || s.is(Tags.Blocks.SANDSTONE_BLOCKS) || b instanceof net.minecraft.world.level.block.BushBlock
                || b instanceof net.minecraft.world.level.block.GrowingPlantBlock || s.is(net.minecraft.world.level.block.Blocks.CLAY) || s.is(net.minecraft.world.level.block.Blocks.SUGAR_CANE)
                || s.is(net.minecraft.world.level.block.Blocks.CACTUS) || s.is(net.minecraft.world.level.block.Blocks.BAMBOO) || s.is(net.minecraft.world.level.block.Blocks.PUMPKIN)
                || s.is(net.minecraft.world.level.block.Blocks.MELON) || s.is(net.minecraft.world.level.block.Blocks.BROWN_MUSHROOM_BLOCK)
                || s.is(net.minecraft.world.level.block.Blocks.RED_MUSHROOM_BLOCK) || s.is(net.minecraft.world.level.block.Blocks.MUSHROOM_STEM);
    }
}
