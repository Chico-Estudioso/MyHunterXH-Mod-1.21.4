package com.myhunterxh.items;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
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
public class BossCardItem extends Item implements com.myhunterxh.card.CardItem {

    private final String bossId;

    public BossCardItem(String bossId, Properties properties) {
        super(properties);
        this.bossId = bossId == null ? "" : bossId;
    }

    public boolean isBlank() {
        return bossId.isEmpty();
    }

    @Override
    public String cardId() {
        return isBlank() ? null : com.myhunterxh.card.Cards.bossCardId(bossId);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        if (isBlank()) {
            sp.displayClientMessage(Component.translatable("item.myhunterxh.boss_card.hint"), true);
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        // Las cartas se usan desde el Libro: al usar la carta física, se deposita en tu colección.
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (cap == null) {
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        cap.addCard(com.myhunterxh.card.Cards.bossCardId(bossId), 1);
        NenCapabilityProvider.sync(sp);
        if (!sp.getAbilities().instabuild) {
            sp.getItemInHand(hand).shrink(1);
        }
        sp.displayClientMessage(Component.translatable("card.myhunterxh.deposited",
                Component.translatable("item.myhunterxh.boss_card_" + bossId)), true);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        if (isBlank()) {
            Lore.add(tooltip, Component.translatable("item.myhunterxh.boss_card.hint"));
        } else {
            com.myhunterxh.card.CardDef def = com.myhunterxh.card.Cards.byId(
                    com.myhunterxh.card.Cards.bossCardId(bossId));
            if (def != null) {
                tooltip.add(Component.translatable("card.myhunterxh.rarity",
                        Component.literal(def.rarity().name()).withStyle(def.rarity().color())));
            }
            Lore.add(tooltip, Component.translatable("card.desc.myhunterxh." + com.myhunterxh.card.Cards.bossCardId(bossId)));
            tooltip.add(Component.translatable("card.myhunterxh.deposit_hint"));
        }
    }
}
