package com.myhunterxh.prestige;

import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.items.HuntPartItem;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.OpenOfferingPacket;
import com.myhunterxh.story.palace.PalaceStory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Volver a renacer. La primera vez lo hace el Primero sin preguntar; de la segunda a la quinta se le pide, y a cambio quiere una
 * pieza de caza de una especie que no se le haya enseñado nunca. La letra que pide sube cada vez ({@link PrestigeState#asked}).
 */
public final class Offering {

    /** La estrella que pide. La segunda vida es más corta que las demás: con cuatro basta. */
    public static HunterRank rank(INenCapability cap) { return cap.innate().rebirths() <= 1 ? HunterRank.STAR_4 : HunterRank.STAR_5; }

    private Offering() {}

    /** ¿Espera algo de este jugador? No antes de que lo haga renacer él, ni después de la quinta. */
    public static boolean isWaiting(INenCapability cap) { return PrestigeState.asked(cap.innate()) != null; }

    public static boolean hasRank(INenCapability cap) { return cap.getHunterRank().ordinal() >= rank(cap).ordinal(); }

    /** Le vale: de la letra que pide o mejor, y de una especie nueva para él. */
    public static boolean accepts(INenCapability cap, ItemStack stack) {
        Grade asked = PrestigeState.asked(cap.innate()), grade = HuntGrade.of(stack);
        String prey = HuntPartItem.preyOf(stack);
        return asked != null && grade != null && grade.atLeast(asked) && stack.getItem() instanceof HuntPartItem
                && PreyBook.byId(prey) != null && !cap.prestige().hasOffered(prey);
    }

    /** Lo que lleva encima que le vale, sin repetir. */
    public static List<ItemStack> choices(Player p) {
        Map<String, ItemStack> out = new LinkedHashMap<>();
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        if (cap != null) for (ItemStack s : Pouch.all(p)) if (accepts(cap, s)) out.putIfAbsent(idOf(s), s);
        return new ArrayList<>(out.values());
    }

    /** Cómo se nombra una pieza al elegirla: las iguales son la misma. */
    public static String idOf(ItemStack stack) {
        Grade grade = HuntGrade.of(stack);
        return grade == null || !(stack.getItem() instanceof HuntPartItem part) ? ""
                : part.kind().id + "|" + HuntPartItem.preyOf(stack) + "|" + grade.name();
    }

    public static void open(ServerPlayer p) {
        com.myhunterxh.nameless.NamelessTrip.again(p);
        if (isWaiting(NenCapabilityProvider.get(p))) PacketDistributor.sendToPlayer(p, new OpenOfferingPacket());
    }

    /** Entrega esa pieza y renace. */
    public static void give(ServerPlayer p, String id) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (id.isEmpty() || !p.isAlive() || !isWaiting(cap) || !hasRank(cap) || !PalaceStory.isBeforeFirst(p)) return;
        ItemStack given = choices(p).stream().filter(s -> idOf(s).equals(id)).findFirst().orElse(ItemStack.EMPTY);
        if (given.isEmpty()) return;
        String prey = HuntPartItem.preyOf(given);
        if (Pouch.spend(p, s -> idOf(s).equals(id), 1) > 0) return;
        cap.prestige().offer(prey);
        PalaceStory.fall(p, "");
    }
}
