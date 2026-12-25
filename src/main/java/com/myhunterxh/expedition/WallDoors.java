package com.myhunterxh.expedition;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.GatePlan;
import com.myhunterxh.dimension.continent.Realm;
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

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Las tres puertas de la Segunda Muralla: se apartan, columna a columna desde la junta, ante quien ya ha contestado a la suya
 * ({@link WallCall}), y se cierran cuando se va. Lo abiertas que están se lee del mundo, como en {@link GateDoors}.
 */
public final class WallDoors {

    private static final int OPEN_AT = 44, CLOSE_AT = 72, INSIDE = 7;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    /** Altura de la fila en la que se mira cuánto hay abierto. */
    private static final int PROBE = 12;

    /** Los bloques de cada puerta, por lo lejos que quedan de la junta. */
    private static final Map<Realm, List<List<GatePlan.Leaf>>> LEAVES = new EnumMap<>(Realm.class);

    private WallDoors() {}

    private static List<List<GatePlan.Leaf>> leaves(Realm realm) {
        return LEAVES.computeIfAbsent(realm, r -> {
            List<List<GatePlan.Leaf>> columns = new ArrayList<>();
            for (int i = 0; i <= GatePlan.SEALED_HALF; i++) columns.add(new ArrayList<>());
            for (GatePlan.Leaf leaf : GatePlan.sealedLeaves(Districts.door(r))) columns.get(leaf.side()).add(leaf);
            return columns;
        });
    }

    /** Cada dos ticks. */
    static void tick(ServerLevel level) {
        for (Realm realm : Realm.outer()) tick(level, realm, Districts.door(realm));
    }

    private static void tick(ServerLevel level, Realm realm, ContinentSite door) {
        boolean open = false, busy = false, near = false;
        for (ServerPlayer p : level.players()) {
            double d = door.distance(p.getX(), p.getZ());
            if (d > CLOSE_AT + 60) continue;
            near = true;
            ExpeditionState state = NenCapabilityProvider.get(p).expedition();
            boolean may = !p.isSpectator() && (state.hasDoor(realm) || state.isGuest());
            busy |= may && d <= CLOSE_AT || d <= INSIDE;
            open |= may && d <= OPEN_AT;
        }
        if (!near || !open && (busy || level.getGameTime() % 40 != 0) || !isLoaded(level, door)) return;
        int now = openColumns(level, realm);
        if (open && now <= GatePlan.SEALED_HALF) {
            if (now == 0) level.playSound(null, door.x, door.floor + 12, door.z, ModSounds.vanilla("block.end_portal.spawn"), SoundSource.BLOCKS, 6.0F, 0.6F);
            column(level, realm, door, now, true);
            if (now % 3 == 0) level.playSound(null, door.x, door.floor + 4, door.z, ModSounds.vanilla("block.piston.extend"), SoundSource.BLOCKS, 5.0F, 0.35F);
        } else if (!open && now > 0) {
            for (int side = now - 1; side >= 0; side--) column(level, realm, door, side, false);
        }
    }

    private static boolean isLoaded(ServerLevel level, ContinentSite door) {
        for (int x = -20; x <= 20; x += 10) for (int z = -20; z <= 20; z += 10) if (!level.isLoaded(new BlockPos(door.x + x, 64, door.z + z))) return false;
        return true;
    }

    /** Cuántas columnas hay apartadas a cada lado de la junta. */
    public static int openColumns(ServerLevel level, Realm realm) {
        ContinentSite door = Districts.door(realm);
        int side = 0;
        while (side <= GatePlan.SEALED_HALF && leaves(realm).get(side).stream().filter(l -> l.y() == PROBE)
                .allMatch(l -> level.getBlockState(new BlockPos(door.x + l.x(), door.floor + l.y(), door.z + l.z())).isAir())) side++;
        return side;
    }

    private static void column(ServerLevel level, Realm realm, ContinentSite door, int side, boolean open) {
        for (GatePlan.Leaf leaf : leaves(realm).get(side)) {
            BlockState state = open ? Blocks.AIR.defaultBlockState() : IslandSitePiece.state(leaf.block());
            level.setBlock(new BlockPos(door.x + leaf.x(), door.floor + leaf.y(), door.z + leaf.z()), state, QUIET);
        }
        if (!open) return;
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, IslandSitePiece.state(leaves(realm).get(side).getFirst().block()));
        for (GatePlan.Leaf leaf : leaves(realm).get(side)) {
            if (leaf.y() % 6 == 0) level.sendParticles(dust, door.x + leaf.x() + 0.5, door.floor + leaf.y(), door.z + leaf.z() + 0.5, 4, 0.3, 1.5, 0.3, 0.05);
        }
    }
}
