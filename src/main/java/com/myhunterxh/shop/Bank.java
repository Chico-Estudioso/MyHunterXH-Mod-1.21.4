package com.myhunterxh.shop;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.OpenBankPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Cajero del Banco de Jenny. Convierte monedas físicas (item {@code jenny}) en saldo del
 * monedero (Jenny de la capability, que es lo que gastan las tiendas) y al revés. Cada moneda
 * vale {@link NenConfig#bankCoinValue} de Jenny. Toda la lógica corre en el servidor.
 */
public final class Bank {

    private Bank() {}

    /** Valor en Jenny de cada moneda física. */
    public static int coinValue() {
        return NenConfig.COMMON.bankCoinValue.get();
    }

    /** Abre la GUI del banco en el cliente del jugador. */
    public static void interact(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenBankPacket());
    }

    /** Deposita TODAS las monedas del inventario en el monedero. */
    public static void depositAll(ServerPlayer player) {
        int coins = countCoins(player);
        if (coins <= 0) {
            player.displayClientMessage(Component.translatable("bank.myhunterxh.no_coins"), true);
            return;
        }
        removeCoins(player, coins);
        int gained = coins * coinValue();
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.addJenny(gained);
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(Component.translatable("bank.myhunterxh.deposited", gained), true);
    }

    /** Retira {@code coins} monedas del monedero al inventario. */
    public static void withdraw(ServerPlayer player, int coins) {
        if (coins <= 0) return;
        INenCapability cap = NenCapabilityProvider.get(player);
        int cost = coins * coinValue();
        if (cap.getJenny() < cost) {
            player.displayClientMessage(Component.translatable("bank.myhunterxh.not_enough"), true);
            return;
        }
        cap.addJenny(-cost);
        giveCoins(player, coins);
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(Component.translatable("bank.myhunterxh.withdrew", cost), true);
    }

    private static int countCoins(ServerPlayer player) {
        int total = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ModItems.JENNY.get())) total += s.getCount();
        }
        return total;
    }

    private static void removeCoins(ServerPlayer player, int count) {
        var inv = player.getInventory();
        int remaining = count;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ModItems.JENNY.get())) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
    }

    private static void giveCoins(ServerPlayer player, int count) {
        int remaining = count;
        while (remaining > 0) {
            int stackCount = Math.min(64, remaining);
            ItemStack coins = new ItemStack(ModItems.JENNY.get(), stackCount);
            if (!player.getInventory().add(coins)) {
                player.drop(coins, false);
            }
            remaining -= stackCount;
        }
    }
}
