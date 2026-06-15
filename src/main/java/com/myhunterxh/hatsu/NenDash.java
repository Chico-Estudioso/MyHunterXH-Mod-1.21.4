package com.myhunterxh.hatsu;

import com.myhunterxh.particle.AuraParticleOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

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

        double destY = target.y - player.getEyeHeight();
        ServerLevel level = player.serverLevel();
        spark(level, player.position().add(0, player.getBbHeight() * 0.5, 0), color);

        player.teleportTo(target.x, destY, target.z);
        player.fallDistance = 0.0F;
        player.resetFallDistance();

        spark(level, player.position().add(0, player.getBbHeight() * 0.5, 0), color);
        return true;
    }

    private static void spark(ServerLevel level, Vec3 pos, int color) {
        level.sendParticles(new DustParticleOptions(color, 1.4F), pos.x, pos.y, pos.z, 30, 0.3, 0.5, 0.3, 0.02);
        level.sendParticles(new AuraParticleOptions(color), pos.x, pos.y, pos.z, 6, 0.2, 0.4, 0.2, 0.0);
    }
}
