package com.myhunterxh.squad;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * El bosque de bestias: animales a los que se les ha despertado el aura, cada uno en su sitio, y una alfa en la madriguera. No se entienden
 * entre ellos: el que te ve, ataca. Se ponen de uno en uno, según te acercas.
 */
public final class Herd implements Ground {

    /** A cuántos bloques de alguien sale uno, y a cuántos se quita. */
    private static final int SHOW = 44, HIDE = 80;
    /** Los de fuera se alejan de su sitio hasta aquí. La alfa apenas sale de la suya. */
    private static final int ROAM = 12, DEN = 7;

    private static final List<EntityType<? extends PathfinderMob>> LESSER = List.of(EntityType.WOLF, EntityType.SPIDER, EntityType.PIG, EntityType.WOLF, EntityType.POLAR_BEAR);
    private static final List<EntityType<? extends PathfinderMob>> ALPHAS = List.of(EntityType.RAVAGER, EntityType.POLAR_BEAR, EntityType.SPIDER, EntityType.WOLF);

    private final class Beast {
        final int index;
        final boolean alpha;
        final BlockPos spot;
        final EntityType<? extends PathfinderMob> type;
        final double scale;
        @Nullable PathfinderMob mob;

        Beast(int index, Layout.Post post, RandomSource random) {
            this.index = index;
            alpha = post.role().equals("alpha");
            spot = post.at();
            type = (alpha ? ALPHAS : LESSER).get(random.nextInt((alpha ? ALPHAS : LESSER).size()));
            scale = alpha ? type == EntityType.RAVAGER ? 1.3 : type == EntityType.POLAR_BEAR ? 1.7 : 2.4 : 1.15 + random.nextDouble() * 0.35;
        }

        boolean isDown() { return memory.down.contains(index); }
    }

    private final ServerLevel level;
    private final Layout layout;
    private final Memory memory;
    private final Runnable save;
    private final Stash stash;
    private final List<Beast> beasts = new ArrayList<>();

    Herd(ServerLevel level, Layout layout, Memory memory, Runnable save) {
        this.level = level;
        this.layout = layout;
        this.memory = memory;
        this.save = save;
        stash = new Stash(level);
        stash.chest = layout.chest();
        stash.veiled = layout.veiled();
        stash.taken = memory.taken;
        stash.shown = memory.shown;
        RandomSource random = RandomSource.create(layout.center().asLong() ^ memory.turn * 341873128712L);
        random.nextLong();
        for (Layout.Post post : layout.posts()) beasts.add(new Beast(beasts.size(), post, random));
    }

    @Override public Layout layout() { return layout; }
    @Override public boolean isWon() { return memory.won; }

    /** Las que hay puestas. */
    public List<PathfinderMob> standing() { return beasts.stream().filter(b -> b.mob != null && b.mob.isAlive()).map(b -> b.mob).toList(); }

    public @Nullable PathfinderMob alpha() { return beasts.stream().filter(b -> b.alpha && b.mob != null).map(b -> b.mob).findFirst().orElse(null); }

    @Override
    public boolean tick() {
        if (level.getGameTime() % 10 != 0) return true;
        ServerPlayer near = Grounds.nearest(level, layout);
        if (near == null || layout.farFrom(near) > NenConfig.COMMON.groundSee.get() + 24 || level.getDifficulty() == Difficulty.PEACEFUL) {
            clean();
            return false;
        }
        for (Beast b : beasts) {
            if (b.isDown()) continue;
            if (b.mob != null && b.mob.isRemoved() && b.mob.getRemovalReason() != Entity.RemovalReason.KILLED) b.mob = null;
            if (b.mob != null && !b.mob.isAlive()) {
                memory.down.add(b.index);
                if (b.alpha) won();
                changed();
                continue;
            }
            ServerPlayer by = closest(b.mob == null ? Vec3.atCenterOf(b.spot) : b.mob.position());
            double far = by == null ? Double.MAX_VALUE : by.position().distanceTo(b.mob == null ? Vec3.atCenterOf(b.spot) : b.mob.position());
            if (b.mob == null && far <= SHOW && level.isPositionEntityTicking(b.spot)) put(b, by);
            else if (b.mob != null && far > HIDE) {
                b.mob.discard();
                b.mob = null;
            }
        }
        if (stash.shimmer(level::setBlockAndUpdate, p -> 1.0) != null) changed();
        return true;
    }

    private @Nullable ServerPlayer closest(Vec3 at) {
        ServerPlayer best = null;
        for (ServerPlayer p : level.players()) if (Camps.canFind(p) && (best == null || p.position().distanceToSqr(at) < best.position().distanceToSqr(at))) best = p;
        return best;
    }

    private void put(Beast b, ServerPlayer by) {
        PathfinderMob m = b.type.create(level);
        if (m == null) return;
        NenConfig c = NenConfig.COMMON;
        m.moveTo(b.spot.getX() + 0.5, b.spot.getY(), b.spot.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        // A una araña podría salirle un esqueleto encima.
        if (b.type != EntityType.SPIDER) m.finalizeSpawn(level, level.getCurrentDifficultyAt(b.spot), MobSpawnType.EVENT, null);
        m.setPersistenceRequired();
        m.getPersistentData().putString(Band.TAG, layout.place().id);
        int at = NenCapabilityProvider.get(by).getHunterLevel();
        Happenings.awaken(m, b.scale, b.alpha ? at : (int) Math.round(at * c.groundBeastLevel.get()), b.alpha ? 1.0 : c.groundBeastPart.get());
        m.restrictTo(b.spot, b.alpha ? DEN : ROAM);
        b.mob = m;
        level.addFreshEntity(m);
    }

    private void won() {
        memory.won = true;
        stash.mend(layout.chestState());
        for (ServerPlayer p : level.players()) if (layout.farFrom(p) <= 32) {
            p.sendSystemMessage(Garrison.tr("won_den"));
            p.playNotifySound(ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 0.6F, 1.0F);
        }
    }

    private void changed() {
        memory.taken = stash.taken;
        memory.shown = stash.shown;
        save.run();
    }

    @Override
    public boolean opens(ServerPlayer p, BlockPos pos) {
        if (!stash.isWaiting(pos)) return false;
        stash.fill(p, layout.place().spoil, memory.won ? 1.0 : NenConfig.COMMON.squadStolen.get());
        if (!memory.won) p.displayClientMessage(Garrison.tr("stolen_den"), true);
        changed();
        return false;
    }

    @Override
    public void clean() {
        for (Beast b : beasts) if (b.mob != null) {
            if (b.mob.isAlive()) b.mob.discard();
            b.mob = null;
        }
    }
}
