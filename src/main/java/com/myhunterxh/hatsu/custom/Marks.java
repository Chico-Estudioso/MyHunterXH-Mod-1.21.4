package com.myhunterxh.hatsu.custom;

import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** La marca que enseña Ai: quien la lleva recibe más de los <b>demás</b> Hatsus de quien se la puso. Se ve porque brilla. */
public final class Marks {

    /** Lo que dura, en ticks. */
    public static final int TICKS = 120;
    private static final Map<LivingEntity, Mark> MARKED = new WeakHashMap<>();

    private record Mark(UUID by, String technique, float more, long until) {}

    private Marks() {}

    /** Un Hatsu suyo le da a alguien: cuánto quita al final, y si le deja la marca. */
    public static float strike(ServerPlayer p, INenCapability cap, LivingEntity target, float amount) {
        String id = HatsuTechnique.casting();
        if (id.isEmpty()) return amount;
        long now = target.level().getGameTime();
        Mark mark = MARKED.get(target);
        if (mark != null && mark.until >= now && mark.by.equals(p.getUUID()) && !mark.technique.equals(id)) amount *= 1 + mark.more;
        if (HatsuLookup.resolve(cap, id) instanceof CustomHatsuTechnique own && own.data().mark() > 0) {
            MARKED.put(target, new Mark(p.getUUID(), id, own.data().mark(), now + TICKS));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, TICKS, 0, false, false));
        }
        return amount;
    }
}
