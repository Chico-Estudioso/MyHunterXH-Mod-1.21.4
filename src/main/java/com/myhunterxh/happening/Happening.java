package com.myhunterxh.happening;

import com.myhunterxh.common.config.NenConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Algo que pasa cerca de alguien. Mientras nadie se acerca es solo un sitio apuntado: lo que hay en él aparece al llegar y se recoge
 * al irse, así que no deja nada suelto por el mundo. Nada de esto se guarda en el disco.
 */
public abstract class Happening {

    /** En los datos de quien forma parte de un suceso: si vuelve del disco, su suceso ya pasó y no entra. */
    static final String TAG = "HappeningOf";

    enum Stage { FAR, HERE, SETTLED }

    /** Si todos se alejan esto por encima de la distancia a la que aparece, se recoge. */
    private static final int LEAVE = 32;
    /** A quien está de verdad allí cuando acaba le toca lo que dé. */
    private static final double SHARE = 64;
    /** Se acaba el tiempo con alguien peleando: aún puede terminarlo. */
    private static final int GRACE = 20 * 180;

    public final HappeningKind kind;
    protected final ServerLevel level;
    protected BlockPos at;
    private final Set<UUID> takers = new LinkedHashSet<>();
    private final List<Entity> mine = new ArrayList<>();
    /** El sitio ya está elegido con exactitud: no hay que buscarle suelo. */
    private final boolean exact;
    private Stage stage = Stage.FAR;
    private int left;

    protected Happening(HappeningKind kind, ServerLevel level, BlockPos at, boolean exact, Collection<UUID> takers) {
        this.kind = kind;
        this.level = level;
        this.at = at;
        this.exact = exact;
        this.takers.addAll(takers);
        left = NenConfig.COMMON.happenLast.get() * 60 * 20;
    }

    // ── Lo que cambia de uno a otro ───────────────────────────────────────────

    /** Llega alguien: aparece lo que haya. */
    protected abstract void appear(ServerPlayer near);

    /** Null mientras sigue; true si ha salido bien y false si no. */
    protected abstract @Nullable Boolean check();

    /** Lo que se lleva cada persona que estaba allí. */
    protected void reward(ServerPlayer p) {}

    /** Ticks que se queda lo que haya después de acabar bien. */
    protected int stay() { return 0; }

    /** ¿Se recoge si todos se alejan? */
    protected boolean packsUp() { return true; }

    /** Al recogerlo todo. */
    protected void vanish() {}

    // ── Lo que hacen todos ────────────────────────────────────────────────────

    public BlockPos at() { return at; }
    public boolean isFor(UUID id) { return takers.contains(id); }
    boolean isFor(ServerPlayer p) { return takers.contains(p.getUUID()); }
    public boolean isSettled() { return stage == Stage.SETTLED; }
    public boolean isHere() { return stage != Stage.FAR; }
    int seconds() { return Math.max(0, left / 20); }
    boolean owns(Entity e) { return mine.contains(e); }

    /** Un tick. False cuando ya no queda nada. */
    boolean tick() {
        left--;
        double see = NenConfig.COMMON.happenSee.get(), far = Double.MAX_VALUE;
        ServerPlayer near = null;
        for (ServerPlayer p : here()) {
            double d = Math.hypot(p.getX() - at.getX() - 0.5, p.getZ() - at.getZ() - 0.5);
            if (d >= far) continue;
            far = d;
            near = p;
        }
        switch (stage) {
            case FAR -> {
                if (left <= 0) return over();
                if (far > see || !level.isPositionEntityTicking(at)) return true;
                if (!exact) at = settle(level, at);
                stage = Stage.HERE;
                appear(near);
                sync();
            }
            case HERE -> {
                Boolean how = check();
                if (how != null) return finish(how);
                boolean gone = mine.stream().anyMatch(e -> e.isRemoved() && e.getRemovalReason() != Entity.RemovalReason.KILLED);
                if (packsUp() && (far > see + LEAVE || gone)) {
                    clean();
                    stage = Stage.FAR;
                } else if (left <= (packsUp() ? -GRACE : 0)) return over();
            }
            case SETTLED -> {
                if (left > 0) return true;
                clean();
                return false;
            }
        }
        return true;
    }

    /** Los que lo tienen apuntado y están en ese mundo. */
    private List<ServerPlayer> here() {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : takers) if (level.getPlayerByUUID(id) instanceof ServerPlayer p && p.isAlive() && !p.isSpectator()) out.add(p);
        return out;
    }

    private List<ServerPlayer> online() {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : takers) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null) out.add(p);
        }
        return out;
    }

    private boolean finish(boolean well) {
        for (ServerPlayer p : here()) {
            if (p.distanceToSqr(Vec3.atCenterOf(at)) > SHARE * SHARE) continue;
            p.sendSystemMessage(HappeningKind.tr(kind.id + (well ? ".won" : ".lost")));
            if (well) reward(p);
        }
        stage = Stage.SETTLED;
        left = well ? stay() : 0;
        if (left <= 0) {
            clean();
            return false;
        }
        sync();
        return true;
    }

    private boolean over() {
        clean();
        for (ServerPlayer p : online()) p.sendSystemMessage(HappeningKind.tr("over", kind.title()));
        return false;
    }

    /** Recoge a los suyos. */
    void clean() {
        for (Entity e : mine) {
            if (e.isRemoved()) continue;
            if (e.isAlive()) level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY(0.5), e.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
            e.discard();
        }
        mine.clear();
        vanish();
    }

    void sync() { for (ServerPlayer p : online()) Happenings.sync(p); }

    /** Pone a alguien suyo en el mundo. */
    protected <E extends Mob> @Nullable E place(EntityType<E> type, Vec3 pos) {
        E e = type.create(level);
        if (e == null) return null;
        e.moveTo(pos.x, pos.y, pos.z, level.random.nextFloat() * 360, 0);
        if (e instanceof com.myhunterxh.entity.WorldNpcEntity) e.finalizeSpawn(level, level.getCurrentDifficultyAt(e.blockPosition()), MobSpawnType.EVENT, null);
        e.setPersistenceRequired();
        e.getPersistentData().putString(TAG, kind.id);
        mine.add(e);
        level.addFreshEntity(e);
        return e;
    }

    /** Un sitio seco y firme cerca de ese. Ni en el agua ni en la copa de un árbol, si se puede. */
    static BlockPos settle(ServerLevel level, BlockPos want) {
        for (BlockPos.MutableBlockPos p : BlockPos.spiralAround(want, 16, Direction.EAST, Direction.SOUTH)) {
            if (!level.isLoaded(p)) continue;
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p), floor = top.below();
            BlockState ground = level.getBlockState(floor);
            if (ground.getFluidState().isEmpty() && !ground.is(BlockTags.LOGS) && ground.isFaceSturdy(level, floor, Direction.UP)) return top;
        }
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, want);
    }
}
