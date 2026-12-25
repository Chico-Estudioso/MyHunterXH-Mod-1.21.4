package com.myhunterxh.card;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.island.IslandAccess;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Lógica central de "usar una carta de la colección" (desde el Libro o el comando temporal). Resuelve
 * el efecto según la categoría y, si se aplica, consume una unidad de la colección del jugador.
 */
public final class CardUse {

    private static final java.util.Set<String> TRAVEL = java.util.Set.of("return", "sanctuary");

    private CardUse() {}

    /** La recarga de cada carta va con las de los Hatsus: se guarda, baja y se sincroniza igual que ellas. */
    public static String rechargeKey(String cardId) {
        return "card_" + cardId;
    }

    /** Ticks que faltan para poder repetir esta carta. */
    public static int recharging(INenCapability cap, CardDef card) {
        return cap.getHatsuCooldown(rechargeKey(card.id()));
    }

    /** Ticks que tarda en recargarse. Las de jefe no recargan: solo sirven una vez. */
    public static int rechargeTicks(CardDef card) {
        return card.category() == CardCategory.BOSS ? 0 : NenConfig.COMMON.cardRechargeSeconds(card.rarity()) * 20;
    }

    /** Un tiempo como se lee en un reloj: 4:05. */
    public static String clock(int ticks) {
        int s = (ticks + 19) / 20;
        return String.format(java.util.Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    public static boolean use(ServerPlayer player, String cardId) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (cap == null) return false;
        if (cap.getCardCount(cardId) <= 0) {
            player.displayClientMessage(Component.translatable("card.myhunterxh.none"), true);
            return false;
        }
        CardDef def = Cards.byId(cardId);
        if (def == null) {
            player.displayClientMessage(Component.translatable("card.myhunterxh.none"), true);
            return false;
        }
        int left = recharging(cap, def);
        if (left > 0) {
            player.displayClientMessage(Component.translatable("card.myhunterxh.cannot.recharge", clock(left)), true);
            return false;
        }
        // En un combate de jefe: pocas cartas, y ninguna que te saque de ahí.
        if (BossArena.isInFight(player.getUUID()) && def.category() != CardCategory.BOSS) {
            if (TRAVEL.contains(cardId)) {
                player.displayClientMessage(Component.translatable("card.myhunterxh.cannot.fight"), true);
                return false;
            }
            if (def.category() != CardCategory.COSMETIC && BossArena.cardsLeft(player) <= 0) {
                player.displayClientMessage(Component.translatable("card.myhunterxh.cannot.limit",
                        NenConfig.COMMON.cardBossLimit.get()), true);
                return false;
            }
        }
        // En el Continente las cartas de la isla no saben dónde están, hasta que se libera el distrito.
        if (Porpora.isInside(player) && !BossArena.isInFight(player.getUUID()) && def.category() != CardCategory.COSMETIC
                && !Districts.allowsCards(cap.expedition(), ContinentShape.realmAt(player.getX(), player.getZ()))) {
            player.displayClientMessage(Component.translatable("card.myhunterxh.cannot.continent"), true);
            return false;
        }
        boolean applied;
        if (def.category() == CardCategory.BOSS) {
            String bossId = cardId.startsWith("boss_") ? cardId.substring("boss_".length()) : cardId;
            applied = useBoss(player, cap, bossId);
        } else if (def.effect() != null) {
            applied = def.effect().apply(player);
        } else {
            player.displayClientMessage(Component.translatable("card.myhunterxh.no_effect"), true);
            return false;
        }
        if (applied) {
            if (def.category() != CardCategory.BOSS && def.category() != CardCategory.COSMETIC) BossArena.cardUsed(player);
            cap.consumeCard(cardId, 1);
            cap.setHatsuCooldown(rechargeKey(cardId), rechargeTicks(def));
            NenCapabilityProvider.sync(player);
        }
        return applied;
    }

    /** Inicia el combate de jefe (Greed Island, normal) respetando la progresión frontera. */
    private static boolean useBoss(ServerPlayer player, INenCapability cap, String bossId) {
        if (!cap.isNenUnlocked()) {
            player.displayClientMessage(Component.translatable("boss.myhunterxh.locked"), true);
            return false;
        }
        if (BossArena.isInFight(player.getUUID())) {
            player.displayClientMessage(Component.translatable("boss.myhunterxh.already"), true);
            return false;
        }
        if (cap.hasDefeatedBoss(bossId)) {
            player.displayClientMessage(Component.translatable("card.myhunterxh.beaten"), true);
            return false;
        }
        BossDef def = Bosses.byId(bossId);
        if (def == null) return false;
        BossDef next = Bosses.firstUndefeated(cap);
        if (next == null || !next.id().equals(bossId)) {
            Component nextName = next == null ? Component.empty() : next.type().get().getDescription();
            player.displayClientMessage(Component.translatable("card.myhunterxh.not_yet", nextName), true);
            return false;
        }
        // La primera carta funciona en cualquier sitio; las demás, solo dentro de la isla.
        if (cap.hasDefeatedBoss(Bosses.ordered().getFirst().id()) && !Porpora.isInside(player)) {
            IslandAccess.giveKey(player);
            player.displayClientMessage(Component.translatable("card.myhunterxh.only_island"), false);
            return false;
        }
        if (!BossArena.start(player, def, BossMode.NORMAL)) return false;
        BossArena.paidWith(player, Cards.bossCardId(bossId));
        return true;
    }
}
