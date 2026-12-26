package com.myhunterxh.squad;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.AbstractNenNpc.Posture;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.events.NenSpawnGate;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.happening.Talk;
import com.myhunterxh.nen.RivalSheet.Verdict;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.in.Unseen;
import com.myhunterxh.nen.system.FoeGrowth;
import com.myhunterxh.nen.system.MobMinds;
import com.myhunterxh.nen.system.RivalSheets;
import com.myhunterxh.nen.technique.ZetsuHandler;
import com.myhunterxh.story.BlockKeeper;
import com.myhunterxh.story.Tutorial;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import com.myhunterxh.worldgen.site.CampPlans;
import com.myhunterxh.worldgen.site.SitePen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.player.Player;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Un campamento. Lejos es solo un sitio apuntado; al acercarse alguien se monta sobre el terreno que haya y al irse se recoge, sin dejar
 * nada. Quien ha caído no vuelve aunque te alejes. Mientras nadie da la voz, cada cual sigue a lo suyo: se puede vaciar el cofre en Zetsu, o ir
 * tumbándolos de uno en uno. Cuando la dan, pelean por turnos ({@link #waits}).
 */
public final class Camp {

    /** En los datos de su gente: si vuelve del disco, su campamento ya no existe y no entra. */
    static final String TAG = "SquadOf";
    private static final ResourceLocation LED = MyHunterXH.id("squad_led"), CHIEF = MyHunterXH.id("squad_chief");

    enum Stage { FAR, HERE, WON }

    /** Alguien del grupo: qué hace, dónde está su sitio y si sigue en pie. */
    static final class Soldier {
        final String role;
        final BlockPos spot;
        final EntityType<WorldNpcEntity> type;
        Vec3 look = Vec3.ZERO;
        @Nullable WorldNpcEntity npc;
        boolean down, awake, strikes;
        /** Ticks que faltan para que dé la voz, y los que lleva sin ver a su objetivo. */
        int shout, blind;

        Soldier(String role, BlockPos spot, EntityType<WorldNpcEntity> type) {
            this.role = role;
            this.spot = spot;
            this.type = type;
        }

        boolean leads() { return role.equals("lead"); }
        boolean watches() { return role.equals("watch"); }
        /** No se mueve de su sitio mientras no pase nada. */
        boolean isStill() { return !role.equals("walk"); }
        boolean stands() { return !down && npc != null && npc.isAlive(); }
    }

    final long key, turn;
    final SquadKind kind;
    private final ServerLevel level;
    private final CampPlans.Cloth cloth;
    private final Rotation facing;
    /** El suelo bajo la hoguera. Hasta que se mira el terreno, solo vale para medir distancias. */
    private BlockPos at;
    boolean placed;
    private Stage stage = Stage.FAR;
    private int left;

    private final List<Soldier> soldiers = new ArrayList<>();
    private final List<WorldNpcEntity> leaving = new ArrayList<>();
    private @Nullable BlockKeeper keeper;
    private @Nullable BlockPos chest, veiled;
    /** Hierba que queda debajo de algo: a oscuras se vuelve tierra, y al recoger hay que devolverla. */
    private final List<BlockPos> lawn = new ArrayList<>();
    private boolean taken, shown;
    /** Ya saben que hay alguien. */
    private boolean alarm;
    private int quiet;
    /** Lo que vale el botín según lo difícil que era al llegar. Negativo: aún no se ha montado nunca. */
    private double worth = -1;

    Camp(long key, long turn, SquadKind kind, ServerLevel level, BlockPos at, RandomSource random, @Nullable Rotation facing) {
        this.key = key;
        this.turn = turn;
        this.kind = kind;
        this.level = level;
        this.at = at;
        cloth = CampPlans.CLOTHS[random.nextInt(CampPlans.CLOTHS.length)];
        this.facing = facing != null ? facing : Rotation.getRandom(random);
    }

    // ── Preguntar ─────────────────────────────────────────────────────────────

    public BlockPos at() { return at; }
    public SquadKind kind() { return kind; }
    public boolean isHere() { return stage != Stage.FAR; }
    public boolean isWon() { return stage == Stage.WON; }
    public boolean isAlarmed() { return alarm; }
    public @Nullable BlockPos chest() { return chest; }
    public @Nullable BlockPos veiled() { return veiled; }
    boolean isTouched() { return taken || soldiers.stream().anyMatch(s -> s.down); }
    double farFrom(Entity e) { return Math.hypot(e.getX() - at.getX() - 0.5, e.getZ() - at.getZ() - 0.5); }

    /** Los que siguen en pie. */
    public List<WorldNpcEntity> standing() { return soldiers.stream().filter(Soldier::stands).map(s -> s.npc).toList(); }

    private @Nullable Soldier of(Entity e) {
        for (Soldier s : soldiers) if (s.npc == e) return s;
        return null;
    }

    /** ¿Le toca esperar? Solo unos pocos atacan a la vez; el resto rodea. */
    public boolean waits(WorldNpcEntity npc) {
        Soldier s = of(npc);
        return s != null && !s.strikes && !s.watches() && npc.getTarget() != null && !MobMinds.isHeld(npc);
    }

    /** Lo que mira quien está quieto en su sitio, o null si ahora no le toca estarse quieto. */
    public @Nullable Vec3 restsLookingAt(WorldNpcEntity npc) {
        Soldier s = of(npc);
        return s == null || !s.isStill() || s.awake || npc.getTarget() != null || npc.position().distanceToSqr(Vec3.atBottomCenterOf(s.spot)) > 2.25 ? null : s.look;
    }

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
                Soldier s = new Soldier(entity, turned(x, z).atY(own(x, z) + y), pick(entity, near));
                Vec3 to = entity.equals("fire") ? new Vec3(at.getX() + 0.5, at.getY() + 1.4, at.getZ() + 0.5)
                        : Vec3.atCenterOf(s.spot).add(Vec3.directionFromRotation(0, yaw + 90.0F * facing.ordinal()).scale(8)).add(0, 0.6, 0);
                s.look = to;
                posts.add(s);
            }

            @Override
            public void chest(int x, int y, int z, String side, SitePen.Loot loot) {
                BlockPos p = turned(x, z).atY(own(x, z) + 1);
                if (loot == SitePen.Loot.VEILED) {
                    veiled = p;
                    return;
                }
                chest = p;
                plan.put(p, IslandSitePiece.state("chest[facing=" + side + "]").rotate(facing));
            }
        }), (x, z) -> base[0] = floors.get(BlockPos.asLong(x, 0, z)), cloth);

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
        for (Soldier s : soldiers) if (!s.down) spawn(s, near);
        if (worth < 0) worth = worth(verdict(near));
        alarm = false;
        quiet = 0;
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

    private void spawn(Soldier s, ServerPlayer near) {
        WorldNpcEntity e = s.type.create(level);
        if (e == null) return;
        Vec3 at = Vec3.atBottomCenterOf(s.spot);
        float yaw = (float) Math.toDegrees(Math.atan2(-(s.look.x - at.x), s.look.z - at.z));
        e.moveTo(at.x, at.y, at.z, yaw, 0);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(s.spot), MobSpawnType.EVENT, null);
        e.setYHeadRot(yaw);
        e.setYBodyRot(yaw);
        e.setPersistenceRequired();
        e.getPersistentData().putString(TAG, kind.id);
        // A quién van lo decide el campamento, no cada uno por su cuenta.
        e.targetSelector.removeAllGoals(g -> true);
        if (s.watches()) { // desde arriba, todos disparan
            e.goalSelector.removeAllGoals(g -> g instanceof MeleeAttackGoal || g instanceof RangedAttackGoal);
            e.goalSelector.addGoal(3, new RangedAttackGoal(e, 0.0, 40, 24.0F));
        }
        FoeGrowth.meet(e, near);
        NenConfig c = NenConfig.COMMON;
        if (s.leads()) {
            more(e, CHIEF, c.squadChiefHealth.get(), c.squadChiefDamage.get());
            e.setCustomName(tr("chief", e.getType().getDescription()));
            e.setCustomNameVisible(true);
        } else if (isLed()) more(e, LED, 1.0, c.squadLedDamage.get());
        e.setHealth(e.getMaxHealth());
        s.npc = e;
        s.awake = s.strikes = false;
        s.shout = s.blind = 0;
        rest(s);
        e.setSquad(this);
        level.addFreshEntity(e);
    }

    private static void more(LivingEntity e, ResourceLocation id, double health, double damage) {
        AttributeInstance h = e.getAttribute(Attributes.MAX_HEALTH), d = e.getAttribute(Attributes.ATTACK_DAMAGE);
        if (h != null) h.addOrReplacePermanentModifier(new AttributeModifier(id, health - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        if (d != null) d.addOrReplacePermanentModifier(new AttributeModifier(id, damage - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** ¿Sigue en pie quien manda? */
    public boolean isLed() {
        for (Soldier s : soldiers) if (s.leads()) return !s.down;
        return false;
    }

    /** Lo que vale el botín según lo difícil que era. */
    public static double worth(Verdict v) {
        double low = NenConfig.COMMON.squadWorthLow.get(), high = NenConfig.COMMON.squadWorthHigh.get();
        return low + (high - low) * v.ordinal() / (Verdict.values().length - 1);
    }

    /** Lo difícil que es ahora mismo este grupo para él. */
    public Verdict verdict(Player p) { return RivalSheets.group(p, standing()); }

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
        if (time % 10 == 0) shimmer();
        if (stage == Stage.WON) return true;
        for (Soldier s : soldiers) {
            if (!s.down && s.npc != null && !s.npc.isAlive()) fell(s);
            if (s.shout > 0 && s.stands() && --s.shout == 0) raise();
        }
        if (time % 5 == 0) senses();
        if (time % 10 == 0) turns();
        if (time % 20 == 0) second();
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

    // ── Verte ─────────────────────────────────────────────────────────────────

    /** ¿Lo nota? Sin la voz dada, solo si lo tiene delante; con ella, lo buscan. En Zetsu hay que estar casi encima. */
    private boolean notices(Soldier s, Player p) {
        WorldNpcEntity e = s.npc;
        if (e == null || !p.canBeSeenAsEnemy() || p.isCreative()) return false;
        NenConfig c = NenConfig.COMMON;
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        boolean zetsu = cap != null && ZetsuHandler.isSuppressed(cap);
        double sight = (zetsu ? c.squadSightZetsu.get() : c.squadSight.get()) * (alarm ? 2.0 : p.isCrouching() ? 0.6 : 1.0) * (p.isInvisible() ? 0.3 : 1.0);
        double far = e.distanceTo(p);
        if (far > sight) return false;
        if (alarm && !zetsu) return true;
        Vec3 to = p.getEyePosition().subtract(e.getEyePosition()).normalize();
        return (alarm || far < 2 || to.dot(Vec3.directionFromRotation(0, e.getYHeadRot())) > 0.25) && e.hasLineOfSight(p);
    }

    private void senses() {
        for (Soldier s : soldiers) {
            if (!s.stands() || MobMinds.isHeld(s.npc)) continue;
            LivingEntity now = s.npc.getTarget();
            if (now != null) {
                boolean seen = !(now instanceof Player p) || notices(s, p) || p.canBeSeenAsEnemy() && s.npc.distanceTo(p) < 16 && s.npc.hasLineOfSight(p);
                s.blind = seen ? 0 : s.blind + 5;
                if (now.isAlive() && s.blind < 160 && farFrom(now) < NenConfig.COMMON.squadLeash.get()) continue;
                s.npc.setTarget(null);
                s.blind = 0;
            }
            ServerPlayer best = null;
            for (ServerPlayer p : level.players()) if (farFrom(p) < NenConfig.COMMON.squadLeash.get() && notices(s, p) && (best == null || s.npc.distanceToSqr(p) < s.npc.distanceToSqr(best))) best = p;
            if (best != null) wake(s, best);
        }
    }

    /** Se ha dado cuenta. Tarda un poco en avisar: si cae antes, los demás no se enteran. */
    private void wake(Soldier s, @Nullable LivingEntity who) {
        WorldNpcEntity e = s.npc;
        if (e == null) return;
        if (!s.awake) {
            s.awake = true;
            e.setPosture(Posture.NONE);
            e.clearRestriction();
            if (!alarm) {
                s.shout = NenConfig.COMMON.squadShout.get();
                level.sendParticles(ParticleTypes.ANGRY_VILLAGER, e.getX(), e.getY() + e.getBbHeight() + 0.3, e.getZ(), 1, 0, 0, 0, 0);
                level.playSound(null, e.blockPosition(), ModSounds.vanilla("entity.vindicator.ambient"), SoundSource.HOSTILE, 0.8F, 1.2F);
                if (s.shout <= 0) raise();
            }
        }
        if (who != null && !MobMinds.isHeld(e)) e.setTarget(who);
    }

    /** La voz: desde ahora van todos. */
    private void raise() {
        if (alarm) return;
        alarm = true;
        quiet = 0;
        level.playSound(null, at, ModSounds.vanilla("item.goat_horn.sound.2"), SoundSource.HOSTILE, 1.2F, 1.1F);
        for (Soldier s : soldiers) if (s.stands()) {
            wake(s, null);
            s.shout = 0;
        }
        for (ServerPlayer p : level.players()) if (farFrom(p) < NenConfig.COMMON.squadLeash.get()) p.displayClientMessage(tr("alarm"), true);
        senses();
    }

    /** Le han dado: ya sabe que hay alguien, lo vea o no. */
    void hurt(WorldNpcEntity npc, @Nullable LivingEntity by) {
        Soldier s = of(npc);
        if (s == null || s.down || stage != Stage.HERE || by != null && by == npc) return;
        wake(s, by != null && of(by) == null && !(by instanceof Player p && !p.canBeSeenAsEnemy()) ? by : null);
        yields();
    }

    private void fell(Soldier s) {
        s.down = true;
        WorldNpcEntity e = s.npc;
        if (e == null) return;
        // Quien lo ve caer se entera.
        for (Soldier o : soldiers) if (o.stands() && !o.awake && o.npc.distanceTo(e) < 10 && o.npc.hasLineOfSight(e)) wake(o, e.getLastHurtByMob());
        if (s.leads()) for (Soldier o : soldiers) if (o.stands()) for (var a : List.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE)) {
            AttributeInstance it = o.npc.getAttribute(a);
            if (it != null) it.removeModifier(LED);
        }
        yields();
    }

    /** Sin nadie que los mande, quien va por debajo de media vida suelta las armas. */
    private void yields() {
        if (!kind.isLed() || isLed()) return;
        boolean any = false;
        for (Soldier s : soldiers) {
            if (!s.stands() || s.npc.getHealth() > s.npc.getMaxHealth() * NenConfig.COMMON.squadYield.get()) continue;
            WorldNpcEntity e = s.npc;
            s.down = any = true;
            e.setSquad(null);
            e.setTarget(null);
            e.setPosture(Posture.NONE);
            e.goalSelector.removeAllGoals(g -> true);
            level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY(0.8), e.getZ(), 6, 0.2, 0.2, 0.2, 0.02);
            Vec3 out = e.position().subtract(Vec3.atCenterOf(at)).multiply(1, 0, 1).normalize().scale(24).add(e.position());
            e.getNavigation().moveTo(out.x, out.y, out.z, 1.4);
            e.getPersistentData().putInt("SquadLeft", 100);
            leaving.add(e);
        }
        if (any) for (ServerPlayer p : level.players()) if (farFrom(p) < 48) p.displayClientMessage(tr("yield"), true);
    }

    private void leave() {
        leaving.removeIf(e -> {
            int t = e.getPersistentData().getInt("SquadLeft") - 1;
            e.getPersistentData().putInt("SquadLeft", t);
            if (t > 0 && !e.isRemoved()) return false;
            poof(e);
            return true;
        });
    }

    private void poof(Entity e) {
        if (e.isRemoved()) return;
        if (e.isAlive()) level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY(0.5), e.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
        e.discard();
    }

    // ── Pelear por turnos ─────────────────────────────────────────────────────

    /** Quién ataca ahora: los más cercanos, y quien ya estaba en ello tiene preferencia. Quien manda espera a que haya caído la mitad. */
    private void turns() {
        Set<LivingEntity> targets = new LinkedHashSet<>();
        for (Soldier s : soldiers) if (s.stands() && s.npc.getTarget() != null) targets.add(s.npc.getTarget());
        long up = soldiers.stream().filter(Soldier::stands).count();
        for (LivingEntity target : targets) {
            int close = NenConfig.COMMON.squadClose.get(), ranged = NenConfig.COMMON.squadRanged.get();
            List<Soldier> on = new ArrayList<>(soldiers.stream().filter(s -> s.stands() && !s.watches() && s.npc.getTarget() == target).toList());
            on.sort(Comparator.comparingDouble(s -> s.npc.distanceTo(target) - (s.strikes ? 3 : 0)
                    + (s.leads() && up * 2 > soldiers.size() && s.npc.getHealth() >= s.npc.getMaxHealth() ? 1000 : 0)));
            for (Soldier s : on) s.strikes = s.npc.shoots() ? ranged-- > 0 : close-- > 0;
        }
    }

    // ── Volver a lo suyo ──────────────────────────────────────────────────────

    private void rest(Soldier s) {
        WorldNpcEntity e = s.npc;
        if (e == null) return;
        sit(s);
        e.restrictTo(s.spot, s.isStill() ? 1 : 7);
    }

    /** Al fuego se sientan cuando ya han llegado, no por el camino. */
    private static void sit(Soldier s) {
        if (s.npc != null) s.npc.setPosture(s.role.equals("fire") && s.npc.position().distanceToSqr(Vec3.atBottomCenterOf(s.spot)) < 2.25 ? Posture.SIT : Posture.NONE);
    }

    private void second() {
        boolean busy = false;
        for (Soldier s : soldiers) busy |= s.stands() && (s.npc.getTarget() != null || s.shout > 0);
        quiet = busy ? 0 : quiet + 1;
        if (quiet == 15) { // nadie a la vista: se dan por vencidos y vuelven
            alarm = false;
            for (Soldier s : soldiers) if (s.stands()) {
                s.awake = s.strikes = false;
                s.npc.setHealth(s.npc.getMaxHealth());
                rest(s);
            }
        }
        if (busy) return;
        for (Soldier s : soldiers) {
            if (!s.stands() || s.awake || s.watches() || s.npc.getNavigation().isInProgress()) continue;
            Vec3 home = Vec3.atBottomCenterOf(s.spot);
            double off = s.npc.position().distanceTo(home);
            sit(s);
            if (off > (s.isStill() ? 1.4 : 9)) s.npc.getNavigation().moveTo(home.x, home.y, home.z, 0.8);
        }
    }

    // ── Ganarlo ───────────────────────────────────────────────────────────────

    private void won() {
        stage = Stage.WON;
        left = NenConfig.COMMON.squadStay.get() * 20;
        if (chest != null && !taken && !level.getBlockState(chest).is(Blocks.CHEST) && level.getBlockState(chest).canBeReplaced()) level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState()); // un Hatsu se lo ha llevado por delante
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
        if (taken || !pos.equals(chest) || !(level.getBlockEntity(pos) instanceof ChestBlockEntity box)) return;
        taken = true;
        Spoils.fill(box, kind.spoil, worthFor(p) * (stage == Stage.WON ? 1.0 : NenConfig.COMMON.squadStolen.get()), NenCapabilityProvider.get(p), level.random);
        if (stage != Stage.WON) p.displayClientMessage(tr("stolen"), true);
    }

    /** Lo que era al llegar o lo que sería ahora, lo que valga menos: quitarse la armadura un momento no hace el botín mejor. */
    private double worthFor(Player p) {
        List<WorldNpcEntity> all = soldiers.stream().map(s -> s.npc).filter(Objects::nonNull).toList();
        return all.size() < soldiers.size() ? worth : Math.min(worth, worth(RivalSheets.verdictFor(RivalSheets.groupRatio(p, all, true))));
    }

    /** Lo escondido con In: solo le brilla a quien mira con Gyo o con En, y aparece al acercarse a tocarlo. */
    private void shimmer() {
        if (veiled == null || shown) return;
        Vec3 c = Vec3.atCenterOf(veiled);
        for (ServerPlayer p : level.players()) {
            double far = p.getEyePosition().distanceTo(c);
            if (far > 16 || !Unseen.looks(p)) continue;
            level.sendParticles(p, ParticleTypes.WITCH, false, c.x, c.y, c.z, 6, 0.35, 0.3, 0.35, 0);
            level.sendParticles(p, ParticleTypes.END_ROD, false, c.x, c.y, c.z, 1, 0.3, 0.3, 0.3, 0.01);
            if (far > 3.5) continue;
            shown = true;
            if (keeper != null) keeper.set(veiled, Blocks.CHEST.defaultBlockState());
            if (level.getBlockEntity(veiled) instanceof ChestBlockEntity box) Spoils.fill(box, Spoil.VEILED, worthFor(p), NenCapabilityProvider.get(p), level.random);
            level.playSound(null, veiled, ModSounds.vanilla("block.amethyst_block.chime"), SoundSource.PLAYERS, 1.0F, 0.8F);
            p.displayClientMessage(tr("veiled"), true);
            return;
        }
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
        for (Soldier s : soldiers) if (s.npc != null) {
            poof(s.npc);
            s.npc = null;
        }
        leaving.forEach(this::poof);
        leaving.clear();
        if (keeper == null) return;
        // Un cofre con algo dentro se queda: lo que has ganado, o lo que hayas guardado, no se pierde.
        for (BlockPos p : new BlockPos[] {chest, veiled}) if (p != null && level.getBlockEntity(p) instanceof ChestBlockEntity box && !box.isEmpty()) keeper.forget(p);
        keeper.fade();
        keeper = null;
        for (BlockPos p : lawn) if (level.getBlockState(p).is(Blocks.DIRT)) level.setBlockAndUpdate(p, Blocks.GRASS_BLOCK.defaultBlockState());
    }

    static Component tr(String key, Object... args) { return Component.translatable("squad.myhunterxh." + key, args); }
}
