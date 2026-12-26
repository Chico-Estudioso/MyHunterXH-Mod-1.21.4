package com.myhunterxh.squad;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.events.NenSpawnGate;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.happening.Talk;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.BlockKeeper;
import com.myhunterxh.story.Tutorial;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import com.myhunterxh.worldgen.site.CampPlans;
import com.myhunterxh.worldgen.site.SitePen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Un campamento. Lejos es solo un sitio apuntado; al acercarse alguien se monta sobre el terreno que haya y al irse se recoge, sin dejar
 * nada. Quien ha caído no vuelve aunque te alejes. Se puede vaciar el cofre en Zetsu, o ir tumbándolos de uno en uno.
 */
public final class Camp extends Band {

    enum Stage { FAR, HERE, WON }

    final long key, turn;
    final SquadKind kind;
    private final CampPlans.Cloth cloth;
    private final Rotation facing;
    /** El suelo bajo la hoguera. Hasta que se mira el terreno, solo vale para medir distancias. */
    private BlockPos at;
    boolean placed;
    private Stage stage = Stage.FAR;
    private int left;

    private @Nullable BlockKeeper keeper;
    private final Stash stash;
    /** Hierba que queda debajo de algo: a oscuras se vuelve tierra, y al recoger hay que devolverla. */
    private final List<BlockPos> lawn = new ArrayList<>();
    /** Lo que vale el botín según lo difícil que era al llegar. Negativo: aún no se ha montado nunca. */
    private double worth = -1;

    Camp(long key, long turn, SquadKind kind, ServerLevel level, BlockPos at, RandomSource random, @Nullable Rotation facing) {
        super(level);
        stash = new Stash(level);
        this.key = key;
        this.turn = turn;
        this.kind = kind;
        this.at = at;
        cloth = CampPlans.CLOTHS[random.nextInt(CampPlans.CLOTHS.length)];
        this.facing = facing != null ? facing : Rotation.getRandom(random);
    }

    // ── Preguntar ─────────────────────────────────────────────────────────────

    @Override public BlockPos at() { return at; }
    @Override boolean isInReach(Soldier s, Entity e) { return farFrom(e) < NenConfig.COMMON.squadLeash.get(); }
    public SquadKind kind() { return kind; }
    public boolean isHere() { return stage != Stage.FAR; }
    public boolean isWon() { return stage == Stage.WON; }
    public @Nullable BlockPos chest() { return stash.chest; }
    public @Nullable BlockPos veiled() { return stash.veiled; }
    boolean isTouched() { return stash.taken || soldiers.stream().anyMatch(s -> s.down); }

    // ── El sitio ──────────────────────────────────────────────────────────────

    /** El bloque de suelo de una columna: sin contar los árboles. */
    private int floor(int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        BlockState s = level.getBlockState(p);
        if (!s.is(BlockTags.LOGS)) return p.getY();
        for (int i = 0; i < 40 && (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.canBeReplaced()); i++) s = level.getBlockState(p.move(Direction.DOWN));
        return p.getY();
    }

    /** Terreno sin tocar: donde alguien ha construido no se acampa. */
    private static boolean isWild(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.SNOW) || s.is(Blocks.GRAVEL);
    }

    /** Busca cerca un sitio llano, seco y sin nada. Null si todavía no hay terreno; false si aquí no se puede. */
    private @Nullable Boolean settle() {
        int far = kind.reach + 24;
        if (!level.hasChunksAt(at.offset(-far, 0, -far), at.offset(far, 0, far))) return null;
        BlockPos best = null;
        int least = NenConfig.COMMON.squadSlope.get() + 1;
        for (int dx = -24; dx <= 24; dx += 12) for (int dz = -24; dz <= 24; dz += 12) {
            BlockPos c = at.offset(dx, 0, dz);
            int slope = slope(c.getX(), c.getZ());
            if (slope >= least) continue;
            least = slope;
            best = c;
        }
        if (best == null) return false;
        at = best.atY(floor(best.getX(), best.getZ()));
        if (NenSpawnGate.isHome(level, at)) return false;
        for (Structure s : level.structureManager().getAllStructuresAt(at).keySet()) if (s.step() == GenerationStep.Decoration.SURFACE_STRUCTURES) return false;
        placed = true;
        return true;
    }

    /** Desnivel del sitio, o un número enorme si no vale. */
    private int slope(int cx, int cz) {
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, r = kind.reach - 1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int trunks = 0;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (x * x + z * z > r * r) continue;
            int y = floor(cx + x, cz + z);
            p.set(cx + x, y, cz + z);
            if (level.getBlockState(p.above()).is(BlockTags.LOGS)) trunks++;
            if (!isWild(level.getBlockState(p)) || !level.getFluidState(p.above()).isEmpty()) return Integer.MAX_VALUE;
            low = Math.min(low, y);
            high = Math.max(high, y);
        }
        return high - low + trunks / 2;
    }

    private BlockPos turned(int x, int z) { return new BlockPos(x, 0, z).rotate(facing).offset(at.getX(), 0, at.getZ()); }

    // ── Montarlo ──────────────────────────────────────────────────────────────

    private void appear(ServerPlayer near) {
        // El suelo se mide antes de poner nada: después, las tiendas ya cuentan como suelo.
        Map<Long, Integer> floors = new HashMap<>();
        for (int x = -kind.reach; x <= kind.reach; x++) for (int z = -kind.reach; z <= kind.reach; z++) {
            BlockPos p = turned(x, z);
            floors.put(BlockPos.asLong(x, 0, z), floor(p.getX(), p.getZ()));
        }
        Map<BlockPos, BlockState> plan = new LinkedHashMap<>();
        List<Soldier> posts = new ArrayList<>();
        int[] base = {at.getY()};
        kind.draw(new SitePen(new SitePen.Canvas() {
            private int own(int x, int z) { return floors.get(BlockPos.asLong(x, 0, z)); }

            @Override
            public void set(int x, int y, int z, String block) {
                plan.put(turned(x, z).atY(y == 0 ? own(x, z) : base[0] + y), IslandSitePiece.state(block).rotate(facing));
                for (int fill = own(x, z) + 1; y == 1 && fill <= base[0]; fill++) plan.putIfAbsent(turned(x, z).atY(fill), Blocks.COARSE_DIRT.defaultBlockState());
            }

            @Override
            public void npc(int x, int y, int z, String entity, String name, int yaw) {
                if (!soldiers.isEmpty()) return;
                BlockPos spot = turned(x, z).atY(own(x, z) + y);
                Vec3 to = entity.equals("fire") ? new Vec3(at.getX() + 0.5, at.getY() + 1.4, at.getZ() + 0.5)
                        : Vec3.atCenterOf(spot).add(Vec3.directionFromRotation(0, yaw + 90.0F * facing.ordinal()).scale(8)).add(0, 0.6, 0);
                posts.add(new Soldier(entity, "", spot, pick(entity, near), to));
            }

            @Override
            public void chest(int x, int y, int z, String side, SitePen.Loot loot) {
                BlockPos p = turned(x, z).atY(own(x, z) + 1);
                if (loot == SitePen.Loot.VEILED) {
                    stash.veiled = p;
                    return;
                }
                stash.chest = p;
                plan.put(p, IslandSitePiece.state("chest[facing=" + side + "]").rotate(facing));
            }
        }), (x, z) -> base[0] = floors.get(BlockPos.asLong(x, 0, z)), cloth);

        // Un camino con algo encima se vuelve tierra él solo, y entonces ya no se sabría que lo hemos puesto nosotros.
        plan.replaceAll((p, state) -> state.is(Blocks.DIRT_PATH) && plan.containsKey(p.above()) ? Blocks.COARSE_DIRT.defaultBlockState() : state);

        lawn.clear();
        for (BlockPos p : plan.keySet()) if (!plan.containsKey(p.below()) && level.getBlockState(p.below()).is(Blocks.GRASS_BLOCK)) lawn.add(p.below());
        keeper = new BlockKeeper(level);
        plan.forEach((p, state) -> {
            BlockState there = level.getBlockState(p);
            boolean ground = p.getY() <= floors.getOrDefault(back(p), Integer.MIN_VALUE);
            if ((ground ? isWild(there) : (there.canBeReplaced() || there.getBlock() instanceof BushBlock) && there.getFluidState().isEmpty()) && !someoneIn(p)) keeper.set(p, state);
            weed(p.above(), plan);
            weed(p.below(), plan);
        });
        keeper.settle();

        if (soldiers.isEmpty()) {
            int spare = posts.size() - Math.min(posts.size(), kind.least + level.random.nextInt(kind.most - kind.least + 1));
            for (int i = posts.size() - 1; i >= 0 && spare > 0; i--) if (!posts.get(i).isStill()) {
                posts.remove(i);
                spare--;
            }
            soldiers.addAll(posts);
        }
        for (Soldier s : soldiers) if (!s.down) spawn(s, near, kind.id);
        if (worth < 0) worth = worth(verdict(near));
        calm();
        stage = Stage.HERE;
        Tutorial.once(near, "squad", "tutorial.myhunterxh.squad");
    }

    /** Plantas que se han quedado sin su suelo o sin su otra mitad. */
    private void weed(BlockPos p, Map<BlockPos, BlockState> plan) {
        if (plan.containsKey(p) || !(level.getBlockState(p).getBlock() instanceof BushBlock)) return;
        keeper.set(p, Blocks.AIR.defaultBlockState());
        weed(p.above(), plan);
        weed(p.below(), plan);
    }

    /** De un sitio del mundo, su columna en el plano. */
    private long back(BlockPos p) {
        BlockPos b = new BlockPos(p.getX() - at.getX(), 0, p.getZ() - at.getZ()).rotate(switch (facing) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> facing;
        });
        return BlockPos.asLong(b.getX(), 0, b.getZ());
    }

    private boolean someoneIn(BlockPos p) {
        for (ServerPlayer o : level.players()) if (o.getBoundingBox().intersects(Vec3.atLowerCornerOf(p), Vec3.atLowerCornerOf(p).add(1, 1, 1))) return true;
        return false;
    }

    /** Quién sale: casi todos del tramo anterior al de quien llega, y alguno del suyo. */
    private EntityType<WorldNpcEntity> pick(String role, ServerPlayer near) {
        int tier = Happenings.tier(NenCapabilityProvider.get(near));
        boolean strong = role.equals("lead") || kind != SquadKind.DETAIL && role.equals("post") && level.random.nextInt(2) == 0;
        return Happenings.foe(strong ? tier : Math.max(0, tier - 1), level.random);
    }

    // ── Un tick ───────────────────────────────────────────────────────────────

    /** False cuando ya no queda nada que apuntar. */
    boolean tick() {
        long time = level.getGameTime();
        if (stage == Stage.FAR) return time % 10 != 0 || approach();
        for (Soldier s : soldiers) if (s.npc != null && s.npc.isRemoved() && s.npc.getRemovalReason() != Entity.RemovalReason.KILLED && !s.down) return pack();
        if (time % 20 == 0) {
            double near = Double.MAX_VALUE;
            for (ServerPlayer p : level.players()) if (p.isAlive() && !p.isSpectator()) near = Math.min(near, farFrom(p));
            if (near > NenConfig.COMMON.squadSee.get() + 32) return pack();
            if (stage == Stage.WON && (left -= 20) <= 0) return pack();
        }
        leave();
        if (time % 10 == 0 && keeper != null) stash.shimmer(keeper::set, p -> worthFor(p, worth));
        if (stage == Stage.WON) return true;
        fight(time);
        if (soldiers.stream().allMatch(s -> s.down)) won();
        return true;
    }

    /** Todavía no está montado: al ver el terreno se busca un sitio, desde lejos se ve el humo, y de cerca se monta. */
    private boolean approach() {
        ServerPlayer near = null;
        double far = Double.MAX_VALUE;
        for (ServerPlayer p : level.players()) if (Camps.canFind(p) && farFrom(p) < far) {
            far = farFrom(p);
            near = p;
        }
        if (near == null || level.getDifficulty() == Difficulty.PEACEFUL) return true;
        if (!placed) {
            Boolean fits = settle();
            if (fits == null) return true;
            if (!fits) {
                Camps.of(level.getServer()).skip(this);
                return false;
            }
        }
        if (far <= NenConfig.COMMON.squadSee.get() && level.isPositionEntityTicking(at) && Camps.hasRoom(near, this)) appear(near);
        else for (ServerPlayer p : level.players()) if (farFrom(p) < 256) level.sendParticles(p, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, at.getX() + 0.5, at.getY() + 2.5, at.getZ() + 0.5, 0, 0, 0.07, 0, 1);
        return true;
    }

    // ── Ganarlo ───────────────────────────────────────────────────────────────

    private void won() {
        stage = Stage.WON;
        left = NenConfig.COMMON.squadStay.get() * 20;
        stash.mend(Blocks.CHEST.defaultBlockState());
        BlockPos chest = stash.chest;
        if (chest != null) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, chest.getX() + 0.5, chest.getY() + 1, chest.getZ() + 0.5, 12, 0.4, 0.3, 0.4, 0);
        for (ServerPlayer p : level.players()) {
            if (farFrom(p) > 64) continue;
            p.sendSystemMessage(tr("won", tr(kind.id)));
            p.playNotifySound(ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 0.5F, 1.2F);
            if (kind == SquadKind.COMPANY) Happenings.say(p, Talk.Word.GOOD);
        }
        Camps.of(level.getServer()).finish(this);
    }

    /** Alguien va a abrir o a romper el cofre: es ahora cuando se llena. Sin haberlos vencido, la mitad. */
    void opens(ServerPlayer p, BlockPos pos) {
        if (!stash.isWaiting(pos)) return;
        stash.fill(p, kind.spoil, worthFor(p, worth) * (stage == Stage.WON ? 1.0 : NenConfig.COMMON.squadStolen.get()));
        if (stage != Stage.WON) p.displayClientMessage(tr("stolen"), true);
    }

    // ── Recogerlo ─────────────────────────────────────────────────────────────

    /** Se recoge. Devuelve false si ya no va a volver. */
    private boolean pack() {
        clean();
        boolean over = stage == Stage.WON;
        stage = Stage.FAR;
        return !over;
    }

    void clean() {
        dismiss();
        if (keeper == null) return;
        // Un cofre con algo dentro se queda: lo que has ganado, o lo que hayas guardado, no se pierde.
        for (BlockPos p : new BlockPos[] {stash.chest, stash.veiled}) if (p != null && level.getBlockEntity(p) instanceof ChestBlockEntity box && !box.isEmpty()) keeper.forget(p);
        keeper.fade();
        keeper = null;
        for (BlockPos p : lawn) if (level.getBlockState(p).is(Blocks.DIRT)) level.setBlockAndUpdate(p, Blocks.GRASS_BLOCK.defaultBlockState());
    }
}
