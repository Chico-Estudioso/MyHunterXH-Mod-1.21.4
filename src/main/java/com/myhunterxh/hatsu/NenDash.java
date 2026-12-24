package com.myhunterxh.hatsu;

import com.myhunterxh.particle.AuraParticleOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Desplazamiento instantáneo de aura (blink/parpadeo): teletransporta al lanzador en la dirección
 * de su mirada hasta {@code maxDist} bloques, deteniéndose justo antes de un bloque sólido. Deja un
 * destello de aura en origen y destino. Arquetipo de "salto" reimplementado para el sistema de Nen.
 */
public final class NenDash {

    private NenDash() {}

    public static boolean blink(ServerPlayer player, double maxDist, int color) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(maxDist));

        BlockHitResult clip = player.level().clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 target = clip.getType() == HitResult.Type.MISS
                ? end : clip.getLocation().subtract(look.scale(0.6));

        ServerLevel level = player.serverLevel();
        Vec3 feet = landing(player, target.subtract(0, player.getEyeHeight(), 0));
        if (feet == null || feet.distanceToSqr(player.position()) < 1.0) return false;
        spark(level, player.position().add(0, player.getBbHeight() * 0.5, 0), color);

        player.teleportTo(feet.x, feet.y, feet.z);
        player.fallDistance = 0.0F;
        player.resetFallDistance();

        spark(level, player.position().add(0, player.getBbHeight() * 0.5, 0), color);
        return true;
    }

    /** El primer hueco donde cabe, viniendo de más lejos a más cerca. Mirar al suelo o al techo ya no te mete dentro. */
    @Nullable
    private static Vec3 landing(ServerPlayer player, Vec3 wanted) {
        Vec3 back = player.position().subtract(wanted);
        int steps = Math.max(1, (int) Math.ceil(back.length() * 2));
        for (int i = 0; i < steps; i++) {
            Vec3 at = wanted.add(back.scale((double) i / steps));
            for (double up = 0.0; up <= 2.0; up += 0.5) {
                Vec3 feet = at.add(0, up, 0);
                if (player.level().noCollision(player, player.getBoundingBox().move(feet.subtract(player.position())))) return feet;
            }
        }
        return null;
    }

    private static void spark(ServerLevel level, Vec3 pos, int color) {
        level.sendParticles(new DustParticleOptions(color, 1.4F), pos.x, pos.y, pos.z, 30, 0.3, 0.5, 0.3, 0.02);
        level.sendParticles(new AuraParticleOptions(color), pos.x, pos.y, pos.z, 6, 0.2, 0.4, 0.2, 0.0);
    }
}
