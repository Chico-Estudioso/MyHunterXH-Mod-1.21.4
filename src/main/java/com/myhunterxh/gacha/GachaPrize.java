package com.myhunterxh.gacha;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.mau.MauRarity;
import com.myhunterxh.nen.mau.MauRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Tabla de premios del Gacha. Una tirada ya no da <b>solo</b> Maus: el Mau extra de tu tipo sigue
 * siendo el premio gordo, pero hay una variedad de recompensas (Jenny, viales, fichas extra, Manzana
 * de Nen y cartas) para que la tirada <b>siempre</b> dé algo, incluso cuando ya tienes todos los Maus
 * de tu tipo. Todo se aplica en servidor; devuelve una etiqueta ya formateada para la pantalla.
 */
public final class GachaPrize {

    private GachaPrize() {}

    /** Cartas que pueden salir del Gacha (utilidad/bestia/cosmética; registradas en UTILITY_CARDS). */
    private static final String[] CARD_POOL = {
            "swiftness", "night_vision", "water_breathing",
            "beast_ox", "beast_wolf", "beast_falcon",
            "cosmetic_glow", "cosmetic_sparkle"
    };

    private record Outcome(int weight, Supplier<String> apply) {}

    /**
     * Tira una vez: elige un premio ponderado, lo entrega al jugador y devuelve la etiqueta a mostrar.
     * (El coste en fichas ya lo ha descontado quien llama.)
     */
    public static String grant(ServerPlayer player, INenCapability cap) {
        String mau = Gacha.roll(cap); // Mau extra disponible de tu tipo, o null si ya los tienes todos
        List<Outcome> table = new ArrayList<>();

        // Premio gordo: un Mau extra de tu tipo (solo si queda alguno por desbloquear).
        if (mau != null) {
            table.add(new Outcome(10, () -> giveMau(player, cap, mau)));
        }
        // Jenny (monedero) — el relleno más común.
        table.add(new Outcome(20, () -> giveJenny(player, cap, 500)));
        table.add(new Outcome(8, () -> giveJenny(player, cap, 1500)));
        table.add(new Outcome(2, () -> giveJenny(player, cap, 4000)));
        // Fichas de Gacha extra (pity suave: te deja seguir tirando).
        table.add(new Outcome(10, () -> giveItem(player, ModItems.GACHA_TOKEN.get(), 1,
                "§d+1 Ficha de Gacha")));
        // Viales de aura.
        table.add(new Outcome(15, () -> giveItem(player, ModItems.AURA_VIAL.get(), 1, "§bVial de Aura")));
        table.add(new Outcome(6, () -> giveItem(player, ModItems.AURA_VIAL.get(), 2, "§b2× Vial de Aura")));
        table.add(new Outcome(3, () -> giveItem(player, ModItems.AURA_MAX_VIAL.get(), 1,
                "§3Vial de Aura Máx.")));
        // Manzana de Nen.
        table.add(new Outcome(6, () -> giveItem(player, ModItems.NEN_APPLE.get(), 1, "§cManzana de Nen")));
        // Carta aleatoria del acervo.
        table.add(new Outcome(8, () -> giveCard(player)));

        int total = 0;
        for (Outcome o : table) total += o.weight();
        int pick = ThreadLocalRandom.current().nextInt(total);
        for (Outcome o : table) {
            pick -= o.weight();
            if (pick < 0) return o.apply().get();
        }
        return table.get(table.size() - 1).apply().get(); // inalcanzable, por seguridad
    }

    // ── Entregas concretas ────────────────────────────────────────────────────

    private static String giveMau(ServerPlayer player, INenCapability cap, String id) {
        cap.unlockMau(id);
        NenCapabilityProvider.sync(player);
        MauRarity rar = MauRegistry.rarityOf(id);
        String name = Component.translatable("mau.myhunterxh." + id).getString();
        player.displayClientMessage(Component.translatable("mau.myhunterxh.unlocked",
                Component.translatable("mau.myhunterxh." + id)), false);
        return rar.colorCode() + "Mau: " + name + " §7(" + rar.display() + ")";
    }

    private static String giveJenny(ServerPlayer player, INenCapability cap, int amount) {
        cap.addJenny(amount);
        NenCapabilityProvider.sync(player);
        return "§a+" + amount + " Jenny";
    }

    private static String giveCard(ServerPlayer player) {
        String cardId = CARD_POOL[ThreadLocalRandom.current().nextInt(CARD_POOL.length)];
        DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> holder = ModItems.UTILITY_CARDS.get(cardId);
        if (holder == null) return giveJenny(player, NenCapabilityProvider.get(player), 500); // fallback
        String name = Component.translatable("item.myhunterxh.card_" + cardId).getString();
        return giveItem(player, holder.get(), 1, "§eCarta: " + name);
    }

    private static String giveItem(ServerPlayer player, Item item, int count, String label) {
        ItemStack stack = new ItemStack(item, count);
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        return label;
    }
}
