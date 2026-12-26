package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.dimension.ArenaProtection;
import com.myhunterxh.dimension.Landing;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.dimension.island.PalacePlan;
import com.myhunterxh.dimension.island.RaceTrack;
import com.myhunterxh.dimension.island.SitePlan;
import com.myhunterxh.entity.AbstractNenNpc;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.hatsu.custom.CustomHatsuData;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.island.IslandFoes;
import com.myhunterxh.island.IslandFolk;
import com.myhunterxh.island.IslandMap;
import com.myhunterxh.island.training.IslandTraining;
import com.myhunterxh.island.training.Trainings;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.InnateAbility;
import com.myhunterxh.nen.innate.InnateBuild;
import com.myhunterxh.nen.innate.Rebirth;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.GyoHandler;
import com.myhunterxh.nen.technique.KenHandler;
import com.myhunterxh.nen.technique.RenHandler;
import com.myhunterxh.nen.technique.TenHandler;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.prestige.MineralVeins;
import com.myhunterxh.story.StoryEncounters;
import com.myhunterxh.story.palace.PalaceStory;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Comprobación de la isla en un servidor dedicado de verdad, con sus dimensiones. Solo se activa en la CI
 * ({@code -Dmyhunterxh.islandCheck=true}): genera todos los lugares y un trozo de cada zona, juega los entrenamientos con
 * un jugador simulado, escribe «ISLA OK» o los fallos en el registro y apaga el servidor.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class IslandCheck {

    private static final boolean ON = Boolean.getBoolean("myhunterxh.islandCheck");
    private static final int WILD_CHUNKS = 1;
    /** Bloques por tick de alguien que corre sin apurar. */
    private static final double RUN = 0.26;

    private static final List<String> ERRORS = new ArrayList<>();
    /** Pasos en orden. Cada uno se repite en cada tick hasta que devuelve true. */
    private static final List<BooleanSupplier> STEPS = new ArrayList<>();
    private static final Set<ChunkPos> PENDING = new HashSet<>();
    private static ServerPlayer player;
    private static int step;
    private static int waited;
    private static double angle;
    private static int turn = 1;
    private static int rock;
    private static float auraAtEnd;
    private static int ready;
    /** Ticks que lleva muerto. Lo de después ya no vale, así que se para. */
    private static int dead;
    private static final int DEAD = 400;

    private IslandCheck() {}

    private static void error(String text) {
        ERRORS.add(text);
        MyHunterXH.LOGGER.error("ISLA ERROR: {}", text);
    }

    private static void expect(boolean ok, String text) {
        if (!ok) error(text);
    }

    @SubscribeEvent
    public static void onStarted(final ServerStartedEvent event) {
        if (!ON) return;
        MinecraftServer server = event.getServer();
        ServerLevel island = server.getLevel(Porpora.DIM);
        if (island == null) {
            error("No existe la dimensión de Pórpora");
            finish(server);
            return;
        }
        server.tickRateManager().requestGameToSprint(2_000_000); // de sobra: si se acaban, sigue a velocidad normal y no termina nunca
        List<BlockPos> wild = wildSpots();
        for (IslandSite site : IslandSite.values()) force(island, site.x, site.z, SitePlan.reach(site) / 16 + 1);
        for (BlockPos pos : wild) force(island, pos.getX(), pos.getZ(), WILD_CHUNKS);

        STEPS.add(terrain(island));
        STEPS.add(() -> pause(60));
        for (IslandSite site : IslandSite.values()) STEPS.add(once(() -> checkSite(island, site)));
        STEPS.add(once(() -> checkWild(island, wild)));
        STEPS.add(once(() -> checkVeins(island, wild)));
        STEPS.add(once(() -> picture(island)));
        ContinentCheck.plan(STEPS, island, IslandCheck::expect);
        STEPS.add(once(() -> checkEntry(server, island)));
        STEPS.add(() -> pause(25));
        STEPS.add(once(() -> expect(Porpora.isInside(player) && IslandSite.near(player.getX(), player.getZ(), 0) == IslandSite.SANTUARIO,
                "Pasar a una zona cerrada no devuelve al santuario: " + player.position())));
        for (IslandTraining training : IslandTraining.values()) addTraining(training);
        STEPS.add(once(() -> checkDeathAndReturn(server)));
        addFoes(island);
        addPalace(island);
        BossCheck.plan(STEPS, () -> player, IslandCheck::expect);
        FusionCheck.plan(STEPS, () -> player, IslandCheck::expect);
        ClashCheck.plan(STEPS, () -> player, IslandCheck::expect);
        ExpeditionCheck.plan(STEPS, () -> player, IslandCheck::expect, IslandCheck::place);
        EcoCheck.plan(STEPS, () -> player, IslandCheck::expect);
        STEPS.add(once(() -> checkLeave(server)));
        ColiseumCheck.plan(STEPS, server, p -> player = p, IslandCheck::expect);
    }

    @SubscribeEvent
    public static void onTick(final ServerTickEvent.Post event) {
        if (!ON || STEPS.isEmpty()) return;
        MinecraftServer server = event.getServer();
        try {
            if (player != null) player.doTick(); // sin conexión real nadie le hace avanzar
            dead = player == null || player.isAlive() ? 0 : dead + 1;
            if (dead > DEAD) {
                error("El jugador de prueba ha muerto y nadie lo levanta, en el paso " + step + ": " + player.getCombatTracker().getDeathMessage().getString()
                        + ", en " + player.blockPosition().toShortString());
                STEPS.clear();
                finish(server);
                return;
            }
            waited++;
            if (STEPS.get(step).getAsBoolean()) {
                step++;
                waited = 0;
            } else if (waited > 6_000) {
                error("El paso " + step + " no termina");
                step++;
                waited = 0;
            }
        } catch (RuntimeException e) {
            MyHunterXH.LOGGER.error("ISLA: fallo en el paso {}", step, e);
            error("Excepción en el paso " + step + ": " + e);
            step++;
            waited = 0;
        }
        if (step >= STEPS.size()) {
            STEPS.clear();
            finish(server);
        }
    }

    private static void finish(MinecraftServer server) {
        if (ERRORS.isEmpty()) MyHunterXH.LOGGER.info("ISLA OK");
        else MyHunterXH.LOGGER.error("ISLA: {} fallos", ERRORS.size());
        ClosingWatch.start(server, "ISLA");
        server.halt(false);
    }

    private static boolean pause(int ticks) {
        return waited >= ticks;
    }

    private static BooleanSupplier once(Runnable action) {
        return () -> {
            action.run();
            return true;
        };
    }

    private static void force(ServerLevel level, double x, double z, int radius) {
        ChunkPos c = new ChunkPos(BlockPos.containing(x, 0, z));
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                level.setChunkForced(c.x + dx, c.z + dz, true);
                PENDING.add(new ChunkPos(c.x + dx, c.z + dz));
            }
        }
    }

    /** Espera a que se genere lo pedido, que va en paralelo. */
    private static BooleanSupplier terrain(ServerLevel level) {
        long[] start = {0};
        return () -> {
            if (start[0] == 0) start[0] = System.currentTimeMillis();
            long elapsed = System.currentTimeMillis() - start[0];
            PENDING.removeIf(c -> level.getChunkSource().getChunkNow(c.x, c.z) != null && level.areEntitiesLoaded(c.toLong()));
            waited = 0;
            if (!PENDING.isEmpty() && elapsed < 180_000) return false;
            expect(PENDING.isEmpty(), "Terreno sin generar: " + PENDING.size() + " chunks");
            MyHunterXH.LOGGER.info("ISLA: terreno listo en {} ms", elapsed);
            return true;
        };
    }

    // ── Terreno y lugares ─────────────────────────────────────────────────────

    /** Dos puntos salvajes por zona, en tierra. */
    private static List<BlockPos> wildSpots() {
        List<BlockPos> out = new ArrayList<>();
        for (IslandZone zone : IslandZone.sectors()) {
            int found = 0;
            for (int r = 420; r < 900 && found < 2; r += 170) {
                double a = Math.toRadians(zone.angle + (found == 0 ? -14 : 14));
                double x = IslandShape.CENTER_X + Math.cos(a) * r, z = IslandShape.CENTER_Z + Math.sin(a) * r;
                if (IslandShape.zoneAt(x, z) != zone || !IslandShape.isLand(x, z) || IslandSite.near(x, z, 50) != null) continue;
                out.add(BlockPos.containing(x, IslandShape.height(x, z), z));
                found++;
            }
        }
        return out;
    }

    private static void checkBiome(ServerLevel level, BlockPos pos, IslandZone zone) {
        String want = zone == IslandZone.PRADERA ? "porpora" : "porpora_" + zone.id;
        String got = level.getBiome(pos).unwrapKey().map(k -> k.location().getPath()).orElse("?");
        expect(got.equals(want), "Bioma en " + pos.toShortString() + ": " + got + ", se esperaba " + want);
    }

    private static void checkSite(ServerLevel level, IslandSite site) {
        checkBiome(level, new BlockPos(site.x, site.floor, site.z), site.zone);
        BlockPos feet = BlockPos.containing(Porpora.arrival(site));
        expect(level.getBlockState(feet.below()).blocksMotion(), site + ": sin suelo al llegar");
        expect(level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty(), site + ": se llega dentro de un bloque");

        AABB area = AABB.ofSize(new Vec3(site.x, site.floor + 6, site.z), SitePlan.reach(site) * 2, 60, SitePlan.reach(site) * 2);
        List<Mob> folk = new ArrayList<>(level.getEntitiesOfClass(Mob.class, area, IslandFolk::isResident));
        int[] planned = {0};
        SitePlan.draw(site, new SitePlan.Canvas() {
            @Override public void set(int x, int y, int z, String block) {}

            @Override
            public void npc(int x, int y, int z, String entity, String role, String name, int yaw) {
                planned[0]++;
                Vec3 at = new Vec3(site.x + x + 0.5, site.floor + y, site.z + z + 0.5);
                expect(folk.stream().anyMatch(m -> m.getType().toShortString().equals(entity) && m.position().distanceTo(at) < 0.6),
                        site + ": falta " + entity + " en " + at);
            }

            @Override
            public void chest(int x, int y, int z, String facing) {
                BlockPos pos = new BlockPos(site.x + x, site.floor + y, site.z + z);
                expect(level.getBlockState(pos).is(Blocks.CHEST), site + ": falta un cofre en " + pos.toShortString());
            }
        });
        expect(folk.size() == planned[0], site + ": " + folk.size() + " vecinos, se esperaban " + planned[0]);
        if (site == IslandSite.CIENAGA) {
            for (int[] lamp : SitePlan.swampLamps()) {
                expect(level.getBlockState(new BlockPos(site.x + lamp[0], site.floor + 1, site.z + lamp[1])).is(Blocks.SOUL_LANTERN),
                        "Falta un farol en la ciénaga");
            }
        }
        MyHunterXH.LOGGER.info("ISLA: {} revisado, {} vecinos", site, folk.size());
    }

    private static void checkWild(ServerLevel level, List<BlockPos> spots) {
        int ore = 0, logs = 0;
        double worst = 0;
        for (BlockPos spot : spots) {
            IslandZone zone = IslandShape.zoneAt(spot.getX(), spot.getZ());
            checkBiome(level, spot, zone);
            int columns = 0;
            double off = 0;
            for (int dx = -20; dx <= 20; dx++) {
                for (int dz = -20; dz <= 20; dz++) {
                    int x = spot.getX() + dx, z = spot.getZ() + dz;
                    int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                    while (top > 1 && (level.getBlockState(new BlockPos(x, top - 1, z)).is(BlockTags.LOGS)
                            || level.getBlockState(new BlockPos(x, top - 1, z)).is(BlockTags.LEAVES)
                            || level.getBlockState(new BlockPos(x, top - 1, z)).isAir())) top--;
                    off += Math.abs(top - IslandShape.height(x, z));
                    columns++;
                    for (int y = level.getMinBuildHeight(); y < top + 14; y++) {
                        BlockState st = level.getBlockState(new BlockPos(x, y, z));
                        if (st.is(ModBlocks.NEN_ORE.get())) ore++;
                        else if (st.is(BlockTags.LOGS)) logs++;
                    }
                }
            }
            worst = Math.max(worst, off / columns);
            MyHunterXH.LOGGER.info("ISLA: {} {} desvío medio {}", zone, spot.toShortString(), String.format("%.2f", off / columns));
        }
        expect(worst < 3, "El terreno se aparta del plano: " + worst);
        expect(ore > 0, "No hay mena de Nen en la isla");
        expect(logs > 0, "No hay árboles en la isla");
        MyHunterXH.LOGGER.info("ISLA: {} menas y {} troncos en {} zonas de 41x41", ore, logs, spots.size());
    }

    /** Que en la isla de verdad quepan vetas: en la montaña del Palacio y en las dos zonas altas. */
    private static void checkVeins(ServerLevel level, List<BlockPos> wild) {
        List<BlockPos> high = new ArrayList<>(wild);
        high.removeIf(at -> IslandShape.zoneAt(at.getX(), at.getZ()) != IslandZone.SIERRA && IslandShape.zoneAt(at.getX(), at.getZ()) != IslandZone.ALTIPLANO);
        checkVeins(level, Mineral.PURPURITA, high, WILD_CHUNKS);
        checkVeins(level, Mineral.ALBORITA, List.of(new BlockPos(IslandSite.PALACIO.x, 0, IslandSite.PALACIO.z)), 3);
    }

    private static void checkVeins(ServerLevel level, Mineral mineral, List<BlockPos> around, int radius) {
        int chunks = 0, veins = 0, blocks = 0;
        for (BlockPos at : around) {
            ChunkPos c = new ChunkPos(at);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(c.x + dx, c.z + dz);
                    if (chunk == null) continue;
                    chunks++;
                    List<BlockPos> vein = MineralVeins.seed(level, chunk, mineral, 1);
                    if (!vein.isEmpty()) veins++;
                    blocks += vein.size();
                    for (BlockPos pos : vein) expect(!ArenaProtection.isProtected(level, pos), mineral + " en " + pos.toShortString() + " no se puede picar");
                }
            }
        }
        MyHunterXH.LOGGER.info("ISLA: MINERAL {}: {} vetas y {} bloques en {} trozos", mineral, veins, blocks, chunks);
        expect(veins * 2 >= chunks && chunks > 0, "Apenas hay sitio para " + mineral + ": " + veins + " vetas en " + chunks + " trozos");
    }

    /** Vista desde arriba de los lugares, en el registro como PNG en base64. */
    private static void picture(ServerLevel level) {
        int side = SitePlan.reach(IslandSite.SANTUARIO) * 2, gap = 4;
        IslandSite[] sites = IslandSite.values();
        BufferedImage image = new BufferedImage(5 * (side + gap), 3 * (side + gap), BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < sites.length; i++) {
            int ox = i % 5 * (side + gap), oz = i / 5 * (side + gap);
            for (int dx = 0; dx < side; dx++) {
                for (int dz = 0; dz < side; dz++) {
                    int x = sites[i].x - side / 2 + dx, z = sites[i].z - side / 2 + dz;
                    int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                    BlockPos pos = new BlockPos(x, y, z);
                    int color = level.getBlockState(pos).getMapColor(level, pos).col;
                    int north = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z - 1) - 1;
                    double light = y > north ? 1.0 : y == north ? 0.86 : 0.70;
                    image.setRGB(ox + dx, oz + dz, (int) ((color >> 16 & 255) * light) << 16
                            | (int) ((color >> 8 & 255) * light) << 8 | (int) ((color & 255) * light));
                }
            }
        }
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(image, "png", bytes);
            String text = Base64.getEncoder().encodeToString(bytes.toByteArray());
            for (int at = 0; at < text.length(); at += 4000) {
                MyHunterXH.LOGGER.info("ISLA_PNG:{}", text.substring(at, Math.min(text.length(), at + 4000)));
            }
        } catch (IOException e) {
            MyHunterXH.LOGGER.warn("ISLA: sin imagen", e);
        }
    }

    // ── Jugar ─────────────────────────────────────────────────────────────────

    static void place(double x, double y, double z) {
        Landing.to(player, player.serverLevel(), x, y, z, 0, 0);
        player.serverLevel().getChunkSource().move(player);
        expect(player.position().distanceTo(new Vec3(x, y, z)) < 1, "La prueba no consigue mover al jugador");
    }

    private static void checkEntry(MinecraftServer server, ServerLevel island) {
        player = MockPlayers.connect(server.overworld());
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setNenUnlocked(true);
        cap.setExamCompleted(true);
        cap.setNenType(NenType.ENHANCER);
        cap.setHunterXP(8_000);
        NenProgression.recalculate(cap);
        cap.setNenActivated(true);
        player.setInvulnerable(true); // la prueba de morir va aparte
        expect(IslandMap.enter(player) && Porpora.isInside(player), "La llave no lleva a la isla");
        expect(player.position().distanceTo(Porpora.arrival(IslandSite.SANTUARIO)) < 1, "No se llega al santuario");
        expect("nada".equals(cap.getIslandAnswer()), "No se guarda la primera entrada");
        IslandSite closed = IslandSite.CANTERA;
        place(closed.x, closed.floor, closed.z);
    }

    private static void addTraining(IslandTraining training) {
        STEPS.add(once(() -> {
            INenCapability cap = NenCapabilityProvider.get(player);
            if (cap.getRenActiveTicks() > 0) RenHandler.toggle(player, cap);
            cap.setActiveTechnique(NenTechnique.NONE);
            for (IslandZone zone : IslandZone.sectors()) {
                if (!zone.boss.isEmpty()) cap.markBossDefeated(zone.boss);
            }
            expect(Trainings.start(player, training), training + ": no empieza");
            player.serverLevel().getChunkSource().move(player);
        }));
        STEPS.add(() -> {
            if (!Trainings.isTraining(player)) return true;
            if (waited > 65) play(training, waited - 65);
            auraAtEnd = NenCapabilityProvider.get(player).getCurrentAura();
            return false;
        });
        STEPS.add(once(() -> {
            INenCapability cap = NenCapabilityProvider.get(player);
            int grade = cap.getTrainingBest(training.zone.id);
            MyHunterXH.LOGGER.info("ISLA: {} jugado a nivel {}, resultado {}, aura {} de {}", training, cap.getHunterLevel(), grade,
                    (int) auraAtEnd, (int) cap.getMaxAura());
            expect(grade > 0, training + ": jugado bien y sin premio");
            expect(cap.getAttributeEffort(training.attribute) > 0, training + ": no sube el atributo");
            IslandSite site = training.site();
            for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) {
                expect(!player.serverLevel().getBlockState(new BlockPos(site.x + x, site.floor, site.z + z)).is(ModBlocks.AURA_ROCK.get()),
                        training + ": quedan rocas de aura");
            }
        }));
    }

    /** Lo que haría un jugador decente recién llegado, con sus técnicas y su aura de verdad. */
    private static void play(IslandTraining training, int t) {
        INenCapability cap = NenCapabilityProvider.get(player);
        IslandSite site = training.site();
        switch (training) {
            case PRADERA -> {
                if (t % 160 == 0 && t / 160 <= RaceTrack.POINTS) {
                    double[] p = RaceTrack.point(t / 160 - 1);
                    place(p[0], p[1], p[2]);
                }
            }
            case BOSQUE -> {
                // Con Gyo, que se tiene desde antes que En: mientras dura, va hacia el eco más cercano mirándolo.
                if (cap.getGyoActiveTicks() <= 0) {
                    if (cap.getGyoCooldownTicks() <= 0) GyoHandler.activate(player, cap);
                    return;
                }
                List<Vec3> echoes = Trainings.echoes(player);
                if (echoes.isEmpty()) return;
                Vec3 to = echoes.getFirst().subtract(player.position()).multiply(1, 0, 1);
                Vec3 step = to.length() > RUN ? to.normalize().scale(RUN) : to;
                double x = player.getX() + step.x, z = player.getZ() + step.z;
                place(x, Math.ceil(IslandShape.height(x, z)), z);
                player.lookAt(EntityAnchorArgument.Anchor.EYES, echoes.getFirst());
            }
            case SIERRA -> {
                // Ren hasta que se acabe y sin parar de pegar. Tarda un segundo en ir de una roca a otra.
                if (t == 1) {
                    RenHandler.activate(player, cap);
                    rock = 0;
                    ready = 0;
                }
                int[] at = SitePlan.quarryRock(rock % SitePlan.QUARRY_ROCKS);
                BlockPos pos = new BlockPos(site.x + at[0], site.floor, site.z + at[1]);
                if (t < ready || t % 5 != 0) return;
                Trainings.punch(player, pos);
                if (!player.serverLevel().getBlockState(pos).is(ModBlocks.AURA_ROCK.get())) {
                    rock++;
                    ready = t + 20;
                }
            }
            case COSTA -> {
                if (t == 1) KenHandler.activate(player, cap);
                // Da vueltas y cambia de sentido un tercio de segundo después de cada lanzamiento.
                boolean thrown = !player.serverLevel().getEntitiesOfClass(NenProjectile.class,
                        player.getBoundingBox().inflate(30), ball -> ball.tickCount == 6).isEmpty();
                if (thrown) turn = -turn;
                angle += turn * RUN / 4;
                place(site.x + 0.5 + Math.cos(angle) * 4, site.floor, site.z + 0.5 + Math.sin(angle) * 4);
            }
            case PANTANO -> {
                if (t == 1) TenHandler.activate(player, cap);
                int[] lamp = SitePlan.swampLamps()[Math.min(5, t / 90)];
                if (t % 90 == 1) place(site.x + lamp[0] + 1.5, site.floor, site.z + lamp[1] + 0.5);
            }
            case ALTIPLANO -> {
                if (cap.getRenActiveTicks() <= 0) RenHandler.activate(player, cap);
            }
        }
    }

    private static void checkDeathAndReturn(MinecraftServer server) {
        player.setInvulnerable(false);
        INenCapability before = NenCapabilityProvider.get(player);
        int gold = before.getTrainingBest(IslandZone.SIERRA.id);
        player.setHealth(0.5F);
        player.die(player.damageSources().fellOutOfWorld());
        player = server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
        player.connection.player = player; // lo hace la conexión al pedir reaparecer; sin esto, los viajes mueven al muerto
        expect(Porpora.isInside(player) && player.position().distanceTo(Porpora.arrival(IslandSite.SANTUARIO)) < 3,
                "Al morir en la isla no se despierta en el santuario: " + player.level().dimension().location() + " " + player.position());
        expect(NenCapabilityProvider.get(player).getTrainingBest(IslandZone.SIERRA.id) == gold, "Se pierden los entrenamientos al morir");
        player.setInvulnerable(true);
        player.serverLevel().getChunkSource().move(player);
    }

    /** De noche o de día, en la pradera salen enemigos de su nivel y sin amontonarse. */
    private static void addFoes(ServerLevel island) {
        STEPS.add(once(() -> {
            double a = Math.toRadians(80), x = IslandShape.CENTER_X + Math.cos(a) * 420, z = IslandShape.CENTER_Z + Math.sin(a) * 420;
            force(island, x, z, 5);
            place(x, Math.ceil(IslandShape.height(x, z)) + 1, z);
        }));
        STEPS.add(terrain(island));
        STEPS.add(() -> pause(2_400));
        STEPS.add(once(() -> {
            List<WorldNpcEntity> foes = island.getEntitiesOfClass(WorldNpcEntity.class, player.getBoundingBox().inflate(130),
                    e -> IslandFoes.isFoe(e.getType().toShortString()));
            MyHunterXH.LOGGER.info("ISLA: {} enemigos a 130 bloques tras 2 minutos", foes.size());
            expect(!foes.isEmpty(), "No aparece ningún enemigo en la pradera");
            expect(foes.stream().anyMatch(foe -> IslandFoes.homeOf(foe) == IslandZone.PRADERA), "Ninguno es de la pradera");
            // El tope es por enemigo, no por jugador: las áreas de unos y otros se solapan y cabe algo más.
            expect(foes.size() <= NenConfig.COMMON.islandMaxFoesArea.get() * 2.5, "Demasiados enemigos: " + foes.size());
            for (WorldNpcEntity foe : foes) {
                int level = foe.getData(ModCapabilities.NEN).getHunterLevel();
                int want = NenConfig.COMMON.islandFoeLevel[IslandFoes.homeOf(foe).ordinal()].get();
                expect(Math.abs(level - want) <= 4, foe.getType().toShortString() + " de nivel " + level + ", se esperaba " + want);
                expect(IslandSite.near(foe.getX(), foe.getZ(), 0) == null, "Enemigo dentro de " + IslandSite.near(foe.getX(), foe.getZ(), 0));
            }
        }));
    }

    /**
     * El arco 4 entero: los Guardianes se arrodillan, el combate que no se gana, el renacer, la copia de seguridad y la
     * elección de habilidad nata.
     */
    private static void addPalace(ServerLevel island) {
        IslandSite site = IslandSite.PALACIO;
        String own = HatsuLookup.slotId(1);
        STEPS.add(once(() -> {
            NenConfig.COMMON.firstPatienceSeconds.set(3);
            NenConfig.COMMON.firstRestSeconds.set(1);
            INenCapability cap = NenCapabilityProvider.get(player);
            cap.markBossDefeated("meruem");
            cap.setHunterXP(NenProgression.xpForLevel(60));
            NenProgression.recalculate(cap);
            cap.setJenny(1_000);
            cap.setCustomHatsu(own, CustomHatsuData.defaultFor(NenType.ENHANCER));
            cap.learnHatsu(own);
            cap.learnHatsu("nen_ball");
            place(site.x + 0.5, site.floor + 1, site.z + 30.5);
        }));
        STEPS.add(() -> pause(30));
        STEPS.add(once(() -> {
            expect(IslandSite.near(player.getX(), player.getZ(), 0) == site, "El Palacio echa a quien ha vencido a Meruem: " + player.position());
            List<WorldNpcEntity> guards = island.getEntitiesOfClass(WorldNpcEntity.class, player.getBoundingBox().inflate(30),
                    e -> IslandFolk.isRole(e, "guardian"));
            expect(guards.size() == 12, "Guardianes en la avenida: " + guards.size());
            for (WorldNpcEntity guard : guards) {
                boolean near = guard.distanceTo(player) < PalaceStory.KNEEL;
                expect(near == (guard.getPosture() == AbstractNenNpc.Posture.KNEEL),
                        "Guardián a " + guard.distanceTo(player) + " bloques: " + guard.getPosture());
            }
            place(site.x + 0.5, site.floor + PalacePlan.HALL_FLOOR, site.z + PalacePlan.ARENA_Z + 3.5);
        }));
        STEPS.add(() -> NenCapabilityProvider.get(player).innate().isReborn());
        STEPS.add(() -> pause(25));
        STEPS.add(once(() -> {
            INenCapability cap = NenCapabilityProvider.get(player);
            MyHunterXH.LOGGER.info("ISLA: renacido a nivel {}, antes {}", cap.getHunterLevel(), cap.innate().formerLevel());
            expect(cap.getHunterLevel() == 1 && cap.innate().formerLevel() == 60, "El renacer no devuelve al nivel 1");
            expect(cap.getJenny() == 500, "No queda la mitad del Jenny: " + cap.getJenny());
            expect(cap.getLearnedHatsu().equals(Set.of(HatsuLookup.slotId(0))), "Hatsus después de renacer: " + cap.getLearnedHatsu());
            expect(cap.getDefeatedBosses().isEmpty(), "Los jefes siguen vencidos");
            expect(cap.getBestiaryDiscovered().contains("el_primero"), "El Primero no queda en el Bestiario");
            expect(cap.innate().mustChoose() && player.isAlive(), "No queda pendiente elegir la habilidad nata");
            expect(IslandSite.near(player.getX(), player.getZ(), 0) == site, "Al renacer lo echan del Palacio antes de elegir");
            expect(!StoryEncounters.isFighting(player) && island.getEntitiesOfClass(WorldNpcEntity.class,
                    player.getBoundingBox().inflate(60), e -> e.getType() == ModWorldNpcs.EL_PRIMERO.get()).isEmpty(), "El Primero sigue ahí");
            expect(Rebirth.restore(player) && cap.getHunterLevel() == 60 && cap.getLearnedHatsu().contains("nen_ball")
                    && !cap.innate().isReborn(), "La copia de antes de renacer no devuelve lo que había");
            PalaceStory.fall(player, own);
            PalaceStory.chosen(player, new InnateBuild(InnateAbility.DEVORADOR, new int[]{3, 3, 3}, Set.of(), ElementAffinity.NONE));
            expect(cap.innate().mustChoose(), "Se acepta una habilidad nata sin puntos para pagarla");
            PalaceStory.chosen(player, new InnateBuild(InnateAbility.DEVORADOR, new int[]{2, 1, 0}, Set.of(), ElementAffinity.NONE));
            expect(cap.innate().is(InnateAbility.DEVORADOR), "No se guarda la habilidad nata");
            expect(!Porpora.isInside(player), "Al elegir no se despierta fuera de la isla");
            expect(IslandMap.enter(player), "Quien ha renacido no puede volver a la isla");
        }));
    }

    private static void checkLeave(MinecraftServer server) {
        IslandMap.goHome(player);
        expect(player.level() == server.overworld(), "No se vuelve a casa");
        server.getPlayerList().remove(player);
        player = null;
    }
}
