package com.myhunterxh.nen.system;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;

/**
 * Aplica los bonus de atributo base de Minecraft que otorga el rol del jugador segun su
 * prestigio acumulado. Usa {@link AttributeModifier} permanentes con un id estable por
 * atributo, de modo que recalcular = quitar el modificador antiguo y volver a anadirlo
 * con la magnitud que corresponde al prestigio actual.
 *
 * <p>El dano de Nen del rol Cazador y el bonus de contratos del Cazarrecompensas NO son
 * atributos vanilla: se consultan directamente desde la capability (ver
 * {@link #nenDamageBonus} y {@link #contractBonus}). Regen y deteccion del Buscador se
 * gestionan por tick/eventos en {@code RoleEvents}.</p>
 */
public final class RoleAttributes {

    private static final ResourceLocation SPEED_ID = MyHunterXH.id("role_outlaw_speed");
    private static final ResourceLocation ARMOR_ID = MyHunterXH.id("role_treasure_armor");

    private RoleAttributes() {}

    /** Recalcula y aplica todos los modificadores de atributo del rol del jugador. */
    public static void apply(LivingEntity entity, INenCapability cap) {
        // Limpia siempre primero (cambio de rol o de prestigio).
        clear(entity);

        HunterRole role = cap.getHunterRole();
        if (role == null || role == HunterRole.NONE) return;
        int prestige = cap.getActiveRolePrestige();
        if (prestige <= 0) return;

        switch (role.getAttributeKind()) {
            case MOVE_SPEED -> addModifier(entity, Attributes.MOVEMENT_SPEED, SPEED_ID,
                    prestige * role.getBonusPerPrestige(),
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            case ARMOR -> addModifier(entity, Attributes.ARMOR, ARMOR_ID,
                    prestige * role.getBonusPerPrestige(),
                    AttributeModifier.Operation.ADD_VALUE);
            default -> { /* NEN_DAMAGE / CONTRACT_BONUS / REGEN / SEEKER no son atributos vanilla */ }
        }
    }

    /** Quita todos los modificadores de rol (al cambiar de rol, respawn, logout). */
    public static void clear(LivingEntity entity) {
        removeModifier(entity, Attributes.MOVEMENT_SPEED, SPEED_ID);
        removeModifier(entity, Attributes.ARMOR, ARMOR_ID);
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

    /**
     * Multiplicador de dano de Nen extra del rol Cazador (NEN_DAMAGE), aplicado encima de
     * la progresion por nivel. 1.0 si el rol no es Cazador.
     */
    public static float nenDamageBonus(INenCapability cap) {
        HunterRole role = cap.getHunterRole();
        if (role == null || role.getAttributeKind() != HunterRole.AttributeKind.NEN_DAMAGE) return 1.0F;
        return 1.0F + (float) (cap.getActiveRolePrestige() * role.getBonusPerPrestige());
    }

    /**
     * Bonus multiplicativo a las recompensas de contrato del Cazarrecompensas (BOUNTY),
     * activo en TODOS los contratos sea cual sea su origen. 1.0 si el rol no es Bounty.
     */
    public static float contractBonus(INenCapability cap) {
        HunterRole role = cap.getHunterRole();
        if (role == null || role.getAttributeKind() != HunterRole.AttributeKind.CONTRACT_BONUS) return 1.0F;
        return 1.0F + (float) (cap.getActiveRolePrestige() * role.getBonusPerPrestige());
    }

    /** Regeneracion pasiva extra (corazones cada ciertos ticks) del Medico, 0 si no aplica. */
    public static int medicRegenPerActivePrestige(INenCapability cap) {
        HunterRole role = cap.getHunterRole();
        if (role != HunterRole.MEDIC) return 0;
        return cap.getActiveRolePrestige();
    }

    /** True si el rol del jugador es Buscador con al menos 1 de prestigio (vision nocturna). */
    public static boolean isSeekerActive(INenCapability cap) {
        return cap.getHunterRole() == HunterRole.SEEKER && cap.getActiveRolePrestige() > 0;
    }

    /** Prestigio necesario para que el Medico regenere: 1 punto de vida cada N ticks. */
    public static int medicRegenIntervalTicks(INenCapability cap) {
        int prestige = medicRegenPerActivePrestige(cap);
        if (prestige <= 0) return Integer.MAX_VALUE;
        int base = NenConfig.COMMON.roleMedicRegenBaseTicks.get();
        int perPrestige = NenConfig.COMMON.roleMedicRegenTicksPerPrestige.get();
        return Math.max(20, base - prestige * perPrestige);
    }
}
