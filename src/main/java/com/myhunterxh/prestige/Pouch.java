package com.myhunterxh.prestige;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.HuntForge;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.items.HuntPartItem;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** El Zurrón de ecos, y todo lo que un jugador lleva encima contando con él. Lo que se fabrica con piezas o minerales pregunta aquí. */
public final class Pouch {

    private Pouch() {}

    /** Lo que el zurrón recoge solo. */
    public static boolean collects(ItemStack stack) {
        return stack.getItem() instanceof HuntPartItem || mineralOf(stack) != null || HuntForge.isTrophy(stack);
    }

    public static Mineral mineralOf(ItemStack stack) {
        for (Mineral m : Mineral.values()) if (stack.is(ModItems.MINERALS.get(m).get())) return m;
        return null;
    }

    /** Guarda lo que quepa y lo quita de {@code stack}. True si ha entrado algo. */
    public static boolean take(Player p, ItemStack stack) {
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        if (cap == null || !cap.prestige().uses(PrestigeTool.ZURRON) || !collects(stack)) return false;
        ItemStack left = cap.prestige().pouch().addItem(stack);
        if (left.getCount() == stack.getCount()) return false;
        stack.setCount(left.getCount());
        return true;
    }

    private static List<Container> places(Player p) {
        List<Container> out = new ArrayList<>();
        out.add(p.getInventory());
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        if (cap != null && cap.prestige().owns(PrestigeTool.ZURRON)) out.add(cap.prestige().pouch());
        return out;
    }

    /** Todo lo que lleva encima. */
    public static List<ItemStack> all(Player p) {
        List<ItemStack> out = new ArrayList<>();
        for (Container c : places(p)) for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) out.add(c.getItem(i));
        return out;
    }

    public static int count(Player p, Predicate<ItemStack> what) {
        return all(p).stream().filter(what).mapToInt(ItemStack::getCount).sum();
    }

    /** Gasta hasta {@code count}. Devuelve lo que ha faltado. */
    public static int spend(Player p, Predicate<ItemStack> what, int count) {
        for (Container c : places(p)) {
            for (int i = 0; i < c.getContainerSize() && count > 0; i++) {
                ItemStack s = c.getItem(i);
                if (s.isEmpty() || !what.test(s)) continue;
                int n = Math.min(count, s.getCount());
                s.shrink(n);
                count -= n;
                c.setChanged();
            }
        }
        return count;
    }

    /** Da algo: al zurrón si es de lo suyo y cabe; si no, al inventario o al suelo. */
    public static void give(Player p, ItemStack stack) {
        take(p, stack);
        if (!stack.isEmpty() && !p.getInventory().add(stack)) p.drop(stack, false);
    }

    /** Piezas de esa parte y de esa letra o mejores. */
    public static Predicate<ItemStack> parts(PartKind kind, Grade atLeast) {
        return s -> {
            Grade g = HuntGrade.of(s);
            return g != null && g.atLeast(atLeast) && s.getItem() instanceof HuntPartItem part && kind.accepts(part.kind());
        };
    }
}
