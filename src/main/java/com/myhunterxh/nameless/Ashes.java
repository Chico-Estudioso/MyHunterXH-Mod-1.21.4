package com.myhunterxh.nameless;

import com.myhunterxh.card.CardDef;
import com.myhunterxh.card.CardRarity;
import com.myhunterxh.card.Cards;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.prestige.Pouch;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** La ceniza de eco: cuánta se gana, y en qué se gasta. Nada de lo que da pega más fuerte. */
public final class Ashes {

    /** Lo que suma como mucho llevar una racha: la mitad más, a los cincuenta ecos sin caer. */
    private static final int STREAK_TOP = 50;
    /** Lo que cuesta otra copia de un trofeo que ya se ha ganado. */
    public static final int TROPHY = 40;

    private Ashes() {}

    /** Lo que deja un eco. {@code depth} ya es la hondura que cuenta. */
    public static int ofEcho(int depth, boolean greater) { return (2 + depth / 2) * (greater ? 4 : 1); }

    /** Lo que da cerrar una grieta. */
    public static int ofRift(int depth) { return 15 + 3 * depth; }

    /** Las da y avisa. Devuelve cuántas han sido. */
    static int give(ServerPlayer p, int amount) {
        int n = (int) Math.round(amount * NenConfig.COMMON.ashMult.get());
        if (n <= 0) return 0;
        NenCapabilityProvider.get(p).nameless().addAsh(n);
        p.displayClientMessage(NamelessTrip.tr("ash", n).copy().withColor(0xD8D2C8), true);
        return n;
    }

    /** Con lo que añade la racha. */
    static int withStreak(int amount, int streak) { return amount + amount * Math.min(streak, STREAK_TOP) / 100; }

    /** Una carta al Libro, de esa rareza o mejor. */
    static Component card(ServerPlayer p, CardRarity atLeast) {
        INenCapability cap = NenCapabilityProvider.get(p);
        CardDef card = Cards.random(p.getRandom(), atLeast);
        cap.addCard(card.id(), 1);
        NenCapabilityProvider.sync(p);
        return Cards.name(card);
    }

    static void trophy(ServerPlayer p, String boss) {
        ItemStack stack = new ItemStack(ModBlocks.TROPHIES.get(boss).get());
        p.sendSystemMessage(NamelessTrip.tr("trophy", stack.getHoverName()));
        Pouch.give(p, stack);
    }

    // ── La tienda ─────────────────────────────────────────────────────────────

    static void buy(ServerPlayer p, String id) {
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        Honor honor = Honor.byId(id);
        Tint tint = Tint.byId(id);
        Goods goods = Goods.byId(id);
        String boss = id.startsWith("trophy_") ? id.substring(7) : "";
        if (honor != null && honor.price > 0 && !state.owns(id)) {
            if (pay(p, state, honor.price)) state.own(id);
        } else if (tint != null && !state.owns(id) && (tint.boss.isEmpty() || state.trophies().contains(tint.boss))) {
            if (pay(p, state, tint.price)) state.own(id);
        } else if (goods != null) {
            if (pay(p, state, goods.price)) p.sendSystemMessage(NamelessTrip.tr("bought", goods.hand(p)));
        } else if (state.trophies().contains(boss) && pay(p, state, TROPHY)) {
            trophy(p, boss);
        }
    }

    private static boolean pay(ServerPlayer p, NamelessState state, int price) {
        if (state.ash() < price) {
            p.displayClientMessage(NamelessTrip.tr("poor"), true);
            return false;
        }
        state.addAsh(-price);
        p.playNotifySound(ModSounds.vanilla("block.sand.place"), SoundSource.PLAYERS, 1.0F, 0.7F);
        return true;
    }

    /** Se lo pone o, si ya lo lleva, se lo quita. */
    static void wear(ServerPlayer p, String id) {
        INenCapability cap = NenCapabilityProvider.get(p);
        NamelessState state = cap.nameless();
        if (!state.owns(id)) return;
        if (Honor.byId(id) != null) {
            state.setTitle(state.title().equals(id) ? "" : id);
            p.refreshDisplayName();
            p.refreshTabListName();
        } else if (Tint.byId(id) != null) {
            state.setTint(state.tint().equals(id) ? "" : id);
            NenCapabilityProvider.sync(p);
            NenCapabilityProvider.syncToTracking(p);
        }
    }
}
