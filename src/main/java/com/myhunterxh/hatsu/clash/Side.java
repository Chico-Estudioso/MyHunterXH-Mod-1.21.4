package com.myhunterxh.hatsu.clash;

import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.hatsu.CastAnim;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.hatsu.custom.CustomHatsuTechnique;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.ClashPacket;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.BooleanSupplier;

/** Cada uno de los dos que chocan: quién es, cuántos puntos lleva y qué le pasa al acabar. */
abstract class Side {

    final LivingEntity body;
    final int color;

    Side(LivingEntity body, int color) {
        this.body = body;
        this.color = color;
    }

    abstract int score();
    /** Va deprisa: el compás se acelera. */
    boolean isFast() { return false; }
    boolean isHere() { return body.isAlive() && !body.isRemoved(); }
    void begin(Clash clash) {}
    /** Ha pasado el compás {@code beat}: quien no pulsa de verdad apunta aquí el suyo. */
    void beat(int beat, int beats) {}
    void tell(Clash clash, ClashPacket.State what) {}
    /** Quien pierde se entera antes de que al otro le salga lo suyo: así lo pilla sin guardia. */
    abstract void lose(Side winner);
    abstract void win(Side loser);
    abstract void tie(Side other);
    /** Se corta sin que gane nadie. */
    abstract void drop();

    /** Lo echa hacia atrás. */
    static void throwBack(LivingEntity who, Vec3 from, double strength) {
        Vec3 d = who.position().subtract(from).multiply(1, 0, 1);
        d = d.lengthSqr() < 1.0E-4 ? who.getLookAngle().multiply(-1, 0, -1) : d;
        d = d.normalize();
        who.setDeltaMovement(d.x * strength, 0.4, d.z * strength);
        who.hurtMarked = true;
    }

    // ── Quien juega ───────────────────────────────────────────────────────────

    static final class Human extends Side {
        final ServerPlayer p;
        private final HatsuTechnique tech;
        private final boolean full;
        private final BooleanSupplier land;
        Rhythm rhythm;

        /** @param land lo que hace la técnica, para cuando gane */
        Human(ServerPlayer p, HatsuTechnique tech, float charge, BooleanSupplier land) {
            super(p, tech instanceof CustomHatsuTechnique own ? own.data().accentColor() : NenCapabilityProvider.get(p).auraColor());
            this.p = p;
            this.tech = tech;
            this.full = charge >= 0.95F;
            this.land = land;
        }

        @Override
        int score() { return rhythm.score(); }

        @Override
        boolean isHere() { return super.isHere() && !p.hasDisconnected(); }

        @Override
        void begin(Clash clash) {
            rhythm = clash.rhythm();
            if (full) rhythm.give(1);
            face(clash.against(this));
            NenControl.bind(p, clash.length() + 10);
            CastAnim.cast(p, tech, clash.length());
        }

        /** Al cuerpo; y si lo tapa el borde de un cráter, a los ojos: quien gana no puede darle al suelo. */
        private void face(Side other) {
            Vec3 hand = p.getEyePosition().add(0, -0.25, 0), chest = other.body.getBoundingBox().getCenter();
            boolean clear = p.level().clip(new ClipContext(hand, chest, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
            p.lookAt(EntityAnchorArgument.Anchor.EYES, clear ? chest : other.body.getEyePosition());
        }

        @Override
        void tell(Clash clash, ClashPacket.State what) {
            if (p.hasDisconnected()) return;
            Side other = clash.against(this);
            PacketDistributor.sendToPlayer(p, new ClashPacket(what, other.body.getId(), other.color, clash.every(), rhythm.beats(), rhythm.score(), other.score()));
        }

        @Override
        void win(Side loser) {
            free();
            face(loser);
            land.getAsBoolean();
            CastAnim.release(p, tech);
            CastAnim.voice(p, tech);
        }

        @Override
        void lose(Side winner) {
            free();
            // Un momento más sin poder moverse: lo que le lanzan tiene que llegar.
            if (winner instanceof Human) NenControl.bind(p, 14);
            CastAnim.stop(p);
        }

        @Override
        void tie(Side other) {
            drop();
            throwBack(p, other.body.position(), 1.3);
        }

        @Override
        void drop() {
            free();
            CastAnim.stop(p);
        }

        private void free() { p.removeEffect(ModEffects.BOUND); }
    }

    // ── Un jefe ───────────────────────────────────────────────────────────────

    static final class Boss extends Side {
        private final BossBrain b;
        private final double stake;
        private int score;

        Boss(BossBrain b) {
            super(b.boss, b.color());
            this.b = b;
            this.stake = b.meet();
        }

        @Override
        int score() { return score; }
        @Override
        boolean isFast() { return b.isPressing(); }
        @Override
        void beat(int beat, int beats) { if (Rhythm.falls(beat, NenConfig.COMMON.clashBoss.get() + (b.isRelentless() ? 1 : 0), beats)) score++; }

        @Override
        void lose(Side winner) {
            b.lock(false);
            b.stagger(NenConfig.COMMON.clashStagger.get());
        }

        @Override
        void win(Side loser) {
            b.letGo();
            if (b.hit(stake * NenConfig.COMMON.clashLoss.get(), true)) b.push(1.3, 0.35);
            b.lock(false);
        }

        @Override
        void tie(Side other) {
            b.lock(false);
        }

        @Override
        void drop() { b.lock(false); }
    }

    // ── Un instructor enfadado o un rival del Coliseo ─────────────────────────

    static final class Rival extends Side {
        private final NenMentor m;
        private int score;

        Rival(NenMentor m) {
            super(m, m.getMentorType().getColor());
            this.m = m;
        }

        @Override
        int score() { return score; }
        @Override
        boolean isFast() { return m.getMentorRank() == MentorRank.MAESTRO; }
        @Override
        void begin(Clash clash) { NenControl.bind(m, clash.length() + 10); }
        @Override
        void beat(int beat, int beats) { if (Rhythm.falls(beat, m.getMentorRank() == MentorRank.PRINCIPIANTE ? 2 : 3, beats)) score++; }

        @Override
        void lose(Side winner) {
            m.spill();
            NenControl.bind(m, NenConfig.COMMON.clashStagger.get());
            m.triggerAnim("stagger");
        }

        @Override
        void win(Side loser) {
            float dmg = m.chargedDamage() * NenConfig.COMMON.clashLoss.get().floatValue();
            drop();
            m.triggerAnim("hit_release");
            loser.body.hurt(m.damageSources().magic(), dmg);
            throwBack(loser.body, m.position(), 1.1);
        }

        @Override
        void tie(Side other) {
            drop();
            throwBack(m, other.body.position(), 0.9);
        }

        @Override
        void drop() {
            m.spill();
            m.removeEffect(ModEffects.BOUND);
        }
    }
}
