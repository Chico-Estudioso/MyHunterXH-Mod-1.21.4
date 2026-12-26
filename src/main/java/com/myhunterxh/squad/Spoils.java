package com.myhunterxh.squad;

import com.myhunterxh.card.CardRarity;
import com.myhunterxh.card.Cards;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.shop.Bank;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Lo que hay en un cofre que se gana peleando. Una sola tabla para todos: el Jenny va por lo que paga un encargo a quien lo abre, y
 * {@code worth} dice lo difícil que era. Nada de aquí sale solo aquí.
 */
public final class Spoils {

    private Spoils() {}

    /** Lo que toca. {@code worth}: 1 si estaba reñido, menos si era pan comido y más si era peligroso. */
    public static List<ItemStack> roll(Spoil spoil, double worth, INenCapability cap, RandomSource random) {
        List<ItemStack> out = new ArrayList<>();
        double job = Missions.pay(cap, "caza", "").jenny() / (double) Bank.coinValue();
        switch (spoil) {
            case SMALL -> {
                jenny(out, job * 0.5 * worth);
                add(out, Items.COOKED_BEEF, 3 + random.nextInt(4));
                add(out, Items.ARROW, 8 + random.nextInt(9));
                if (random.nextDouble() < 0.35 * worth) add(out, ModItems.NEN_GEM.get(), 1);
            }
            case GOOD -> {
                jenny(out, job * worth);
                add(out, ModItems.NEN_GEM.get(), some(2 * worth, random));
                add(out, ModItems.AURA_VIAL.get(), 1);
                add(out, Items.COOKED_BEEF, 4 + random.nextInt(5));
                if (random.nextDouble() < 0.35 * worth) out.add(card(CardRarity.G, random));
            }
            case GREAT -> {
                jenny(out, job * 2 * worth);
                add(out, ModItems.REFINED_NEN_CRYSTAL.get(), Math.max(1, some(worth, random)));
                add(out, ModItems.AURA_VIAL.get(), 1 + some(worth, random));
                add(out, ModItems.NEN_GEM.get(), some(3 * worth, random));
                out.add(card(CardRarity.E, random));
            }
            case VEILED -> out.add(random.nextBoolean() ? new ItemStack(ModItems.GACHA_TOKEN.get()) : card(CardRarity.C, random));
        }
        return out;
    }

    static void fill(Container box, Spoil spoil, double worth, INenCapability cap, RandomSource random) {
        List<ItemStack> all = roll(spoil, worth, cap, random);
        int step = 2, at = 13 - (all.size() - 1); // en la fila de en medio, con un hueco entre cosa y cosa
        for (ItemStack stack : all) {
            box.setItem(Math.clamp(at, 0, box.getContainerSize() - 1), stack);
            at += step;
        }
        box.setChanged();
    }

    /** Un número entero que de media da {@code mean}. */
    private static int some(double mean, RandomSource random) { return (int) Math.floor(mean + random.nextDouble()); }

    private static void add(List<ItemStack> out, Item item, int count) { if (count > 0) out.add(new ItemStack(item, count)); }

    /** En monedas: lo que no cabe en una pila va en otra. */
    private static void jenny(List<ItemStack> out, double amount) {
        int most = new ItemStack(ModItems.JENNY.get()).getMaxStackSize();
        for (int n = Math.max(1, (int) Math.round(amount)); n > 0 && out.size() < 3; n -= most) add(out, ModItems.JENNY.get(), Math.min(n, most));
    }

    private static ItemStack card(CardRarity atLeast, RandomSource random) { return new ItemStack(ModItems.UTILITY_CARDS.get(Cards.random(random, atLeast).id()).get()); }
}
