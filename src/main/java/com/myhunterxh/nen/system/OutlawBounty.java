package com.myhunterxh.nen.system;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/**
 * "Recompensa por su cabeza" del Forajido (Outlaw). Es un valor volatil (calor) que sube
 * cuando el Forajido mata (jugadores valen mucho, aldeanos medio, hostiles poco) y decae
 * lentamente con el tiempo. Mientras hay recompensa, el Forajido recibe daño y velocidad
 * extra escalados; si <b>otro jugador</b> lo abate, reclama toda la recompensa como Jenny
 * y la del Forajido se reinicia.
 *
 * <p>Es independiente del prestigio del rol ({@link RoleAttributes}): la recompensa sube y
 * baja en cada partida, el prestigio es permanente. Ambos modificadores coexisten.</p>
 */
public final class OutlawBounty {

    private static final ResourceLocation DAMAGE_ID = MyHunterXH.id("outlaw_bounty_damage");
    private static final ResourceLocation SPEED_ID  = MyHunterXH.id("outlaw_bounty_speed");

    private OutlawBounty() {}

    /** True si la entidad es un Forajido con recompensa activa. */
    public static boolean isWanted(INenCapability cap) {
        return cap.getHunterRole() == HunterRole.OUTLAW && cap.getOutlawBounty() > 0;
    }

    /**
     * Suma recompensa al Forajido por matar a {@code victim}, saturada en el tope de config.
     * Devuelve la recompensa ganada (0 si el rol no es Forajido).
     */
    public static int addForKill(INenCapability cap, LivingEntity victim) {
        if (cap.getHunterRole() != HunterRole.OUTLAW) return 0;
        NenConfig c = NenConfig.COMMON;
        int gain;
        if (victim instanceof Player) gain = c.outlawBountyPerPlayer.get();
        else if (victim instanceof AbstractVillager) gain = c.outlawBountyPerVillager.get();
        else gain = c.outlawBountyPerHostile.get();
        if (gain <= 0) return 0;
        int before = cap.getOutlawBounty();
        cap.setOutlawBounty(Math.min(c.outlawBountyMax.get(), before + gain));
        return cap.getOutlawBounty() - before;
    }

    /**
     * Enfria la recompensa (decaimiento por inactividad). Llamar cada 10 s. Devuelve true
     * si la recompensa cambio (para re-aplicar modificadores y sincronizar).
     */
    public static boolean decay(INenCapability cap) {
        if (cap.getOutlawBounty() <= 0) return false;
        int decay = NenConfig.COMMON.outlawBountyDecayPer10s.get();
        if (decay <= 0) return false;
        cap.addOutlawBounty(-decay);
        return true;
    }

    /**
     * Otro jugador reclama la recompensa de un Forajido abatido. Transfiere la recompensa
     * como Jenny al matador y reinicia la del Forajido. Devuelve el Jenny reclamado (0 si
     * la victima no es un Forajido con recompensa o el matador es la propia victima).
     */
    public static int claim(INenCapability victimCap, INenCapability killerCap) {
        if (victimCap == killerCap || !isWanted(victimCap)) return 0;
        int bounty = victimCap.getOutlawBounty();
        killerCap.addJenny(bounty);
        victimCap.setOutlawBounty(0);
        return bounty;
    }

    /** Recalcula los modificadores de atributo derivados de la recompensa. */
    public static void apply(LivingEntity entity, INenCapability cap) {
        clear(entity);
        if (!isWanted(cap)) return;
        NenConfig c = NenConfig.COMMON;
        int bounty = cap.getOutlawBounty();
        double dmg = Math.min(c.outlawBountyDamageMax.get(), bounty * c.outlawBountyDamagePerPoint.get());
        double spd = Math.min(c.outlawBountySpeedMax.get(), bounty * c.outlawBountySpeedPerPoint.get());
        addModifier(entity, Attributes.ATTACK_DAMAGE, DAMAGE_ID, dmg,
                AttributeModifier.Operation.ADD_VALUE);
        addModifier(entity, Attributes.MOVEMENT_SPEED, SPEED_ID, spd,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    /** Quita los modificadores de recompensa (cambio de rol, claim, respawn, logout). */
    public static void clear(LivingEntity entity) {
        removeModifier(entity, Attributes.ATTACK_DAMAGE, DAMAGE_ID);
        removeModifier(entity, Attributes.MOVEMENT_SPEED, SPEED_ID);
    }

    private static void addModifier(LivingEntity entity, Holder<Attribute> attr,
                                    ResourceLocation id, double amount,
                                    AttributeModifier.Operation op) {
        AttributeInstance inst = entity.getAttribute(attr);
        if (inst == null || amount <= 0) return;
        inst.removeModifier(id);
        inst.addPermanentModifier(new AttributeModifier(id, amount, op));
    }

    private static void removeModifier(LivingEntity entity, Holder<Attribute> attr, ResourceLocation id) {
        AttributeInstance inst = entity.getAttribute(attr);
        if (inst != null) inst.removeModifier(id);
    }
}
