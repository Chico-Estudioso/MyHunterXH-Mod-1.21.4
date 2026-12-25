package com.myhunterxh.expedition;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/** Hasta dónde se puede llegar fuera de la isla de Pórpora. */
public final class ExpeditionAccess {

    /** Las hojas de las Puertas están a esta distancia del centro, menos lo que hay que dejar para tocarlas. */
    private static final int THRESHOLD = ContinentShape.GATE - 4;

    private ExpeditionAccess() {}

    /** Por qué no puede estar donde está, o null si puede. */
    public static Component refusal(ServerPlayer p) { return refusal(p, p.getX(), p.getZ()); }

    /** Por qué no podría estar en ese punto, o null si podría. */
    public static Component refusal(ServerPlayer p, double x, double z) {
        double far = Math.hypot(x - IslandShape.CENTER_X, z - IslandShape.CENTER_Z);
        if (far > ContinentShape.LIMIT) return Component.translatable("expedition.myhunterxh.edge");
        INenCapability cap = NenCapabilityProvider.get(p);
        ExpeditionState state = cap.expedition();
        if (state.isGuest()) return null;
        if (!Districts.isActThree(cap)) return Component.translatable("expedition.myhunterxh.sea_closed");
        Realm realm = ContinentShape.realmAt(x, z);
        if (!realm.isContinent() || realm == Realm.CONFIN && far < THRESHOLD) return null;
        if (!state.isOpen()) return Component.translatable("expedition.myhunterxh.gates_closed");
        if (realm == Realm.CONFIN || realm == Realm.MURALLA || Districts.isReached(state, realm)) return null;
        if (realm.belt == Realm.Belt.OUTER) return Component.translatable(Districts.isActFour(cap) ? "expedition.myhunterxh.wall_shut" : "expedition.myhunterxh.wall_silent");
        Realm now = Districts.current(state);
        return Component.translatable("expedition.myhunterxh.district_locked", Component.translatable(realm.key()),
                Component.translatable((now == null ? Realm.UMBRAL : now).key()));
    }

    /** Lleva a un lugar del Continente con todo abierto. Para probar. False si está en medio de un combate, que lo devolvería. */
    public static boolean visit(ServerPlayer p, ContinentSite site) {
        if (BossArena.isInFight(p.getUUID()) || StoryEncounters.isFighting(p)) return false;
        if (!Porpora.isInside(p) && !Porpora.enter(p)) return false;
        NenCapabilityProvider.get(p).expedition().setGuest(true);
        travel(p, site);
        return true;
    }

    /** El faro en el que se refugia quien muere o se cae en el Continente, o null si estaba en la isla o no ha encendido ninguno. */
    public static ContinentSite shelter(ServerPlayer p) {
        if (IslandShape.isNear(p.getX(), p.getZ()) || !ContinentShape.inWorld(p.getX(), p.getZ())) return null;
        ContinentSite last = NenCapabilityProvider.get(p).expedition().lastBeacon();
        return last == null || refusal(p, last.x, last.z) != null ? null : last;
    }

    /** Deja al jugador junto a un lugar, en el suelo. */
    public static void travel(ServerPlayer p, ContinentSite site) {
        ServerLevel level = p.server.getLevel(Porpora.DIM);
        if (level == null) return;
        Vec3 at = spot(level, site);
        p.stopRiding();
        p.teleportTo(level, at.x, at.y, at.z, Set.<Relative>of(), 180.0F, 0.0F, true);
        p.resetFallDistance();
    }

    /** Un sitio despejado, en el suelo, junto a un lugar. */
    public static Vec3 spot(ServerLevel level, ContinentSite site) {
        int[] spot = arrival(site);
        int x = site.x + spot[0], z = site.z + spot[1];
        // Lejos de todo aún no hay terreno, y su altura saldría del fondo del mundo: se aparecía enterrado.
        level.getChunk(x >> 4, z >> 4);
        // En lo construido se conoce el suelo; en el resto manda el terreno.
        boolean built = site.kind == ContinentSite.Kind.LAIR || site.kind == ContinentSite.Kind.SEAL || site.kind == ContinentSite.Kind.CAMP
                || site.kind == ContinentSite.Kind.BONFIRE || site.kind == ContinentSite.Kind.MEMORY;
        int y = built ? site.floor : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, y, z);
        for (int i = 0; i < 12 && (level.getBlockState(at).blocksMotion() || level.getBlockState(at.above()).blocksMotion()); i++) at.move(0, 1, 0);
        return new Vec3(x + 0.5, at.getY(), z + 0.5);
    }

    /** Dónde se aparece en cada clase de lugar, contado desde su centro. */
    static int[] arrival(ContinentSite site) {
        return switch (site.kind) {
            case GATE -> new int[]{0, -60};
            case CAMP -> new int[]{0, 8};
            case BEACON, BONFIRE -> new int[]{0, 10};
            case SEAL, MEMORY -> new int[]{0, 6};
            case LAIR -> new int[]{0, 10};
            case WONDER -> new int[]{0, site.realm == Realm.MAR_COLGANTE ? 0 : 70};
            case SEALED_GATE -> {
                double dx = IslandShape.CENTER_X - site.x, dz = IslandShape.CENTER_Z - site.z, d = Math.hypot(dx, dz);
                yield new int[]{(int) (dx / d * 40), (int) (dz / d * 40)};
            }
        };
    }

    /** Deja de ser visitante al salir de la isla, morir o desconectarse. */
    public static void forget(ServerPlayer p) { NenCapabilityProvider.get(p).expedition().setGuest(false); }
}
