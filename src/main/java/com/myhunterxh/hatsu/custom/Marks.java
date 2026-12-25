package com.myhunterxh.hatsu.custom;

import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Lo que un Hatsu creado deja en quien lo recibe. La marca que enseña Ai: recibe más de los <b>demás</b> Hatsus de quien se la puso, y brilla.
 * La brasa que enseña Tizne: recibe más si le vuelve a dar <b>el mismo</b>, y echa ceniza.
 */
public final class Marks {

    /** Lo que dura, en ticks. */
    public static final int TICKS = 120;
    private static final Map<LivingEntity, Mark> MARKED = new WeakHashMap<>();

    /** Lo que tarda en prender la brasa, para que una sola tanda de golpes no se la gane a sí misma, y lo que aguanta encendida. */
    public static final int KINDLE = 40, EMBER = 240;
    private static final Map<LivingEntity, Soot> SOOTED = new WeakHashMap<>();

    /** Quién lo tiznó y con qué, cuándo le dio por última vez y si esta tanda de golpes lo pilló ya tiznado. */
    private record Soot(UUID by, String technique, long last, boolean lit) {}

    private record Mark(UUID by, String technique, float more, long until) {}

    private Marks() {}

    /** Un Hatsu suyo le da a alguien: cuánto quita al final, y si le deja la marca. */
    public static float strike(ServerPlayer p, INenCapability cap, LivingEntity target, float amount) {
        String id = HatsuTechnique.casting();
        if (id.isEmpty()) return amount;
        long now = target.level().getGameTime();
        Mark mark = MARKED.get(target);
        if (mark != null && mark.until >= now && mark.by.equals(p.getUUID()) && !mark.technique.equals(id)) amount *= 1 + mark.more;
        if (!(HatsuLookup.resolve(cap, id) instanceof CustomHatsuTechnique own)) return amount;
        if (own.data().ember() > 0 && kindle(p, id, target, now)) amount *= 1 + own.data().ember();
        if (own.data().mark() > 0) {
            MARKED.put(target, new Mark(p.getUUID(), id, own.data().mark(), now + TICKS));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, TICKS, 0, false, false));
        }
        return amount;
    }

    /** Lo tizna, y dice si ya lo estaba de un golpe anterior. */
    private static boolean kindle(ServerPlayer p, String id, LivingEntity target, long now) {
        Soot soot = SOOTED.get(target);
        boolean same = soot != null && soot.by.equals(p.getUUID()) && soot.technique.equals(id) && now - soot.last <= EMBER, fresh = same && now - soot.last >= KINDLE;
        boolean lit = fresh || same && soot.lit;
        SOOTED.put(target, new Soot(p.getUUID(), id, now, lit));
        if (target.level() instanceof ServerLevel level && (fresh || !same)) {
            level.sendParticles(lit ? ParticleTypes.LAVA : ParticleTypes.WHITE_ASH, target.getX(), target.getY(0.6), target.getZ(), lit ? 10 : 24, 0.3, 0.4, 0.3, 0.02);
        }
        return lit;
    }
}
