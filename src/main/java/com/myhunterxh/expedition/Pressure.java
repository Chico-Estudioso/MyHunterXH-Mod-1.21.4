package com.myhunterxh.expedition;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

/**
 * La presión de un distrito sobre un jugador, de 0 a 1. En el anillo de dentro se aguanta con una técnica; detrás de la Segunda Muralla cuenta
 * cómo se usan: en las Fraguas hay que cambiar de postura y en la Tierra Viva, estarse quieto en cada latido.
 */
final class Pressure {

    /** Lo que tarda en volver a latir la Tierra Viva, desde cuándo avisa y desde cuándo mira si te mueves, en ticks. */
    private static final int PULSE = 100, WARN = 70, LOOK = 90;
    /** Lo que se puede mover uno mientras late, en bloques. */
    private static final double STILL = 0.6;

    private float amount;
    // Las Fraguas: con qué postura y desde hace cuánto.
    private NenTechnique posture = NenTechnique.NONE;
    private int posed;
    // La Tierra Viva: dónde estaba al empezar el latido.
    private Vec3 stood;

    float amount() { return amount; }

    void clear() { amount = 0; }

    /** Dos veces por segundo. Devuelve si ahora mismo la está aguantando. */
    boolean tick(ServerPlayer p, INenCapability cap, int order, Districts.Answer answer, boolean calm) {
        if (answer == Districts.Answer.PULSE) return pulse(p, cap, calm);
        boolean held = answer == Districts.Answer.CHANGE ? changes(p, cap, calm) : answer.isHeld(cap);
        NenConfig c = NenConfig.COMMON;
        if (calm || held) {
            amount = Math.max(0, amount - Expedition.STEP / (20.0F * c.pressureRelief.get() * (calm ? 0.4F : 1.0F)));
            return held;
        }
        if (!p.isCreative()) add(p, cap, answer, Expedition.STEP / (20.0F * c.pressureSeconds[order - 1].get()), p.tickCount % 20 < Expedition.STEP, 1);
        return false;
    }

    /** Sube. Llena, duele {@code times} veces lo de un segundo. */
    private void add(ServerPlayer p, INenCapability cap, Districts.Answer answer, float more, boolean hurts, int times) {
        NenConfig c = NenConfig.COMMON;
        float before = amount;
        amount = Math.min(1, before + more);
        Component need = answer.label(cap);
        String how = answer.isTechnique() ? "" : "." + answer.name().toLowerCase(java.util.Locale.ROOT);
        if (before < 0.6F && amount >= 0.6F) p.displayClientMessage(Component.translatable("expedition.myhunterxh.pressing" + how, need), true);
        if (amount > 0.6F && p.tickCount % 40 < Expedition.STEP) {
            p.playNotifySound(ModSounds.vanilla("entity.warden.heartbeat"), SoundSource.AMBIENT, amount * 1.4F, 0.6F + amount * 0.4F);
        }
        if (amount < 1 || !hurts) return;
        p.displayClientMessage(Component.translatable("expedition.myhunterxh.crushed" + how, need), true);
        cap.setCurrentAura(Math.max(0, cap.getCurrentAura() - cap.getMaxAura() * c.pressureAura.get().floatValue() * times));
        pain(p, p.damageSources().magic(), c.pressureDamage.get().floatValue() * times);
    }

    /** Las Fraguas: cualquier postura vale, pero no más de un rato. La ceniza se pega a lo que se repite. */
    private boolean changes(ServerPlayer p, INenCapability cap, boolean calm) {
        NenTechnique now = cap.isNenActivated() ? cap.getActiveTechnique() : NenTechnique.NONE;
        int most = NenConfig.COMMON.crustSeconds.get() * 20;
        if (now != posture) {
            if (posed >= most && !calm) {
                p.serverLevel().sendParticles(ParticleTypes.WHITE_ASH, p.getX(), p.getY(0.5), p.getZ(), 60, 0.4, 0.8, 0.4, 0.1);
                p.playNotifySound(ModSounds.vanilla("block.basalt.break"), SoundSource.PLAYERS, 1.0F, 0.9F);
            }
            posture = now;
            posed = 0;
        } else {
            posed += Expedition.STEP;
            if (posed == most && !calm && now != NenTechnique.NONE) {
                p.displayClientMessage(Component.translatable("expedition.myhunterxh.crust"), true);
                p.playNotifySound(ModSounds.vanilla("block.basalt.place"), SoundSource.PLAYERS, 1.2F, 0.5F);
            }
        }
        return now != NenTechnique.NONE && posed < most;
    }

    /** La Tierra Viva: late cada pocos segundos y avisa antes. Entre latido y latido da igual lo que se haga. */
    private boolean pulse(ServerPlayer p, INenCapability cap, boolean calm) {
        int beat = p.server.getTickCount() % PULSE;
        if (calm) {
            amount = Math.max(0, amount - 0.1F);
            stood = null;
            return true;
        }
        if (beat == WARN) {
            p.displayClientMessage(Component.translatable("expedition.myhunterxh.still"), true);
            p.playNotifySound(ModSounds.vanilla("entity.warden.heartbeat"), SoundSource.AMBIENT, 2.0F, 0.9F);
        } else if (beat == LOOK) {
            stood = p.position();
        } else if (beat < Expedition.STEP && stood != null) {
            float share = NenConfig.COMMON.pulseShare.get().floatValue();
            boolean moved = Math.hypot(p.getX() - stood.x, p.getZ() - stood.z) > STILL;
            stood = null;
            p.playNotifySound(ModSounds.vanilla(moved ? "entity.warden.attack_impact" : "entity.warden.heartbeat"), SoundSource.AMBIENT, 1.6F, 0.6F);
            if (!moved) amount = Math.max(0, amount - share);
            else if (!p.isCreative()) add(p, cap, Districts.Answer.PULSE, share, true, PULSE / 20);
        }
        return beat < WARN;
    }

    // ── Lo que duele ──────────────────────────────────────────────────────────

    /** Quita justo esa parte de la vida máxima: del aire y de la presión no te protege la postura que lleves. */
    static void pain(ServerPlayer p, DamageSource source, float share) { p.hurtServer(p.serverLevel(), source, painOf(p, share)); }

    static float painOf(ServerPlayer p, float share) {
        return p.getMaxHealth() * share / Math.max(0.05F, 1.0F - Stances.defense(p, NenCapabilityProvider.get(p)));
    }
}
