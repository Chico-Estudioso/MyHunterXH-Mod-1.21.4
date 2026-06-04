package com.myhunterxh.nen.system;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterClan;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Aplica el bonus de atributo base de inicio del clan elegido en la creacion de personaje.
 * Usa un unico modificador permanente con id estable por atributo; re-aplicarlo (login/
 * respawn) primero limpia para no acumular. La magnitud sale de {@link NenConfig}.
 */
public final class ClanAttributes {

    private static final ResourceLocation HEALTH_ID = MyHunterXH.id("clan_health");
    private static final ResourceLocation SPEED_ID  = MyHunterXH.id("clan_speed");
    private static final ResourceLocation ATTACK_ID = MyHunterXH.id("clan_attack");
    private static final ResourceLocation ARMOR_ID  = MyHunterXH.id("clan_armor");
    private static final ResourceLocation ATKSPD_ID = MyHunterXH.id("clan_attack_speed");
    private static final ResourceLocation KB_ID     = MyHunterXH.id("clan_knockback");
    private static final ResourceLocation REACH_ID  = MyHunterXH.id("clan_block_reach");
    private static final ResourceLocation LUCK_ID   = MyHunterXH.id("clan_luck");

    private ClanAttributes() {}

    /** Quita todos los modificadores de clan (antes de re-aplicar). */
    public static void clear(LivingEntity e) {
        rm(e, Attributes.MAX_HEALTH, HEALTH_ID);
        rm(e, Attributes.MOVEMENT_SPEED, SPEED_ID);
        rm(e, Attributes.ATTACK_DAMAGE, ATTACK_ID);
        rm(e, Attributes.ARMOR, ARMOR_ID);
        rm(e, Attributes.ATTACK_SPEED, ATKSPD_ID);
        rm(e, Attributes.KNOCKBACK_RESISTANCE, KB_ID);
        rm(e, Attributes.BLOCK_INTERACTION_RANGE, REACH_ID);
        rm(e, Attributes.LUCK, LUCK_ID);
    }

    /** Aplica el bonus del clan a la entidad. */
    public static void apply(LivingEntity e, HunterClan clan) {
        clear(e);
        if (clan == null || clan == HunterClan.NONE) return;
        NenConfig c = NenConfig.COMMON;
        switch (clan.getBonus()) {
            case MAX_HEALTH -> add(e, Attributes.MAX_HEALTH, HEALTH_ID,
                    c.clanHealthBonus.get(), AttributeModifier.Operation.ADD_VALUE);
            case MOVE_SPEED -> add(e, Attributes.MOVEMENT_SPEED, SPEED_ID,
                    c.clanSpeedBonus.get(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            case ATTACK_DAMAGE -> add(e, Attributes.ATTACK_DAMAGE, ATTACK_ID,
                    c.clanAttackBonus.get(), AttributeModifier.Operation.ADD_VALUE);
            case ARMOR -> add(e, Attributes.ARMOR, ARMOR_ID,
                    c.clanArmorBonus.get(), AttributeModifier.Operation.ADD_VALUE);
            case ATTACK_SPEED -> add(e, Attributes.ATTACK_SPEED, ATKSPD_ID,
                    c.clanAttackSpeedBonus.get(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            case KNOCKBACK_RESIST -> add(e, Attributes.KNOCKBACK_RESISTANCE, KB_ID,
                    c.clanKnockbackBonus.get(), AttributeModifier.Operation.ADD_VALUE);
            case BLOCK_REACH -> add(e, Attributes.BLOCK_INTERACTION_RANGE, REACH_ID,
                    c.clanReachBonus.get(), AttributeModifier.Operation.ADD_VALUE);
            case LUCK -> add(e, Attributes.LUCK, LUCK_ID,
                    c.clanLuckBonus.get(), AttributeModifier.Operation.ADD_VALUE);
            case NONE -> { }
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
