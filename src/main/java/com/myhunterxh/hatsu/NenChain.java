package com.myhunterxh.hatsu;

import com.myhunterxh.hatsu.element.Element;
import com.myhunterxh.hatsu.element.Elements;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * <b>Cadena de rayo</b>: a partir de un objetivo inicial, el rayo salta al ser vivo más cercano sin
 * golpear (dentro de {@code jumpRange}) y así sucesivamente, con un arco de partículas entre cada
 * salto y una ligera caída de daño por salto. Adaptación del arquetipo "chain lightning" de Iron's
 * Spells; reimplementación propia, sin copiar código ni recursos.
 */
public final class NenChain {

    private NenChain() {}

    public static int lightning(ServerLevel level, Player owner, LivingEntity first, int color,
                                float damage, int maxJumps, double jumpRange) {
        if (first == null) return 0;
        DamageSource src = owner != null
                ? owner.damageSources().playerAttack(owner) : level.damageSources().magic();
        Set<UUID> hit = new HashSet<>();
        Vec3 prev = owner != null ? owner.getEyePosition() : first.position().add(0, first.getBbHeight() * 0.5, 0);
        LivingEntity current = first;
        int jumps = 0;
        while (current != null && jumps < maxJumps) {
            hit.add(current.getUUID());
            current.hurt(src, damage * (float) Math.pow(0.85, jumps));
            if (owner instanceof ServerPlayer p) Elements.touch(p, current, Element.RAYO);
            Vec3 mid = current.position().add(0, current.getBbHeight() * 0.5, 0);
            arc(level, prev, mid, color);
            prev = mid;

            LivingEntity next = null;
            double best = jumpRange * jumpRange;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                    current.getBoundingBox().inflate(jumpRange),
                    x -> x.isAlive() && !Aim.friend(owner, x) && !hit.contains(x.getUUID()))) {
                double d = e.distanceToSqr(current);
                if (d < best) { best = d; next = e; }
            }
            current = next;
            jumps++;
        }
        return jumps;
    }

    private static void arc(ServerLevel level, Vec3 a, Vec3 b, int color) {
        Vec3 diff = b.subtract(a);
        int steps = Math.max(2, (int) (diff.length() * 3));
        DustParticleOptions dust = Dust.of(color, 1.2F);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3 p = a.add(diff.scale(t));
            level.sendParticles(dust, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
    }
}
