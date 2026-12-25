package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.dimension.ArenaProtection;
import com.myhunterxh.dimension.continent.Brush;
import com.myhunterxh.dimension.continent.CampPlan;
import com.myhunterxh.dimension.continent.ContinentPlan;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Landmark;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.continent.Terrain;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

/**
 * El Continente en un servidor de verdad: genera el chunk central de cada lugar y de un resto por distrito, y compara
 * bloque a bloque lo que ha salido con su plano. Parte de {@link IslandCheck}.
 */
final class ContinentCheck {

    private ContinentCheck() {}

    /** Algo que comprobar: qué es, en qué chunk está y cómo se dibuja. */
    private record Spot(String name, Realm realm, int x, int y, int z, BiConsumer<Brush, CampPlan.Places> plan) {}

    static void plan(List<BooleanSupplier> steps, ServerLevel level, BiConsumer<Boolean, String> expect) {
        List<Spot> spots = spots();
        // Por tandas: así el servidor nunca tiene cargado medio Continente.
        for (int from = 0; from < spots.size(); from += 12) {
            List<Spot> batch = spots.subList(from, Math.min(from + 12, spots.size()));
            Set<ChunkPos> pending = new HashSet<>();
            long[] start = {0};
            steps.add(() -> {
                if (start[0] == 0) {
                    start[0] = System.currentTimeMillis();
                    for (Spot s : batch) {
                        ChunkPos c = new ChunkPos(s.x >> 4, s.z >> 4);
                        level.setChunkForced(c.x, c.z, true);
                        pending.add(c);
                    }
                }
                pending.removeIf(c -> level.getChunkSource().getChunkNow(c.x, c.z) != null);
                long elapsed = System.currentTimeMillis() - start[0];
                if (!pending.isEmpty() && elapsed < 120_000) return false;
                expect.accept(pending.isEmpty(), "Continente sin generar: " + pending);
                MyHunterXH.LOGGER.info("CONTINENTE: {} lugares generados en {} ms", batch.size(), elapsed);
                return true;
            });
            steps.add(() -> {
                for (Spot s : batch) {
                    check(level, s, expect);
                    level.setChunkForced(s.x >> 4, s.z >> 4, false);
                }
                return true;
            });
        }
        steps.add(() -> {
            rules(level, expect);
            return true;
        });
    }

    private static List<Spot> spots() {
        List<Spot> out = new ArrayList<>();
        for (ContinentSite s : ContinentSite.all()) {
            out.add(new Spot(s.id, s.realm, s.x, s.floor, s.z, (b, places) -> ContinentPlan.draw(s, b, places)));
        }
        Map<Realm, Integer> found = new EnumMap<>(Realm.class);
        int middle = IslandShape.CENTER_X >> 4, reach = ContinentShape.LIMIT >> 4;
        for (int cx = middle - reach; cx <= middle + reach; cx += 1) {
            for (int cz = middle - reach; cz <= middle + reach; cz += 7) {
                Landmark m = Landmark.at(Terrain.CONTINENT, cx, cz);
                if (m == null || found.merge(m.realm, 1, Integer::sum) > 1) continue;
                out.add(new Spot("resto " + m.realm.id + " " + m.variant, m.realm, m.x, m.floor, m.z, m::draw));
            }
        }
        return out;
    }

    private static void check(ServerLevel level, Spot s, BiConsumer<Boolean, String> expect) {
        int x0 = (s.x >> 4) << 4, z0 = (s.z >> 4) << 4;
        Map<BlockPos, String> wanted = new HashMap<>();
        Brush brush = ContinentPlan.brush(s.x, s.y, s.z, (x, y, z, id) -> wanted.put(new BlockPos(s.x + x, s.y + y, s.z + z), id),
                x0 - s.x, x0 + 15 - s.x, z0 - s.z, z0 + 15 - s.z);
        List<BlockPos> chests = new ArrayList<>();
        s.plan.accept(brush, new CampPlan.Places() {
            @Override
            public void chest(int x, int y, int z, String facing) {
                BlockPos at = new BlockPos(s.x + x, s.y + y, s.z + z);
                if (at.getX() >> 4 == s.x >> 4 && at.getZ() >> 4 == s.z >> 4) chests.add(at);
                wanted.remove(at);
            }

            @Override
            public void log(int x, int y, int z) {
                wanted.remove(new BlockPos(s.x + x, s.y + y, s.z + z));
            }
        });
        int wrong = 0, solid = 0;
        String first = "";
        for (var e : wanted.entrySet()) {
            BlockState want = IslandSitePiece.state(e.getValue()), got = level.getBlockState(e.getKey());
            if (!want.isAir()) solid++;
            if (want.is(got.getBlock()) || want.isAir() && !got.blocksMotion()) continue;
            if (wrong++ == 0) first = e.getKey().toShortString() + ": " + got + " en vez de " + want;
        }
        for (BlockPos at : chests) expect.accept(level.getBlockState(at).is(Blocks.CHEST), s.name + ": falta un cofre en " + at.toShortString());
        double bad = wanted.isEmpty() ? 0 : 100.0 * wrong / wanted.size();
        String biome = level.getBiome(new BlockPos(s.x, 80, s.z)).unwrapKey().map(k -> k.location().getPath()).orElse("?");
        // El del suelo que pisa: las puertas selladas son del muro, pero su centro ya cae en el distrito.
        String expected = ContinentShape.realmAt(s.x, s.z).biome();
        expect.accept(biome.equals(expected), s.name + ": bioma " + biome + ", se esperaba " + expected);
        expect.accept(solid > 0, s.name + ": no se construye nada en su centro");
        expect.accept(bad < 2, s.name + ": " + String.format("%.1f", bad) + " % distinto del plano (" + first + ")");
        MyHunterXH.LOGGER.info("CONTINENTE: {} · {} bloques, {} % distintos · y {}", s.name, solid, String.format("%.2f", bad), s.y);
    }

    /** Lo que no se puede romper, y lo que sí. */
    private static void rules(ServerLevel level, BiConsumer<Boolean, String> expect) {
        ContinentSite lair = ContinentSite.of(Realm.TIERRA_ROJA, ContinentSite.Kind.LAIR), hand = ContinentSite.of(Realm.TIERRA_ROJA, ContinentSite.Kind.WONDER);
        expect.accept(ArenaProtection.isProtected(level, new BlockPos(ContinentSite.GATE.x, 90, ContinentSite.GATE.z)), "Las Puertas se pueden romper");
        expect.accept(ArenaProtection.isProtected(level, new BlockPos(lair.x, lair.floor, lair.z)), "Una guarida se puede romper");
        expect.accept(!ArenaProtection.isProtected(level, new BlockPos(hand.x, hand.floor, hand.z)), "El Continente no se puede picar");
        expect.accept(ArenaProtection.isProtected(level, new BlockPos(1000, 200, 0)), "Las arenas de los jefes se pueden romper");
    }
}
