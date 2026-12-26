package com.myhunterxh.client.dev;

import com.mojang.datafixers.util.Pair;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.dimension.Landing;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.squad.Garrison;
import com.myhunterxh.squad.Ground;
import com.myhunterxh.squad.Grounds;
import com.myhunterxh.squad.Layout;
import com.myhunterxh.worldgen.SitePiece;
import com.myhunterxh.worldgen.site.BridgePlan;
import com.myhunterxh.worldgen.site.Site;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Los edificios del mundo en un mundo normal, con sus montes y sus árboles: busca cada {@link Site}, va hasta él y le hace una foto por fuera
 * y, si se puede entrar, otra por dentro. Parte {@code edificios} de {@link ClientCheck}. Deja una línea {@code EDIFICIO} por cada uno.
 */
final class SiteCheck {

    /** A cuántos trozos de terreno se busca, y desde dónde. */
    private static final int SEARCH = 100;

    private static volatile SitePiece found;
    /** El que lo guarda, si lo guarda alguien. */
    private static volatile Ground ground;
    private static volatile boolean lost;

    private SiteCheck() {}

    static void plan(Minecraft mc) {
        ClientCheck.then(20, () -> {
            ClientCheck.see(mc, 7);
            ClientCheck.server(p -> {
                p.server.setDifficulty(Difficulty.NORMAL, true); // en pacífico, media casa se queda vacía
                p.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, p.server);
                p.server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, p.server);
                p.setGameMode(GameType.SPECTATOR);
            });
        });
        for (Site site : Site.values()) if (!site.isPart()) visit(mc, site);
    }

    private static void visit(Minecraft mc, Site site) {
        ClientCheck.then(1, () -> {
            found = null;
            lost = false;
            ClientCheck.server(p -> go(p, site));
        });
        ClientCheck.when(() -> lost || found != null && here(mc) && ClientCheck.isGroundLoaded(mc), ClientCheck.SITE_WAIT, () -> {
            if (found == null) {
                if (!lost) ClientCheck.error("No se encuentra " + site.id);
                return;
            }
            if (!here(mc) || !ClientCheck.isGroundLoaded(mc)) ClientCheck.error("No llega el terreno de " + site.id);
            ClientCheck.standIn(mc);
            if (site.buried) aim(mc, new Vec3(0, 1.5, 5), new Vec3(0, 0.5, -4));
            else outside(mc, site);
        });
        ClientCheck.when(ClientCheck.drawn(mc), ClientCheck.DRAW_WAIT, () -> {
            if (found == null) return;
            ClientCheck.photo(mc, "edificio-" + site.id);
            ClientCheck.server(p -> people(p, site));
        });
        if (site == Site.BRIDGE || site == Site.FORTRESS || site == Site.BARRACKS || site == Site.BEAST_FOREST) inside(mc, site);
        if (site.hall == null) return;
        ClientCheck.then(1, () -> {
            if (found == null) return;
            int[] h = site.hall;
            double x = (h[0] + h[3]) / 2.0, y = h[1] + 1;
            aim(mc, new Vec3(h[0] + 2, y + 4.5, h[2] + 2), new Vec3(x + 2, y + 0.5, (h[2] + h[5]) / 2.0 + 2));
        });
        ClientCheck.when(ClientCheck.drawn(mc), ClientCheck.DRAW_WAIT, () -> { if (found != null) ClientCheck.photo(mc, "edificio-" + site.id + "-sala"); });
    }

    private static boolean here(Minecraft mc) { return mc.player.blockPosition().closerThan(found.at(0, 0, 0), 64); }

    /** Busca el más cercano desde donde esté y se va con él. */
    private static void go(ServerPlayer p, Site site) {
        ServerLevel level = p.server.getLevel(site.id.startsWith("porpora") ? Porpora.DIM : Level.OVERWORLD);
        Holder<Structure> structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, MyHunterXH.id(site.id)));
        BlockPos from = level == p.level() ? p.blockPosition() : BlockPos.ZERO;
        long start = Util.getMillis();
        Pair<BlockPos, Holder<Structure>> near = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), from, SEARCH, false);
        long took = Util.getMillis() - start;
        if (near == null) {
            ClientCheck.error("No hay ningún " + site.id + " a " + SEARCH + " trozos (" + took + " ms)");
            lost = true;
            return;
        }
        BlockPos at = near.getFirst();
        StructureStart built = level.getChunk(at.getX() >> 4, at.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure.value());
        if (built == null || built.getPieces().isEmpty() || !(built.getPieces().getFirst() instanceof SitePiece piece)) {
            ClientCheck.error("Donde dice que está " + site.id + " no hay nada");
            lost = true;
            return;
        }
        // Con la cabeza dentro de un bloque la foto sale negra: en el puente, encima del paso.
        BlockPos center = piece.at(0, site.buried ? 1 : piece.half() > 0 ? BridgePlan.crest(piece.half()) + 2 : 2, 0);
        MyHunterXH.LOGGER.info("EDIFICIO {}: en {}, a {} bloques, {} ms en encontrarlo", site.id, center.toShortString(), (int) Math.sqrt(from.distSqr(center.atY(from.getY()))), took);
        Landing.to(p, level, center.getX() + 0.5, center.getY(), center.getZ() + 0.5, 0.0F, 0.0F);
        ground = null;
        Layout layout = Grounds.layout(built);
        if (layout != null) {
            NenCapabilityProvider.get(p).setExamCompleted(true);
            p.setGameMode(GameType.CREATIVE); // de espectador no hay nadie que se acerque
            ground = Grounds.open(level, layout, null, p);
        }
        found = piece;
    }

    /** De los sitios grandes, otra desde dentro, que es donde se pelea. */
    private static void inside(Minecraft mc, Site site) {
        ClientCheck.then(1, () -> {
            if (found == null) return;
            switch (site) {
                case BRIDGE -> aim(mc, new Vec3(0, 7, -found.half() - 20), new Vec3(0, 2, 0));
                case FORTRESS -> aim(mc, new Vec3(-20, 14, -20), new Vec3(2, 2, 4));
                case BARRACKS -> aim(mc, new Vec3(-18, 12, -20), new Vec3(2, 1, 4));
                default -> den(mc);
            }
        });
        ClientCheck.when(ClientCheck.drawn(mc), ClientCheck.DRAW_WAIT, () -> { if (found != null) ClientCheck.photo(mc, "edificio-" + site.id + "-dentro"); });
        ClientCheck.then(1, () -> ClientCheck.server(p -> {
            if (ground != null) Grounds.drop(p.serverLevel(), ground.layout());
            p.setGameMode(GameType.SPECTATOR);
            ground = null;
        }));
    }

    /** La madriguera, desde donde no la tapen los árboles. */
    private static void den(Minecraft mc) {
        Vec3 to = new Vec3(0, 2, 0), best = null;
        int bestSeen = -1;
        for (double far : new double[] {22, 16, 11}) for (double up : new double[] {5, 9}) for (int turn = 0; turn < 360; turn += 30) {
            double a = Math.toRadians(turn);
            Vec3 from = new Vec3(Math.sin(a) * far, up, -Math.cos(a) * far);
            int seen = 0;
            for (double y : new double[] {1.5, 4}) for (double side : new double[] {-4, 0, 4}) {
                Vec3 end = world(new Vec3(Math.cos(a) * side, y, Math.sin(a) * side));
                HitResult hit = mc.level.clip(new ClipContext(world(from), end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
                if (hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(world(to)) < 8) seen++;
            }
            if (seen > bestSeen) {
                bestSeen = seen;
                best = from;
            }
        }
        aim(mc, best, to);
    }

    /** ¿Están los suyos? */
    private static void people(ServerPlayer p, Site site) {
        int living = p.serverLevel().getEntitiesOfClass(Mob.class, AABB.of(found.getBoundingBox()).inflate(8), Mob::isPersistenceRequired).size();
        MyHunterXH.LOGGER.info("EDIFICIO {}: viven {}", site.id, living);
        if (ground != null) {
            if (living == 0) ClientCheck.error("En " + site.id + " no hay nadie que lo guarde");
            MyHunterXH.LOGGER.info("LUGAR {}: ocupa {}, puestos {}, guarda {}", site.id, ground.layout().box(), ground.layout().posts().size(), ground instanceof Garrison g ? g.holder().id() + " " + g.verdict(p) : "bestias");
        } else if (living == 0 && !site.buried) ClientCheck.error("En " + site.id + " no hay nadie");
    }

    /** Desde delante de la puerta y en alto, o desde donde menos tapen los árboles y los montes. */
    private static void outside(Minecraft mc, Site site) {
        boolean bridge = found.half() > 0;
        int reach = bridge ? found.half() + 6 : site.reach, height = bridge ? 18 : site.height;
        double far = reach * 1.9 + height * 0.55;
        Vec3 to = new Vec3(0, height * 0.36, 0), best = null;
        int bestSeen = -1;
        for (double up : new double[] {0.34, 0.6}) for (int turn : bridge ? new int[] {-62, 62, -80, 80, -118, 118} : new int[] {-35, 35, -70, 70, 0, -120, 120, 180}) {
            double a = Math.toRadians(turn);
            Vec3 from = new Vec3(Math.sin(a) * far, to.y + far * up, -Math.cos(a) * far);
            int seen = 0;
            for (double y : new double[] {0.1, 0.35, 0.7}) for (double side : new double[] {-0.6, 0, 0.6}) {
                Vec3 edge = new Vec3(Math.cos(a) * side * reach, height * y, Math.sin(a) * side * reach);
                Vec3 eye = world(from), end = world(edge);
                HitResult hit = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
                // Lo primero que se ve tiene que ser ya el edificio.
                if (hit.getType() == HitResult.Type.MISS || found.getBoundingBox().inflatedBy(1).isInside(BlockPos.containing(hit.getLocation()))) seen++;
            }
            if (seen > bestSeen) {
                bestSeen = seen;
                best = from;
            }
        }
        aim(mc, best, to);
    }

    private static Vec3 world(Vec3 plan) {
        BlockPos o = found.at(0, 0, 0), x = found.at(1, 0, 0).subtract(o), z = found.at(0, 0, 1).subtract(o);
        return new Vec3(o.getX() + 0.5 + plan.x * x.getX() + plan.z * z.getX(), o.getY() + plan.y, o.getZ() + 0.5 + plan.x * x.getZ() + plan.z * z.getZ());
    }

    /** La cámara, con los dos puntos contados en el plano del edificio. */
    private static void aim(Minecraft mc, Vec3 from, Vec3 to) {
        Vec3 me = mc.player.position();
        ClientCheck.look(mc, world(from).subtract(me), world(to).subtract(me));
    }
}
