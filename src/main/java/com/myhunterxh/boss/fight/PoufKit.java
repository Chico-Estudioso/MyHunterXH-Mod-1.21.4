package com.myhunterxh.boss.fight;

import com.myhunterxh.boss.fight.Move.Pose;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.in.Prick;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Pouf: juega con tu cabeza. Lee la postura que llevas y aguanta los golpes que ya conoce, así que hay que cambiar; se
 * esconde entre copias, y con En o Gyo la de verdad brilla. También deja polen que solo se ve así.
 */
final class PoufKit extends BossKit {

    private static final int DECOY_TICKS = 110;
    private NenTechnique read = NenTechnique.NONE;
    private int readUntil;
    private boolean hiding;
    /** Tick en el que empieza a hacer daño el polen escondido, desde que lo suelta. */
    private int settles;

    PoufKit() {
        super(6, 11, 0.31, 0xF2D25A);
        move("pouf_strike", 13, 12, 40).range(0, 3.8)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 3.6, 110)))
                .strike(b -> b.hitMarks(0.9, false));
        move("pollen", 22, 28, 170).range(0, 26).pose(Pose.GATHER)
                .cue(b -> {
                    b.mark(CueArea.circle(b.feet(), 2.8));
                    b.mark(CueArea.circle(b.around(7), 2.8));
                    b.mark(CueArea.circle(b.around(9), 2.8));
                    b.boss.setNoGravity(true);
                    b.boss.setDeltaMovement(0, 0.16, 0);
                })
                .during(b -> b.boss.setDeltaMovement(0, b.boss.getY() < b.arena.floor() + 2.2 ? 0.16 : 0, 0))
                .strike(b -> {
                    b.boss.setNoGravity(false);
                    b.hitMarks(0.8, false);
                    for (CueArea a : b.marks()) b.hazard(a, 120, 0.45);
                    b.sound("block.azalea_leaves.break", 1.4F, 0.7F);
                });
        move("hidden_pollen", 14, 24, 300).range(0, 26).pose(Pose.GATHER).when(BossBrain::canVeil)
                .strike(b -> {
                    settles = b.prick();
                    for (CueArea a : List.of(CueArea.circle(b.feet(), 2.6), CueArea.circle(b.around(6), 2.6))) {
                        b.cue(a, settles, Prick.VEIL, false);
                        b.later(settles, () -> b.hazard(a, 100, 0.45, Prick.VEIL));
                    }
                })
                .active((b, t) -> t < settles + 14);
        move("scales", 14, 18, 80).range(0, 22).back(7).pose(Pose.THROW).weight(13).clash(1.6)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 16, 22)))
                .active((b, t) -> {
                    int last = b.phase() > 1 ? 31 : 13;
                    if (t % 6 == 1 && t <= last) {
                        b.turn(14);
                        b.shoot(b.aim(), 1.15, 0.8, "star", 0.8F);
                        b.sound("entity.breeze.shoot", 0.5F, 1.8F);
                    }
                    return t <= last;
                });
        move("read_stance", 18, 14, 380).range(0, 30).pose(Pose.AIM).weight(16)
                .when(b -> readUntil <= b.age() && stance(b) != NenTechnique.NONE)
                .strike(b -> {
                    read = stance(b);
                    if (read == NenTechnique.NONE) return;
                    readUntil = b.age() + 220;
                    b.player().displayClientMessage(Component.translatable("boss.myhunterxh.pouf_read",
                            Component.translatable("skill.myhunterxh." + read.getSerialName())), false);
                    b.burst(b.player().getBoundingBox().getCenter(), 20, 0.5);
                });
        move("decoys", 14, 20, 460).from(2).range(0, 30).pose(Pose.GATHER).weight(24).strike(this::split).active(this::hide);
    }

    private static NenTechnique stance(BossBrain b) {
        INenCapability cap = b.playerNen();
        return cap.isNenActivated() ? cap.getActiveTechnique() : NenTechnique.NONE;
    }

    @Override
    protected void tick(BossBrain b) {
        if (readUntil <= b.age() || stance(b) == read) return;
        readUntil = 0;
        b.player().displayClientMessage(Component.translatable("boss.myhunterxh.pouf_lost"), true);
        b.sound("block.amethyst_block.break", 1.0F, 1.2F);
    }

    @Override
    protected NenTechnique knows(BossBrain b) {
        return readUntil > b.age() ? read : NenTechnique.NONE;
    }

    @Override
    protected float onHurt(BossBrain b, float amount) {
        if (hiding) {
            endHiding(b);
            b.stagger(60);
        }
        if (readUntil > b.age()) {
            b.player().displayClientMessage(Component.translatable("boss.myhunterxh.pouf_known",
                    Component.translatable("skill.myhunterxh." + read.getSerialName())), true);
            return amount * 0.4F;
        }
        return amount;
    }

    // ── Copias ────────────────────────────────────────────────────────────────

    private void split(BossBrain b) {
        hiding = true;
        double turn = b.random().nextDouble() * 360;
        for (int i = 0; i < 4; i++) {
            Vec3 at = b.free(b.feet().add(BossBrain.forward((float) (turn + i * 90)).scale(6.5)));
            b.burst(at.add(0, 1, 0), 16, 0.4);
            if (i == 0) {
                b.boss.setPos(at);
                continue;
            }
            MentorEntity copy = ModEntities.POUF.get().spawn(b.level, BlockPos.containing(at), MobSpawnType.EVENT);
            if (copy == null) continue;
            copy.setPos(at);
            copy.setNoAi(true);
            b.own(copy);
        }
        b.sound("entity.illusioner.mirror_move", 1.2F, 1.0F);
    }

    private boolean hide(BossBrain b, int t) {
        if (!hiding) return false;
        b.face(b.yawToPlayer());
        b.boss.setGlowingTag(b.revealed());
        for (Entity e : b.spawned()) {
            if (e instanceof MentorEntity copy) copy.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, b.player().getEyePosition());
        }
        // Cada poco dispara uno distinto: el que dispara no siempre es él.
        if (t % 26 == 0) {
            List<Entity> all = new ArrayList<>(b.spawned().stream().filter(e -> e instanceof MentorEntity).toList());
            all.add(b.boss);
            Entity who = all.get(b.random().nextInt(all.size()));
            Vec3 dir = b.feet().subtract(who.position()).multiply(1, 0, 1).normalize();
            b.spawned().add(com.myhunterxh.entity.NenProjectile.bossShot(b.boss, who.position().add(dir).add(0, 1.1, 0),
                    dir.scale(0.9), b.damage(0.9), color).setShape("star").setRenderScale(0.9F));
        }
        if (t < DECOY_TICKS) return true;
        endHiding(b);
        return false;
    }

    private void endHiding(BossBrain b) {
        hiding = false;
        b.boss.setGlowingTag(false);
        for (Entity e : List.copyOf(b.spawned())) {
            if (!(e instanceof MentorEntity)) continue;
            b.burst(e.getBoundingBox().getCenter(), 14, 0.4);
            e.discard();
        }
    }

    @Override
    protected void onDecoyHit(BossBrain b, Entity decoy) {
        if (!(decoy instanceof MentorEntity)) return;
        b.burst(decoy.getBoundingBox().getCenter(), 26, 0.6);
        b.hazard(CueArea.circle(b.ground(decoy.position()), 2.6), 80, 0.45);
        b.sound("block.azalea_leaves.break", 1.4F, 0.8F);
        decoy.discard();
    }

    @Override
    protected void onPhase(BossBrain b, int phase) {
        if (hiding) endHiding(b);
    }
}
