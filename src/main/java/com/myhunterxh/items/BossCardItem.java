package com.myhunterxh.items;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Carta de Greed Island. Una <b>carta en blanco</b> ({@code bossId} vacío) es la base que se craftea
 * con un catalizador para obtener la carta de un jefe concreto. Una <b>carta de jefe</b> reta a ESE
 * jefe en Greed Island (versión normal/nerfeada), respetando la progresión: solo funciona contra el
 * jefe "frontera" (el siguiente sin derrotar). Se consume al iniciar el combate.
 */
public class BossCardItem extends Item {

    private final String bossId;

    public BossCardItem(String bossId, Properties properties) {
        super(properties);
        this.bossId = bossId == null ? "" : bossId;
    }

    public boolean isBlank() {
        return bossId.isEmpty();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        if (isBlank()) {
            sp.displayClientMessage(Component.translatable("item.myhunterxh.boss_card.hint"), true);
            return InteractionResult.SUCCESS;
        }
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (cap == null || !cap.isNenUnlocked()) {
            sp.displayClientMessage(Component.translatable("boss.myhunterxh.locked"), true);
            return InteractionResult.FAIL;
        }
        if (BossArena.isInFight(sp.getUUID())) {
            sp.displayClientMessage(Component.translatable("boss.myhunterxh.already"), true);
            return InteractionResult.FAIL;
        }
        if (cap.hasDefeatedBoss(bossId)) {
            sp.displayClientMessage(Component.translatable("card.myhunterxh.beaten"), true);
            return InteractionResult.FAIL;
        }
        BossDef def = Bosses.byId(bossId);
        if (def == null) {
            return InteractionResult.FAIL;
        }
        BossDef next = Bosses.firstUndefeated(cap);
        if (next == null || !next.id().equals(bossId)) {
            Component nextName = next == null ? Component.empty() : next.type().get().getDescription();
            sp.displayClientMessage(Component.translatable("card.myhunterxh.not_yet", nextName), true);
            return InteractionResult.FAIL;
        }
        if (BossArena.start(sp, def, BossMode.NORMAL)) {
            if (!sp.getAbilities().instabuild) {
                sp.getItemInHand(hand).shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        if (isBlank()) {
            tooltip.add(Component.translatable("item.myhunterxh.boss_card.hint"));
        } else {
            com.myhunterxh.card.CardDef def = com.myhunterxh.card.Cards.byId(
                    com.myhunterxh.card.Cards.bossCardId(bossId));
            if (def != null) {
                tooltip.add(Component.translatable("card.myhunterxh.rarity",
                        Component.literal(def.rarity().name()).withStyle(def.rarity().color())));
            }
            tooltip.add(Component.translatable("item.myhunterxh.boss_card_" + bossId + ".desc"));
        }
    }
}
