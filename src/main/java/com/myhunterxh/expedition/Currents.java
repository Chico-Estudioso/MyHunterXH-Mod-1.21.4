package com.myhunterxh.expedition;

import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.LostPlan;
import com.myhunterxh.network.WindPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Las corrientes del Mar Colgante: columnas de aire que suben del agua a cada isla. Levantan a quien se mete en ellas y, arriba, lo empujan hacia
 * la isla. La subida es Levitación porque el servidor echa por volar a quien pasa demasiado rato en el aire sin ella.
 */
public final class Currents {

    /** Cada cuántos ticks se mira. */
    static final int STEP = 2;
    /** Sube un bloque por tick: cien bloques en cinco segundos. */
    private static final int LIFT = 19;
    /** Ticks que dura el empujón hacia la isla, y cuánto empuja. */
    private static final int PUSH = 44;
    private static final float WIND = 0.17F;
    /** Desde dónde se ven. */
    private static final double SEEN = 320;

    private static final List<ContinentSite> ISLES = ContinentSite.all().stream().filter(s -> s.isle() > 0).toList();

    private record Ride(ContinentSite isle, int until) {}

    private static final Map<UUID, Ride> RIDES = new HashMap<>();

    private Currents() {}

    static void forget(ServerPlayer p) { RIDES.remove(p.getUUID()); }

    static void forgetAll() { RIDES.clear(); }

    /** La isla a la que sube la corriente en la que está ese punto, o null. */
    public static ContinentSite at(Vec3 pos) {
        for (ContinentSite s : ISLES) {
            if (Math.hypot(pos.x - s.currentX() - 0.5, pos.z - s.currentZ() - 0.5) <= LostPlan.CURRENT_RADIUS + 0.6
                    && pos.y >= ContinentShape.SEA - 3 && pos.y < s.floor + 3) return s;
        }
        return null;
    }

    static void tick(ServerLevel level, int now) {
        for (ServerPlayer p : level.players()) {
            if (now % 10 == 0) draw(level, p, now);
            if (p.isSpectator() || p.getAbilities().flying || !p.isAlive()) continue;
            ContinentSite isle = at(p.position());
            if (isle != null) lift(p, isle, now);
            else push(p, now);
        }
    }

    private static void lift(ServerPlayer p, ContinentSite isle, int now) {
        // En el agua no hay Levitación que valga: primero hay que sacarlo de un salto.
        if (p.isInWater()) {
            p.setDeltaMovement(0, 1.1, 0);
            p.hurtMarked = true;
        }
        p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 6, LIFT, true, false, false));
        p.resetFallDistance();
        RIDES.put(p.getUUID(), new Ride(isle, now + PUSH));
    }

    private static void push(ServerPlayer p, int now) {
        Ride ride = RIDES.get(p.getUUID());
        if (ride == null) return;
        ContinentSite isle = ride.isle;
        double x = isle.x - p.getX(), z = isle.z - p.getZ(), d = Math.hypot(x, z);
        if (now > ride.until || p.onGround() || p.getY() < isle.floor - 4 || d < isle.isle() * 0.6) {
            RIDES.remove(p.getUUID());
            return;
        }
        p.resetFallDistance();
        PacketDistributor.sendToPlayer(p, new WindPacket((float) (x / d * WIND), (float) (z / d * WIND)));
    }

    /** Hilos de aire que suben, para verlas desde lejos. */
    private static void draw(ServerLevel level, ServerPlayer p, int now) {
        for (ContinentSite s : ISLES) {
            double cx = s.currentX() + 0.5, cz = s.currentZ() + 0.5;
            if (Math.hypot(p.getX() - cx, p.getZ() - cz) > SEEN) continue;
            int tall = s.floor - ContinentShape.SEA;
            for (int i = 0; i < 9; i++) {
                double turn = now * 0.13 + i * 2.1, y = ContinentShape.SEA + tall * (i + now % 40 / 40.0) / 9.0;
                level.sendParticles(p, i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.CLOUD, true, true,
                        cx + Math.cos(turn) * 1.8, y, cz + Math.sin(turn) * 1.8, 0, 0, 1, 0, 0.35);
            }
        }
    }
}
