package com.myhunterxh.happening;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.coliseum.ColiseumTravel;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.events.NenSpawnGate;
import com.myhunterxh.hatsu.custom.CustomHatsuCast;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.ReputationStanding;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.network.GpsTargetPacket;
import com.myhunterxh.network.HappeningPacket;
import com.myhunterxh.party.Parties;
import com.myhunterxh.story.StoryEncounters;
import com.myhunterxh.story.Tutorial;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Los sucesos en marcha: cuándo pasa uno, dónde, y a quién le toca. Uno cada vez por persona (o por grupo), nunca dos iguales
 * seguidos, y siempre en la superficie y lejos de donde alguien vive. Se puede ignorar sin perder nada.
 */
public final class Happenings {

    /** Los del grupo que estén a menos de esto comparten el suceso. */
    private static final double TOGETHER = 256;
    /** Si no hay dónde ponerlo, o no es buen momento, se vuelve a mirar al rato. */
    private static final int RETRY = 60;
    private static final String[] WINDS = {"s", "sw", "w", "nw", "n", "ne", "e", "se"};

    private static final List<Happening> NOW = new ArrayList<>();

    /** Enemigos por tramo, del principio al final. Los de una caravana son del tramo anterior al de quien llega. */
    private static final List<List<Supplier<EntityType<WorldNpcEntity>>>> FOES = List.of(
            List.of(ModWorldNpcs.MATON, ModWorldNpcs.MAFIOSO_ARMADO),
            List.of(ModWorldNpcs.DELINCUENTE_NEN),
            List.of(ModWorldNpcs.ASESINO_SUELDO, ModWorldNpcs.CARMESI_PURPURA, ModWorldNpcs.CARMESI_VERDUGO),
            List.of(ModWorldNpcs.MERCENARIO_ELITE, ModWorldNpcs.CAZADOR_RENEGADO, ModWorldNpcs.SOLDADO_PELIGROSO),
            List.of(ModWorldNpcs.GUARDIA_REAL));

    private Happenings() {}

    // ── Quién sale ────────────────────────────────────────────────────────────

    /** El tramo de alguien según su rango: 1 con la licencia recién sacada, 4 desde las tres estrellas. */
    public static int tier(INenCapability cap) {
        return Math.clamp(cap.getHunterRank().ordinal() - HunterRank.HUNTER.ordinal() + 1, 1, FOES.size() - 1);
    }

    public static EntityType<WorldNpcEntity> foe(int tier, RandomSource random) {
        List<Supplier<EntityType<WorldNpcEntity>>> of = FOES.get(tier);
        return of.get(random.nextInt(of.size())).get();
    }

    // ── Preguntar ─────────────────────────────────────────────────────────────

    /** El suceso que tiene apuntado, o null. */
    public static @Nullable Happening of(ServerPlayer p) {
        for (Happening h : NOW) if (h.isFor(p)) return h;
        return null;
    }

    private static @Nullable Caravan caravanOf(Entity merchant) {
        for (Happening h : NOW) if (h instanceof Caravan c && c.isMerchant(merchant)) return c;
        return null;
    }

    /** ¿Lleva una caravana? Mientras la asaltan no atiende; después, hace precio. */
    public static boolean isMerchant(Entity e) { return caravanOf(e) != null; }

    public static boolean isSaved(Entity merchant) {
        Caravan c = caravanOf(merchant);
        return c != null && c.isSaved();
    }

    /** ¿Tiene al lado a un comerciante al que ha salvado? */
    public static boolean canBargain(ServerPlayer p) {
        for (Happening h : NOW) if (h instanceof Caravan c && c.isSaved() && c.at().closerToCenterThan(p.position(), 24)) return true;
        return false;
    }

    /** El nivel con el que pelea una presa enorme; 0 si esa no lo es. */
    public static int giantLevel(Entity e) { return GiantPrey.levelOf(e); }

    /** A un animal corriente se le despierta el aura. {@code part}: qué parte de la fuerza de una presa enorme tiene. */
    public static void awaken(PathfinderMob m, double scale, int level, double part) { GiantPrey.tune(m, scale, Math.clamp(level, 1, 100), part); }

    /** Lo que quita un mordisco de una presa enorme de ese nivel. */
    public static float giantDamage(int level) { return GiantPrey.damage(level); }

    // ── Empezar ───────────────────────────────────────────────────────────────

    private static Happening make(HappeningKind kind, ServerLevel level, BlockPos at, boolean exact, List<UUID> takers) {
        return switch (kind) {
            case PREY -> new GiantPrey(level, at, exact, takers);
            case CARAVAN -> new Caravan(level, at, exact, takers);
            case WANTED -> new Bounty(level, at, exact, takers);
            case ROCK -> new FallenRock(level, at, exact, takers);
        };
    }

    /** Empieza uno para él y para quien vaya con él. Con {@code kind} null, el que toque. Null si no hay sitio o ya hay otro. */
    public static @Nullable Happening start(ServerPlayer p, @Nullable HappeningKind kind) {
        INenCapability cap = NenCapabilityProvider.get(p);
        BlockPos at = of(p) != null ? null : spot(p.serverLevel(), p.blockPosition(), p.getRandom());
        return at == null ? null : open(p, kind == null ? pick(cap.talk().last(), p) : kind, at, false);
    }

    /** Lo mismo en un sitio concreto. Con {@code exact}, justo ahí, sin buscarle suelo. */
    public static Happening open(ServerPlayer p, HappeningKind kind, BlockPos at, boolean exact) {
        List<ServerPlayer> all = new ArrayList<>(Parties.near(p, TOGETHER));
        all.removeIf(o -> of(o) != null);
        all.add(p);
        Happening h = make(kind, p.serverLevel(), at, exact, all.stream().map(Entity::getUUID).toList());
        NOW.add(h);
        for (ServerPlayer o : all) {
            Talk talk = NenCapabilityProvider.get(o).talk();
            talk.setLast(kind);
            talk.setWait(NenConfig.COMMON.happenEvery.get() * 60);
            tell(o, h);
            sync(o);
        }
        return h;
    }

    /** Recoge el que tenga, sin que haya acabado ni bien ni mal. */
    public static void drop(ServerPlayer p) {
        Happening old = of(p);
        if (old == null) return;
        old.clean();
        NOW.remove(old);
        old.sync();
    }

    /** Quita el que tenga y le pone ese a unos pasos por delante. Para probar. */
    public static Happening summon(ServerPlayer p, HappeningKind kind) {
        drop(p);
        Vec3 ahead = p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(28));
        return open(p, kind, BlockPos.containing(ahead), false);
    }

    private static HappeningKind pick(@Nullable HappeningKind last, ServerPlayer p) {
        if (p.level().getDifficulty() == Difficulty.PEACEFUL) return HappeningKind.ROCK; // sin enemigos no hay asalto, ni presa, ni nadie a quien buscar
        List<HappeningKind> can = new ArrayList<>(List.of(HappeningKind.values()));
        can.remove(last);
        return can.get(p.getRandom().nextInt(can.size()));
    }

    /** Un sitio a la distancia de siempre, en tierra y lejos de donde alguien vive. No carga ningún trozo del mundo. */
    private static @Nullable BlockPos spot(ServerLevel level, BlockPos from, RandomSource random) {
        double min = NenConfig.COMMON.happenFrom.get(), max = Math.max(min, NenConfig.COMMON.happenTo.get());
        for (int i = 0; i < 24; i++) {
            double a = random.nextDouble() * Math.PI * 2, d = min + random.nextDouble() * (max - min);
            BlockPos at = BlockPos.containing(from.getX() + Math.cos(a) * d, from.getY(), from.getZ() + Math.sin(a) * d);
            Holder<Biome> biome = level.getUncachedNoiseBiome(QuartPos.fromBlock(at.getX()), QuartPos.fromBlock(level.getSeaLevel()), QuartPos.fromBlock(at.getZ()));
            if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER) || !level.getWorldBorder().isWithinBounds(at) || NenSpawnGate.isHome(level, at)) continue;
            return at;
        }
        return null;
    }

    /** ¿Es buen momento? En la superficie, en paz y sin nada a medias. */
    private static boolean isIdle(ServerPlayer p, INenCapability cap) {
        return p.isAlive() && !p.isSpectator() && of(p) == null && !CustomHatsuCast.isInCombat(cap) && !StoryEncounters.isFighting(p)
                && !BossArena.isInFight(p.getUUID()) && !ColiseumTravel.isInside(p)
                && p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()) - p.getY() < 10;
    }

    static void tick(MinecraftServer server) {
        for (Happening h : List.copyOf(NOW)) {
            if (h.tick()) continue;
            NOW.remove(h);
            h.sync();
        }
        if (server.getTickCount() % 20 != 0 || !NenConfig.COMMON.happenOn.get()) return;
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) if (p.level().dimension() == Level.OVERWORLD) second(p);
    }

    /** Un segundo más en la superficie del mundo: cuenta para el siguiente. */
    static void second(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!cap.isExamCompleted()) return;
        Talk talk = cap.talk();
        if (talk.waits() < 0) talk.setWait(NenConfig.COMMON.happenEvery.get() * 60);
        else if (talk.waits() > 0) talk.setWait(talk.waits() - 1);
        else if (!isIdle(p, cap) || start(p, null) == null) talk.setWait(RETRY);
    }

    static void clear() {
        for (Happening h : NOW) h.clean();
        NOW.clear();
    }

    // ── Contarlo ──────────────────────────────────────────────────────────────

    /** Hacia dónde cae un sitio, en ocho rumbos. */
    public static String wind(BlockPos from, BlockPos to) {
        double yaw = Math.toDegrees(Math.atan2(-(to.getX() - from.getX()), to.getZ() - from.getZ())); // 0 = sur, 90 = oeste
        return WINDS[Math.floorMod((int) Math.round(yaw / 45), 8)];
    }

    private static void tell(ServerPlayer p, Happening h) {
        long far = Math.round(Math.sqrt(p.blockPosition().distSqr(h.at().atY(p.getBlockY()))));
        Component mark = HappeningKind.tr("mark").copy().withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/suceso")));
        p.sendSystemMessage(HappeningKind.tr(h.kind.id + ".news", HappeningKind.tr("wind." + wind(p.blockPosition(), h.at())), far).copy().append(" ").append(mark));
        Tutorial.once(p, "happening", "tutorial.myhunterxh.happening");
    }

    /** Pone la brújula hacia el suceso. False si no hay ninguno, o está en otro mundo. */
    public static boolean guide(ServerPlayer p) {
        Happening h = of(p);
        if (h == null || h.level != p.level()) {
            p.sendSystemMessage(HappeningKind.tr("none"));
            return false;
        }
        PacketDistributor.sendToPlayer(p, new GpsTargetPacket(h.at(), false, "happening.myhunterxh." + h.kind.id));
        return true;
    }

    static void sync(ServerPlayer p) {
        Happening h = of(p);
        PacketDistributor.sendToPlayer(p, h == null ? HappeningPacket.NONE : new HappeningPacket(h.kind.id, h.at(), h.seconds(), h.isSettled()));
    }

    // ── Lo que se gana y lo que se dice ───────────────────────────────────────

    /** Paga como un encargo de caza por {@code times}. */
    static void pay(ServerPlayer p, double times, boolean xp) {
        INenCapability cap = NenCapabilityProvider.get(p);
        Missions.Pay pay = Missions.pay(cap, "caza", "");
        int before = cap.getReputationAssociation(), learnt = xp ? (int) Math.round(pay.xp() * times) : 0, jenny = (int) Math.round(pay.jenny() * times),
                fame = (int) Math.round(pay.reputation() * times);
        cap.addHunterXP(learnt);
        cap.addJenny(jenny);
        cap.addReputationAssociation(fame);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(p);
        p.sendSystemMessage(xp ? HappeningKind.tr("paid_xp", learnt, jenny, fame) : HappeningKind.tr("paid", jenny, fame));
        ReputationStanding.announceIfChanged(p, before, cap.getReputationAssociation());
    }

    /** Desde ahora se dice eso de él. Solo se le cuenta cuando cambia. */
    public static void say(ServerPlayer p, Talk.Word word) {
        INenCapability cap = NenCapabilityProvider.get(p);
        long now = p.level().getGameTime();
        boolean news = cap.talk().word(now) != word;
        cap.talk().say(word, now);
        NenCapabilityProvider.sync(p);
        if (news && word != Talk.Word.NONE) p.sendSystemMessage(HappeningKind.tr("word." + word.name().toLowerCase(java.util.Locale.ROOT)));
    }
}
