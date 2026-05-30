package com.myhunterxh.shop;

import net.minecraft.world.item.ItemStack;

/**
 * Entrada del catálogo de una tienda. El precio final aplica un descuento
 * de 5% por cada 50 puntos de reputación con la Asociación, hasta un 40%.
 */
public record ShopEntry(ItemStack stack, int basePriceJenny, int minRepAssoc) {

    public int finalPrice(int repAssoc) {
        float discount = Math.min(0.40f, Math.max(0f, repAssoc / 50f * 0.05f));
        return Math.max(1, (int)(basePriceJenny * (1f - discount)));
    }

    public boolean isUnlocked(int repAssoc) {
        return repAssoc >= minRepAssoc;
    }
}
