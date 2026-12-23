package com.myhunterxh.island.training;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.SitePlan;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.HunterAttributes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.List;

/** Costa · Resistencia: aguantar los balonazos de Razor sin salir del círculo. Se puede esquivar; encajar también cuenta. */
final class BeachTraining extends Training {

    /** Desde dónde lanza: donde está Razor en el plano. */
    private static final Vec3 THROW_FROM = new Vec3(0, 1.4, -12);
    private static final double HIT_RADIUS = 0.95;

    private final List<NenProjectile> balls = new ArrayList<>();
    private double posture = 100;
    private int nextThrow = 20;
    /** Hacia dónde se mueve el jugador, en bloques por tick. xOld no sirve: aquí ya vale lo mismo que x. */
    private Vec3 moving = Vec3.ZERO;
    private Vec3 last;

    BeachTraining(ServerPlayer player, IslandSite site) {
        super(player, site);
    }

    @Override
    protected void begin() {
        fillAura();
    }

    @Override
    protected boolean step() {
        int total = NenConfig.COMMON.beachSeconds.get();
        Vec3 now = player.position();
        if (last != null) moving = moving.scale(0.5).add(now.subtract(last).multiply(0.5, 0, 0.5));
        last = now;
        if (ticks >= nextThrow && secondsLeft(total) > 1) {
            throwBall();
            // Cada vez más seguidos: de dos segundos y medio a uno y medio.
            nextThrow = ticks + 50 - 22 * ticks / (total * 20);
        }
        Vec3 body = player.position().add(0, 0.9, 0);
        for (int i = balls.size() - 1; i >= 0; i--) {
            NenProjectile ball = balls.get(i);
            if (ball.isRemoved()) {
                balls.remove(i);
            } else if (ball.position().distanceTo(body) <= HIT_RADIUS
                    || ball.position().add(ball.getDeltaMovement().scale(0.5)).distanceTo(body) <= HIT_RADIUS) {
                balls.remove(i);
                ball.discard();
                takeHit();
            }
        }
        if (fromCenter() > SitePlan.BEACH_RING + 0.8) {
            posture -= 0.75; // fuera del círculo se escapa en siete segundos
            if (ticks % 20 == 0) player.displayClientMessage(Component.translatable("training.myhunterxh.back_inside"), true);
        }
        return posture <= 0 || secondsLeft(total) == 0;
    }

    private void throwBall() {
        Vec3 from = center().add(THROW_FROM);
        double speed = 0.5 + 0.25 * ticks / (NenConfig.COMMON.beachSeconds.get() * 20.0);
        // Apunta a donde vas a estar: quieto o en línea recta te da siempre. Se esquiva cambiando de dirección.
        Vec3 lead = moving.scale(from.distanceTo(player.position()) / speed);
        Vec3 aim = player.position().add(lead).add(0, 0.9, 0);
        balls.add(NenProjectile.trainingBall(level(), from, aim.subtract(from).normalize().scale(speed), 0xFF5A3C, 2.2F));
        sound(SoundEvents.SNOWBALL_THROW, 0.5F);
    }

    private void takeHit() {
        INenCapability cap = cap();
        double hit = NenConfig.COMMON.beachHit.get()
                * (1.0 - 0.5 * HunterAttributes.value(cap, HunterAttribute.RESISTENCIA) / 100.0);
        NenTechnique now = cap.getActiveTechnique();
        if (now == NenTechnique.KEN) hit *= 0.45;
        else if (now == NenTechnique.TEN || now == NenTechnique.RYU) hit *= 0.65;
        posture -= hit;
        sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.7F);
        show(ParticleTypes.CRIT, player.getX(), player.getY() + 1, player.getZ(), 18, 0.4, 0.3);
    }

    @Override
    protected void cleanup() {
        for (NenProjectile ball : balls) ball.discard();
    }

    /** Solo cuenta lo que queda si se aguanta hasta el final. */
    @Override
    protected int score() {
        return secondsLeft(NenConfig.COMMON.beachSeconds.get()) > 0 ? 0 : (int) Math.ceil(Math.max(0, posture));
    }

    @Override protected ModConfigSpec.IntValue[] marks() { return NenConfig.COMMON.beachPosture; }

    @Override
    protected Component status() {
        return Component.translatable("training.myhunterxh.costa.status", (int) Math.ceil(Math.max(0, posture)),
                secondsLeft(NenConfig.COMMON.beachSeconds.get()));
    }

    @Override
    protected float progress() {
        return (float) (posture / 100.0);
    }
}
