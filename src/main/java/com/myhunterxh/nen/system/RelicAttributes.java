package com.myhunterxh.nen.system;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Reliquias de jefe: equipo único obtenido al vencer a cada jefe a máximo poder en la Pórpora. Al
 * sintonizar una reliquia (una sola a la vez, aparte del talismán) aplica un set de modificadores de
 * atributo temático del personaje. A diferencia de los talismanes, no escalan por afinidad: son
 * recompensas de endgame que rinden a pleno. Reaplicar (login/respawn/sintonizar) limpia primero.
 */
public final class RelicAttributes {

    private static final ResourceLocation HEALTH_ID = MyHunterXH.id("relic_health");
    private static final ResourceLocation DAMAGE_ID = MyHunterXH.id("relic_damage");
    private static final ResourceLocation SPEED_ID  = MyHunterXH.id("relic_speed");
    private static final ResourceLocation ATKSPD_ID = MyHunterXH.id("relic_attack_speed");
    private static final ResourceLocation ARMOR_ID  = MyHunterXH.id("relic_armor");
    private static final ResourceLocation KB_ID     = MyHunterXH.id("relic_knockback");
    private static final ResourceLocation TOUGH_ID  = MyHunterXH.id("relic_toughness");

    private RelicAttributes() {}

    public static void clear(LivingEntity e) {
        rm(e, Attributes.MAX_HEALTH, HEALTH_ID);
        rm(e, Attributes.ATTACK_DAMAGE, DAMAGE_ID);
        rm(e, Attributes.MOVEMENT_SPEED, SPEED_ID);
        rm(e, Attributes.ATTACK_SPEED, ATKSPD_ID);
        rm(e, Attributes.ARMOR, ARMOR_ID);
        rm(e, Attributes.KNOCKBACK_RESISTANCE, KB_ID);
        rm(e, Attributes.ARMOR_TOUGHNESS, TOUGH_ID);
    }

    /** Aplica el set de atributos de la reliquia sintonizada. */
    public static void apply(LivingEntity e, INenCapability cap) {
        clear(e);
        if (cap == null) return;
        String r = cap.getEquippedRelic();
        if (r == null || r.isEmpty()) return;

        var ADD = AttributeModifier.Operation.ADD_VALUE;
        var PCT = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
        switch (r) {
            case "illumi" -> { // Asesino: agilidad y velocidad de golpe.
                add(e, Attributes.ATTACK_SPEED, ATKSPD_ID, 0.25, PCT);
                add(e, Attributes.MOVEMENT_SPEED, SPEED_ID, 0.15, PCT);
            }
            case "hisoka" -> { // Bungee Gum: golpe fuerte y resistencia al empuje (elástico/pegajoso).
                add(e, Attributes.ATTACK_DAMAGE, DAMAGE_ID, 4.0, ADD);
                add(e, Attributes.KNOCKBACK_RESISTANCE, KB_ID, 0.3, ADD);
            }
            case "razor" -> { // Emisor de fuerza bruta: daño y defensa.
                add(e, Attributes.ATTACK_DAMAGE, DAMAGE_ID, 5.0, ADD);
                add(e, Attributes.ARMOR, ARMOR_ID, 4.0, ADD);
            }
            case "pouf" -> { // Pouf: vitalidad y dureza.
                add(e, Attributes.MAX_HEALTH, HEALTH_ID, 6.0, ADD);
                add(e, Attributes.ARMOR_TOUGHNESS, TOUGH_ID, 4.0, ADD);
            }
            case "uvogin" -> { // Potenciador titánico: mucha vida e inamovible.
                add(e, Attributes.MAX_HEALTH, HEALTH_ID, 8.0, ADD);
                add(e, Attributes.KNOCKBACK_RESISTANCE, KB_ID, 0.5, ADD);
            }
            case "neferpitou" -> { // Felino letal: daño y velocidad por todos lados.
                add(e, Attributes.ATTACK_DAMAGE, DAMAGE_ID, 4.0, ADD);
                add(e, Attributes.ATTACK_SPEED, ATKSPD_ID, 0.20, PCT);
                add(e, Attributes.MOVEMENT_SPEED, SPEED_ID, 0.15, PCT);
            }
            case "meruem" -> { // El Rey: la mejor reliquia, equilibrio supremo.
                add(e, Attributes.ATTACK_DAMAGE, DAMAGE_ID, 6.0, ADD);
                add(e, Attributes.MAX_HEALTH, HEALTH_ID, 6.0, ADD);
                add(e, Attributes.ARMOR, ARMOR_ID, 4.0, ADD);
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
