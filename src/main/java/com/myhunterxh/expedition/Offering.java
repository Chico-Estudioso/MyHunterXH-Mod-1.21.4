package com.myhunterxh.expedition;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.nameless.Tint;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.prestige.Pouch;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/** Devolverle a una Calamidad su Aliento: despierta, y aguantarla despierta tiene su premio. Cada intento gasta uno. */
public final class Offering {

    /** De cada mineral que se reconoce. */
    private static final int MINERALS = 3;
    private static final int TOKENS = 2;

    private Offering() {}

    /** Con el Aliento de esa guarida en la mano y su Calamidad ya dormida. True si ha despertado. */
    static boolean wake(ServerPlayer p, ContinentSite site) {
        ItemStack held = p.getMainHandItem();
        if (!held.is(BreathEncounter.breath(site.realm))) return false;
        if (!StoryEncounters.start(p, new BreathEncounter(p, site, true))) return false;
        held.shrink(1);
        return true;
    }

    static void reward(ServerPlayer p, INenCapability cap, Realm realm) {
        for (Mineral m : Mineral.values()) {
            if (m.isKnownWith(cap.innate().rebirths())) Pouch.give(p, new ItemStack(m.item(), MINERALS));
        }
        Pouch.give(p, new ItemStack(ModItems.GACHA_TOKEN.get(), TOKENS));
        Pouch.give(p, new ItemStack(ModItems.STAR_FRAGMENT.get()));
        Tint tint = tint(realm);
        boolean first = !cap.nameless().owns(tint.id);
        if (first) cap.nameless().own(tint.id);
        p.sendSystemMessage(first ? Component.translatable("expedition.myhunterxh.awake.first", tint.label())
                : Component.translatable("expedition.myhunterxh.awake.again"));
    }

    public static Tint tint(Realm realm) { return Tint.valueOf(realm.calamity.toUpperCase(Locale.ROOT)); }
}
