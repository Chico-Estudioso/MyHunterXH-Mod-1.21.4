package com.myhunterxh.nen.system;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.items.ShuUtility;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/**
 * Alcance base del Shu (周). Mientras el jugador empuña un arma del mod que implemente
 * {@link ShuUtility} con el Shu activo, el aura extiende su <b>alcance de interacción con
 * entidades</b> y se dispara la <b>utilidad extra</b> del arma. Es genérico y extensible:
 * cualquier arma melee futura del mod lo hereda con solo implementar la interfaz, sin tocar este
 * código. No modifica el daño (el Shu es utilidad, no pegada).
 *
 * <p>El modificador de alcance es <i>transient</i> (se recalcula cada tick según lo que empuñes),
 * así que no se persiste ni se acumula.
 */
public final class ShuAttributes {

    private static final ResourceLocation SHU_REACH_ID = MyHunterXH.id("shu_reach");

    private ShuAttributes() {}

    /** Se llama cada tick de servidor por jugador. Aplica/retira el alcance según lo que empuñe. */
    public static void tick(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        boolean active = held.getItem() instanceof ShuUtility
                && NenImbuedItem.isImbued(held, player.level().getGameTime());

        AttributeInstance reach = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (reach != null) reach.removeModifier(SHU_REACH_ID);

        if (active) {
            ShuUtility util = (ShuUtility) held.getItem();
            double bonus = util.shuReachBonus();
            if (reach != null && bonus != 0.0) {
                reach.addTransientModifier(new AttributeModifier(
                        SHU_REACH_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
            }
            util.onShuTick(player, held);
        } else if (reach != null
                && com.myhunterxh.shu.ShuEffects.active(player, held) == com.myhunterxh.shu.ShuApp.LONG_REACH) {
            // Estocada Larga: alcance extra en cualquier espada con esta app de Shu.
            reach.addTransientModifier(new AttributeModifier(
                    SHU_REACH_ID, 2.0, AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
