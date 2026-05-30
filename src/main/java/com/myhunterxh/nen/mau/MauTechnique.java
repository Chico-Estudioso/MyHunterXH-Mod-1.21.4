package com.myhunterxh.nen.mau;

import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Tecnica Mau (触): el instinto innato de cada tipo de Nen, activado con
 * Shift + clic derecho con la mano vacia. Coste de aura bajo (menor que cualquier
 * Hatsu) pero con mucho impacto visual y ambiental. El invocador
 * ({@link com.myhunterxh.network.ActivateMauPacket}) gestiona coste y cooldown; aqui
 * solo va el efecto. Devuelve true si se ejecuto.
 */
public abstract class MauTechnique {

    public abstract boolean execute(ServerPlayer player, INenCapability cap);

    // ── Helpers compartidos (servidor) ─────────────────────────────────────────

    /** Raycast de bloques: primer bloque solido en la linea de mira (o el punto final). */
    protected static Vec3 blockRayEnd(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(range));
        BlockHitResult hit = p.level().clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == BlockHitResult.Type.MISS ? end : hit.getLocation();
    }

    /** Bloque mirado dentro del rango, o null. */
    protected static BlockPos lookedBlock(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(range));
        BlockHitResult hit = p.level().clip(new ClipContext(
                eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        return hit.getType() == BlockHitResult.Type.BLOCK ? hit.getBlockPos() : null;
    }

    /** Entidad viva enfocada al frente, o null. */
    protected static LivingEntity targetInFront(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        LivingEntity best = null;
        double bestDist = range + 1.0;
        for (Entity e : p.level().getEntities(p, box, x -> x instanceof LivingEntity && x.isAlive())) {
            var clip = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (clip.isPresent()) {
                double d = eye.distanceTo(clip.get());
                if (d < bestDist) { bestDist = d; best = (LivingEntity) e; }
            }
        }
        return best;
    }

    protected static List<LivingEntity> livingAround(ServerPlayer p, Vec3 center, double range) {
        AABB box = new AABB(center.subtract(range, range, range), center.add(range, range, range));
        return p.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != p && e.isAlive() && e.distanceToSqr(center) <= range * range);
    }

    protected static void pushFrom(LivingEntity target, Vec3 origin, double horizontal, double vertical) {
        Vec3 dir = target.position().subtract(origin);
        if (dir.lengthSqr() < 1.0E-4) dir = new Vec3(0, 1, 0);
        dir = dir.normalize();
        target.push(dir.x * horizontal, vertical, dir.z * horizontal);
        target.hurtMarked = true;
    }

    protected static void particles(ServerLevel level, ParticleOptions particle, Vec3 pos,
                                    int count, double spread, double speed) {
        level.sendParticles(particle, pos.x, pos.y + 0.5, pos.z, count, spread, spread, spread, speed);
    }

    protected static void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to, double step) {
        Vec3 dir = to.subtract(from);
        double len = dir.length();
        if (len < 1.0E-3) return;
        Vec3 unit = dir.scale(1.0 / len);
        for (double d = 0; d < len; d += step) {
            Vec3 t = from.add(unit.scale(d));
            level.sendParticles(particle, t.x, t.y, t.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }
}
