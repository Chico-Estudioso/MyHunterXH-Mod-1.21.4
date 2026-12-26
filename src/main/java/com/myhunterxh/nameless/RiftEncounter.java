package com.myhunterxh.nameless;

import com.myhunterxh.boss.fight.CueArea;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.nameless.NamelessShape.Rift;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.hunt.alpha.AlphaEntity;
import com.myhunterxh.hunt.alpha.AlphaKind;
import com.myhunterxh.network.BossCuePacket;
import com.myhunterxh.story.StoryEncounter;
import com.myhunterxh.story.StoryPlaces;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tres de las cuatro pruebas de una grieta: oleadas, cacería y círculo. La cuarta, el recuerdo, es un combate de jefe ({@link Rifts}). */
final class RiftEncounter extends StoryEncounter {

    /** Oleadas: cuántos en cada una; en la última, además, un eco mayor. */
    private static final int[] WAVES = {3, 4, 3};
    /** Círculo: ticks que hay que pasar dentro, lo que dura cada uno, con cuánto se avisa del siguiente y cuánto mide. */
    static final int HOLD = 45 * 20, STAY = 7 * 20, WARN = 3 * 20;
    static final double CIRCLE = 4.5;
    /** Hasta dónde se mueve el círculo desde la grieta, y a cuánto queda el siguiente. */
    private static final double REACH = 8, JUMP = 7;
    private static final int COLOR = 0xB95AFF, NEXT = 0x5FE0E8;

    final Rift rift;
    final Rifts.Trial trial;
    private final int depth;
    private int wave = -1, pause = 30;
    private AlphaEntity alpha;
    private Vec3 circle, next;
    private int held, nextAt;

    RiftEncounter(ServerPlayer p, Rift rift, Rifts.Trial trial) {
        super(p, new BlockPos(rift.x(), rift.floor(), rift.z()), "", BossEvent.BossBarColor.PURPLE);
        this.rift = rift;
        this.trial = trial;
        this.depth = rift.depth();
        barName(trial.label());
    }

    @Override protected String prefix() { return "§5[La grieta] §c"; }
    @Override protected double radius() { return 44; }
    @Override protected int maxSeconds() { return 300; }

    @Override
    protected boolean takesCompany() { return false; } // es cosa de una sola persona

    @Override
    protected void begin(ServerPlayer p) {
        NamelessTrip.title(p, trial.label().copy().withColor(COLOR), trial.text());
        level.playSound(null, center, ModSounds.vanilla("block.end_portal.spawn"), SoundSource.HOSTILE, 0.5F, 1.4F);
        if (trial == Rifts.Trial.HUNT) hunt(p);
        else if (trial == Rifts.Trial.CIRCLE) {
            circle = Vec3.atBottomCenterOf(center);
            circle = spot(p.getRandom());
            nextAt = STAY + WARN;
            show(p, circle, nextAt, COLOR);
        }
    }

    @Override
    protected void tick(ServerPlayer p) {
        switch (trial) {
            case WAVES -> waves(p);
            case HUNT -> {
                if (alpha == null || alpha.isAlive()) return;
                if (alpha.getHealth() <= 0) win(p);
                else lose(p, "Se ha marchado. Puedes volver a intentarlo.");
            }
            case CIRCLE -> hold(p);
            default -> { }
        }
    }

    private WorldNpcEntity echo(ServerPlayer p, BlockPos at, boolean greater) {
        Echoes.Kind kind = Echoes.Kind.any(p.getRandom());
        WorldNpcEntity foe = foe(p, kind.type(), at, "");
        if (foe != null) Echoes.make(foe, kind, depth, greater);
        return foe;
    }

    // ── Oleadas ───────────────────────────────────────────────────────────────

    private void waves(ServerPlayer p) {
        if (foesLeft() > 0 || --pause > 0) return;
        if (++wave >= WAVES.length) {
            win(p);
            return;
        }
        newWave();
        int n = WAVES[wave];
        for (int i = 0; i < n; i++) echo(p, StoryPlaces.around(center, i * 360.0 / n + wave * 40, 10), false);
        if (wave == WAVES.length - 1) echo(p, StoryPlaces.around(center, 20, 7), true);
        barName(Component.empty().append(trial.label()).append(" · " + (wave + 1) + "/" + WAVES.length));
        pause = 40;
    }

    // ── Cacería ───────────────────────────────────────────────────────────────

    private void hunt(ServerPlayer p) {
        AlphaKind kind = AlphaKind.values()[(int) Math.floorMod(rift.id() * 31, (long) AlphaKind.values().length)];
        alpha = ally(p, ModEntities.ALPHAS.get(kind).get(), StoryPlaces.around(center, p.getRandom().nextInt(360), 10), "");
        if (alpha == null) return;
        alpha.setTarget(p); // se mide con quien pelea; después, la hondura
        alpha.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.min(1024, AlphaEntity.healthAt(kind, 100) * (1 + NenConfig.COMMON.riftAlphaHealth.get() * depth)));
        alpha.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(AlphaEntity.attackAt(kind, 100) * (1 + NenConfig.COMMON.riftAlphaAttack.get() * Math.min(depth, NenConfig.COMMON.echoAttackCap.get())));
        alpha.setHealth(alpha.getMaxHealth());
    }

    // ── Círculo ───────────────────────────────────────────────────────────────

    private Vec3 spot(RandomSource random) {
        Vec3 middle = Vec3.atBottomCenterOf(center);
        for (int i = 0; i < 24; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 2.5 + random.nextDouble() * (REACH - 2.5);
            Vec3 at = middle.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            if (at.distanceTo(circle) >= JUMP) return at;
        }
        return middle.add(circle.subtract(middle).scale(-1));
    }

    private void show(ServerPlayer p, Vec3 at, int ticks, int color) {
        PacketDistributor.sendToPlayer(p, new BossCuePacket(CueArea.circle(at, CIRCLE), ticks, color, true));
    }

    /** Dentro suma; fuera, se va perdiendo a la mitad de velocidad. */
    private void hold(ServerPlayer p) {
        nextAt--;
        if (nextAt == WARN) {
            next = spot(p.getRandom());
            show(p, next, WARN, NEXT);
        } else if (nextAt <= 0) {
            circle = next;
            nextAt = STAY + WARN;
            show(p, circle, nextAt, COLOR);
            level.playSound(null, BlockPos.containing(circle), ModSounds.vanilla("block.beacon.activate"), SoundSource.HOSTILE, 0.6F, 1.6F);
        }
        if (isInside(p.position())) held++;
        else if (ticks() % 2 == 0) held = Math.max(0, held - 1);
        if (ticks() % 200 == 60 && foesLeft() < 4) {
            newWave();
            for (int i = 0; i < 2; i++) echo(p, StoryPlaces.around(center, p.getRandom().nextInt(360), 13), false);
        }
        if (held >= HOLD) win(p);
    }

    boolean isInside(Vec3 at) { return Math.hypot(at.x - circle.x, at.z - circle.z) <= CIRCLE && Math.abs(at.y - circle.y) < 4; }

    /** Hacia dónde hay que ir ahora: lo usa la prueba. */
    Vec3 goal() { return trial != Rifts.Trial.CIRCLE ? null : next != null && nextAt <= WARN / 2 ? next : circle; }

    @Override
    protected float progress() {
        return switch (trial) {
            case CIRCLE -> held / (float) HOLD;
            case HUNT -> alpha == null ? 1 : alpha.getHealth() / alpha.getMaxHealth();
            default -> wave < 0 ? 1 : super.progress();
        };
    }

    @Override
    protected void onWin(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, BossCuePacket.CLEAR);
        Rifts.close(p, rift);
    }

    @Override
    protected void onLose(ServerPlayer p) { PacketDistributor.sendToPlayer(p, BossCuePacket.CLEAR); }
}
