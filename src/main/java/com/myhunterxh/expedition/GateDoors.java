package com.myhunterxh.expedition;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.GatePlan;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Las hojas de las Puertas del Confín: se apartan, columna a columna desde la junta, cuando se acerca quien tiene permiso del Primero, y se
 * cierran cuando ya no queda nadie. Lo abiertas que están se lee del mundo, así que aguantan un reinicio.
 */
public final class GateDoors {

    private static final int OPEN_AT = 70, CLOSE_AT = 110;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final ContinentSite GATE = ContinentSite.GATE;
    /** Columnas que se mueven: las dos de fuera son del marco. */
    public static final int LEAF = GatePlan.HALF - 2;

    private GateDoors() {}

    /** ¿Puede pasar? */
    static boolean opensFor(ServerPlayer p) {
        ExpeditionState state = NenCapabilityProvider.get(p).expedition();
        return state.isOpen() || state.isGuest();
    }

    /** Cada dos ticks. */
    static void tick(ServerLevel level) {
        boolean open = false, busy = false;
        for (ServerPlayer p : level.players()) {
            double d = GATE.distance(p.getX(), p.getZ());
            boolean may = !p.isSpectator() && opensFor(p);
            // Entre las hojas no se cierran nunca: nadie se queda emparedado.
            busy |= may && d <= CLOSE_AT || Math.abs(p.getX() - GATE.x) <= GatePlan.HALF + 2 && Math.abs(p.getZ() - GATE.z) <= 8;
            open |= may && d <= OPEN_AT;
        }
        if (!open && (busy || level.getGameTime() % 40 != 0) || !isLoaded(level)) return;
        int now = openColumns(level);
        if (open && now <= LEAF) {
            if (now == 0) announce(level, "block.end_portal.spawn");
            column(level, now, true);
            shake(level, now);
        } else if (!open && now > 0) {
            for (int x = now - 1; x >= 0; x--) column(level, x, false);
        }
    }

    private static boolean isLoaded(ServerLevel level) {
        return level.isLoaded(new BlockPos(GATE.x - GatePlan.HALF, 64, GATE.z)) && level.isLoaded(new BlockPos(GATE.x + GatePlan.HALF, 64, GATE.z))
                && level.isLoaded(new BlockPos(GATE.x, 64, GATE.z)) && level.isLoaded(new BlockPos(GATE.x, 64, GATE.z - GatePlan.THICK))
                && level.isLoaded(new BlockPos(GATE.x - GatePlan.HALF, 64, GATE.z - GatePlan.THICK)) && level.isLoaded(new BlockPos(GATE.x + GatePlan.HALF, 64, GATE.z - GatePlan.THICK));
    }

    /** Cuántas columnas hay apartadas a cada lado de la junta. */
    public static int openColumns(ServerLevel level) {
        int x = 0;
        while (x <= LEAF && level.getBlockState(new BlockPos(GATE.x + x, GATE.floor + 20, GATE.z)).isAir()) x++;
        return x;
    }

    private static void column(ServerLevel level, int x, boolean open) {
        for (int side = x == 0 ? 1 : -1; side <= 1; side += 2) {
            for (int y = GatePlan.BOTTOM + 2; y < GatePlan.TOP - 1; y++) {
                BlockState state = !open ? IslandSitePiece.state(GatePlan.door(x * side, y)) : y < 0 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
                for (int z = -GatePlan.THICK; z <= GatePlan.THICK; z++) level.setBlock(new BlockPos(GATE.x + x * side, GATE.floor + y, GATE.z + z), state, QUIET);
            }
        }
    }

    private static void announce(ServerLevel level, String sound) {
        level.playSound(null, GATE.x, GATE.floor + 20, GATE.z, ModSounds.vanilla(sound), SoundSource.BLOCKS, 8.0F, 0.5F);
    }

    private static void shake(ServerLevel level, int x) {
        if (x % 3 == 0) level.playSound(null, GATE.x, GATE.floor + 4, GATE.z, ModSounds.vanilla("block.piston.extend"), SoundSource.BLOCKS, 6.0F, 0.3F);
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, IslandSitePiece.state(GatePlan.door(x, 30)));
        for (int side = -1; side <= 1; side += 2) level.sendParticles(dust, GATE.x + x * side + 0.5, GATE.floor + 8, GATE.z + 0.5, 30, 0.4, 14, 0.8, 0.1);
    }
}
