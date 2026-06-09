package com.myhunterxh.nen.system;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Talismanes de Nen: aplican un set de modificadores de atributo segun el tipo del
 * talisman sintonizado, escalado por la AFINIDAD con el tipo de Nen del jugador (hexagono):
 * mismo tipo 100%, adyacente ~67%, dos pasos ~33%, opuesto 0%. Asi rinde de verdad solo el
 * talisman acorde a tu tipo. Reaplicar (login/respawn/sintonizar) limpia primero para no
 * acumular. No tocan el combate a punos: dan atributos generales y aura, no armas.
 */
public final class TalismanAttributes {

    private static final ResourceLocation HEALTH_ID = MyHunterXH.id("talisman_health");
    private static final ResourceLocation DAMAGE_ID = MyHunterXH.id("talisman_damage");
    private static final ResourceLocation SPEED_ID  = MyHunterXH.id("talisman_speed");
    private static final ResourceLocation ATKSPD_ID = MyHunterXH.id("talisman_attack_speed");
    private static final ResourceLocation ARMOR_ID  = MyHunterXH.id("talisman_armor");
    private static final ResourceLocation KB_ID     = MyHunterXH.id("talisman_knockback");
    private static final ResourceLocation TOUGH_ID  = MyHunterXH.id("talisman_toughness");
    private static final ResourceLocation LUCK_ID   = MyHunterXH.id("talisman_luck");
    private static final ResourceLocation EREACH_ID = MyHunterXH.id("talisman_entity_reach");
    private static final ResourceLocation BREACH_ID = MyHunterXH.id("talisman_block_reach");

    private TalismanAttributes() {}

    /** Factor de afinidad (0..1) entre el tipo del jugador y el del talisman. */
    public static float affinity(NenType player, NenType talisman) {
        if (player == null || talisman == null
                || player == NenType.UNKNOWN || talisman == NenType.UNKNOWN) {
            return 0.0F;
        }
        int d = player.hexDistance(talisman); // 0..3
        return Math.max(0.0F, 1.0F - d / 3.0F);
    }

    /** Bonus de aura maxima que aporta el talisman sintonizado (usado en NenProgression). */
    public static float maxAuraBonus(INenCapability cap) {
        if (cap == null || !cap.isNenUnlocked()) return 0.0F;
        String t = cap.getAttunedTalisman();
        if (t == null || t.isEmpty()) return 0.0F;
        float f = affinity(cap.getNenType(), NenType.byName(t));
        return NenConfig.COMMON.talismanMaxAura.get().floatValue() * f;
    }

    public static void clear(LivingEntity e) {
        rm(e, Attributes.MAX_HEALTH, HEALTH_ID);
        rm(e, Attributes.ATTACK_DAMAGE, DAMAGE_ID);
        rm(e, Attributes.MOVEMENT_SPEED, SPEED_ID);
        rm(e, Attributes.ATTACK_SPEED, ATKSPD_ID);
        rm(e, Attributes.ARMOR, ARMOR_ID);
        rm(e, Attributes.KNOCKBACK_RESISTANCE, KB_ID);
        rm(e, Attributes.ARMOR_TOUGHNESS, TOUGH_ID);
        rm(e, Attributes.LUCK, LUCK_ID);
        rm(e, Attributes.ENTITY_INTERACTION_RANGE, EREACH_ID);
        rm(e, Attributes.BLOCK_INTERACTION_RANGE, BREACH_ID);
    }

    /** Aplica el set de atributos del talisman sintonizado (escalado por afinidad). */
    public static void apply(LivingEntity e, INenCapability cap) {
        clear(e);
        if (cap == null || !cap.isNenUnlocked()) return;
        String t = cap.getAttunedTalisman();
        if (t == null || t.isEmpty()) return;
        NenType tt = NenType.byName(t);
        float f = affinity(cap.getNenType(), tt);
        if (f <= 0.0F) return;

        NenConfig c = NenConfig.COMMON;
        switch (tt) {
            case ENHANCER -> { // Potenciador: poder bruto (refuerza el cuerpo y el puno)
                add(e, Attributes.MAX_HEALTH, HEALTH_ID, c.talHealth.get() * f, AttributeModifier.Operation.ADD_VALUE);
                add(e, Attributes.ATTACK_DAMAGE, DAMAGE_ID, c.talDamage.get() * f, AttributeModifier.Operation.ADD_VALUE);
            }
            case TRANSMUTER -> { // Transmutador: velocidad y agilidad
                add(e, Attributes.MOVEMENT_SPEED, SPEED_ID, c.talSpeed.get() * f, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
                add(e, Attributes.ATTACK_SPEED, ATKSPD_ID, c.talAttackSpeed.get() * f, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            }
            case EMITTER -> { // Emisor: alcance (separa el aura del cuerpo)
                add(e, Attributes.ENTITY_INTERACTION_RANGE, EREACH_ID, c.talReach.get() * f, AttributeModifier.Operation.ADD_VALUE);
                add(e, Attributes.BLOCK_INTERACTION_RANGE, BREACH_ID, c.talReach.get() * f, AttributeModifier.Operation.ADD_VALUE);
            }
            case CONJURER -> { // Conjurador: defensa (escudos y armaduras conjuradas)
                add(e, Attributes.ARMOR, ARMOR_ID, c.talArmor.get() * f, AttributeModifier.Operation.ADD_VALUE);
                add(e, Attributes.KNOCKBACK_RESISTANCE, KB_ID, c.talKnockback.get() * f, AttributeModifier.Operation.ADD_VALUE);
            }
            case MANIPULATOR -> { // Manipulador: resistencia y fortuna (control del entorno)
                add(e, Attributes.ARMOR_TOUGHNESS, TOUGH_ID, c.talToughness.get() * f, AttributeModifier.Operation.ADD_VALUE);
                add(e, Attributes.LUCK, LUCK_ID, c.talLuck.get() * f, AttributeModifier.Operation.ADD_VALUE);
            }
            case SPECIALIST -> { // Especialista: mezcla unica (un poco de todo)
                add(e, Attributes.MAX_HEALTH, HEALTH_ID, c.talHealth.get() * 0.5 * f, AttributeModifier.Operation.ADD_VALUE);
                add(e, Attributes.ATTACK_DAMAGE, DAMAGE_ID, c.talDamage.get() * 0.5 * f, AttributeModifier.Operation.ADD_VALUE);
                add(e, Attributes.MOVEMENT_SPEED, SPEED_ID, c.talSpeed.get() * 0.5 * f, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            }
            default -> { }
        }
    }

    private static void add(LivingEntity e, Holder<Attribute> attr, ResourceLocation id,
                            double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = e.getAttribute(attr);
        if (inst == null || amount == 0) return;
        inst.removeModifier(id);
        inst.addPermanentModifier(new AttributeModifier(id, amount, op));
    }

    private static void rm(LivingEntity e, Holder<Attribute> attr, ResourceLocation id) {
        AttributeInstance inst = e.getAttribute(attr);
        if (inst != null) inst.removeModifier(id);
    }
}
