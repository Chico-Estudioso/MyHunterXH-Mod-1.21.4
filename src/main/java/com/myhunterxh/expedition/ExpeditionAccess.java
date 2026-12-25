package com.myhunterxh.expedition;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.story.StoryEncounters;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.island.IslandShape;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Hasta dónde se puede llegar fuera de la isla de Pórpora. */
public final class ExpeditionAccess {

    /** Quien ha venido con {@code /hxh continente}: pasa por todas partes hasta que se desconecte. */
    private static final Set<UUID> VISITORS = new HashSet<>();

    private ExpeditionAccess() {}

    /** Por qué no puede estar donde está, o null si puede. */
    public static Component refusal(ServerPlayer p) {
        double far = Math.hypot(p.getX() - IslandShape.CENTER_X, p.getZ() - IslandShape.CENTER_Z);
        if (far > ContinentShape.LIMIT) return Component.translatable("expedition.myhunterxh.edge");
        if (VISITORS.contains(p.getUUID())) return null;
        return Component.translatable("expedition.myhunterxh.sea_closed");
    }

    /** Lleva a un lugar del Continente con todo abierto. Para probar. False si está en medio de un combate, que lo devolvería. */
    public static boolean visit(ServerPlayer p, ContinentSite site) {
        if (BossArena.isInFight(p.getUUID()) || StoryEncounters.isFighting(p)) return false;
        if (!Porpora.isInside(p) && !Porpora.enter(p)) return false;
        VISITORS.add(p.getUUID());
        travel(p, site);
        return true;
    }

    /** Deja al jugador junto a un lugar, en el suelo. */
    public static void travel(ServerPlayer p, ContinentSite site) {
        ServerLevel level = p.server.getLevel(Porpora.DIM);
        if (level == null) return;
        int[] spot = arrival(site);
        int x = site.x + spot[0], z = site.z + spot[1];
        // Lejos de todo aún no hay terreno, y su altura saldría del fondo del mundo: se aparecía enterrado.
        level.getChunk(x >> 4, z >> 4);
        // En lo construido se conoce el suelo; en el resto manda el terreno.
        boolean built = site.kind == ContinentSite.Kind.LAIR || site.kind == ContinentSite.Kind.SEAL || site.kind == ContinentSite.Kind.CAMP;
        int y = built ? site.floor : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, y, z);
        for (int i = 0; i < 12 && (level.getBlockState(at).blocksMotion() || level.getBlockState(at.above()).blocksMotion()); i++) at.move(0, 1, 0);
        p.stopRiding();
        p.teleportTo(level, x + 0.5, at.getY(), z + 0.5, Set.<Relative>of(), 180.0F, 0.0F, true);
        p.resetFallDistance();
    }

    /** Dónde se aparece en cada clase de lugar, contado desde su centro. */
    static int[] arrival(ContinentSite site) {
        return switch (site.kind) {
            case GATE -> new int[]{0, -60};
            case CAMP -> new int[]{0, 8};
            case BEACON -> new int[]{0, 10};
            case SEAL -> new int[]{0, 6};
            case LAIR -> new int[]{0, 10};
            case WONDER -> new int[]{0, site.realm == Realm.MAR_COLGANTE ? 0 : 70};
            case SEALED_GATE -> {
                double dx = IslandShape.CENTER_X - site.x, dz = IslandShape.CENTER_Z - site.z, d = Math.hypot(dx, dz);
                yield new int[]{(int) (dx / d * 40), (int) (dz / d * 40)};
            }
        };
    }

    public static void forget(ServerPlayer p) { VISITORS.remove(p.getUUID()); }

    public static void forgetAll() { VISITORS.clear(); }
}
