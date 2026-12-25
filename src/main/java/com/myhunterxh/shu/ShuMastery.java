package com.myhunterxh.shu;

import com.myhunterxh.items.ShuEmblemItem;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Maestría de Shu: cuenta los usos de las aplicaciones por categoría. Al alcanzar el umbral en una
 * categoría, concede una sola vez su <b>Emblema de Shu</b> (materia para los Sellos permanentes).
 */
public final class ShuMastery {

    /** Usos de una categoría para ganar su emblema. */
    public static final int EMBLEM_THRESHOLD = 200;

    private ShuMastery() {}

    /** Registra un uso de Shu de la categoría dada y concede el emblema si se alcanza el umbral. */
    public static void record(ServerPlayer player, ShuCategory category) {
        if (category == null) return;
        INenCapability cap = NenCapabilityProvider.getOrNull(player);
        if (cap == null) return;

        int total = cap.addShuMastery(category.key(), com.myhunterxh.quimera.Preps.shuUses(cap));
        String flag = "shu_emblem_" + category.key();
        if (total >= EMBLEM_THRESHOLD && cap.getAbilityUsage(flag) == 0) {
            cap.incrementAbilityUsage(flag);
            ItemStack emblem = ShuEmblemItem.create(category, 1);
            if (!player.getInventory().add(emblem)) player.drop(emblem, false);
            player.displayClientMessage(Component.translatable("shu.myhunterxh.emblem_earned",
                    Component.translatable(category.displayKey())), false);
        }
        NenCapabilityProvider.sync(player);
    }
}
