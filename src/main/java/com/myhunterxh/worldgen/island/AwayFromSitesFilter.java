package com.myhunterxh.worldgen.island;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.myhunterxh.common.registry.ModWorldgen;
import com.myhunterxh.dimension.island.IslandSite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Deja libres los lugares de la isla: que no crezca un árbol en medio de la plaza. */
public class AwayFromSitesFilter extends PlacementFilter {

    public static final MapCodec<AwayFromSitesFilter> CODEC =
            Codec.INT.fieldOf("margin").xmap(AwayFromSitesFilter::new, filter -> filter.margin);

    private final int margin;

    public AwayFromSitesFilter(int margin) {
        this.margin = margin;
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        return IslandSite.near(pos.getX(), pos.getZ(), margin) == null;
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModWorldgen.AWAY_FROM_SITES.get();
    }
}
