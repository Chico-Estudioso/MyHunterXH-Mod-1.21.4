package com.myhunterxh.items;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Enganche general del Shu (周) para las armas del mod. Cualquier item del mod que implemente
 * esta interfaz, al tener el Shu activo (ver {@link NenImbuedItem}), recibe automáticamente el
 * <b>alcance base</b> del Shu y puede definir su <b>utilidad extra</b> propia por tick.
 *
 * <p>El Shu es <b>utilidad, no pegada</b>: nada de esto sube el daño (el puño con Ko/Ren/Ryu
 * sigue siendo el rey del daño). Es un concepto general, no atado a ningún item concreto: queda
 * latente hasta que existan armas melee propias del mod que lo implementen, y entonces heredan la
 * mecánica con solo declarar la interfaz.
 */
public interface ShuUtility {

    /** Alcance extra de interacción con entidades mientras el Shu está activo (en bloques). */
    default double shuReachBonus() {
        return 1.0;
    }

    /**
     * Utilidad extra del arma, ejecutada cada tick de servidor mientras el Shu esté activo y el
     * item esté en la mano principal. Por defecto no hace nada; cada arma futura la sobrescribe
     * con su efecto propio (romper guardia, marcar, area, etc.), siempre sin alterar el daño base.
     */
    default void onShuTick(ServerPlayer player, ItemStack stack) {
    }
}
