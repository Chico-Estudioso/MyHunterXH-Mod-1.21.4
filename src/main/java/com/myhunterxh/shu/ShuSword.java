package com.myhunterxh.shu;

import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Aplicaciones de Shu (周) para la <b>espada</b>, resueltas en el golpe. El Shu de la espada aporta
 * utilidad de combate, no daño base (salvo el Golpe Perforante, que es un gasto burst deliberado).
 */
public final class ShuSword {

    private ShuSword() {}

    /**
     * Aplica el efecto de la app de espada activa sobre {@code target}. Devuelve el daño (posiblemente
     * modificado). Se invoca desde {@code CombatNenEvents.onIncomingDamage}.
     */
    public static float onHit(ServerPlayer attacker, LivingEntity target, ItemStack weapon,
                              ShuApp app, float amount) {
        switch (app) {
            case BLEED -> {
                // Sangrado leve: daño en el tiempo que ignora armadura (Marchitamiento suave).
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
            }
            case LIFESTEAL -> {
                // Robo de aura: drena aura del golpe hacia tu reserva, con una cura leve.
                INenCapability cap = NenCapabilityProvider.getOrNull(attacker);
                if (cap != null) {
                    cap.addAura(amount * 0.25f);
                    NenCapabilityProvider.sync(attacker);
                }
                attacker.heal(amount * 0.10f);
            }
            case PIERCING_STRIKE -> {
                // Golpe Perforante: consume TODO el Shu restante y este golpe ignora ~50% de la
                // armadura. Como el evento es previo a la mitigación, lo aproximamos devolviendo la
                // mitad del daño que la armadura absorbería (~2% por punto de armadura).
                double armor = target.getArmorValue();
                float pierce = (float) (amount * armor * 0.02);
                NenImbuedItem.clearImbue(weapon);
                attacker.displayClientMessage(Component.translatable("shu.myhunterxh.piercing"), true);
                return amount + pierce;
            }
            case LONG_REACH -> {
                // Estocada Larga: fuerte empuje además del alcance extra (ver ShuAttributes).
                double dx = attacker.getX() - target.getX();
                double dz = attacker.getZ() - target.getZ();
                target.knockback(0.6, dx, dz);
            }
            default -> { }
        }
        return amount;
    }
}
