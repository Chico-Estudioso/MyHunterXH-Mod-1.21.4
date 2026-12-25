package com.myhunterxh.items;

import com.myhunterxh.card.CardDef;
import com.myhunterxh.card.CardItem;
import com.myhunterxh.card.Cards;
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
 * Carta de utilidad física. Como las de jefe, al usarla (clic derecho) se deposita en el Libro; el
 * efecto se ejecuta luego al usarla desde la interfaz del Libro.
 */
public class UtilityCardItem extends Item implements CardItem {

    private final String cardId;

    public UtilityCardItem(String cardId, Properties properties) {
        super(properties);
        this.cardId = cardId;
    }

    @Override
    public String cardId() {
        return cardId;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (cap == null) {
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        cap.addCard(cardId, 1);
        NenCapabilityProvider.sync(sp);
        if (!sp.getAbilities().instabuild) {
            sp.getItemInHand(hand).shrink(1);
        }
        sp.displayClientMessage(Component.translatable("card.myhunterxh.deposited",
                Component.translatable("item.myhunterxh.card_" + cardId)), true);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        CardDef def = Cards.byId(cardId);
        if (def != null) {
            tooltip.add(Component.translatable("card.myhunterxh.rarity",
                    Component.literal(def.rarity().name()).withStyle(def.rarity().color())));
        }
        Lore.add(tooltip, Component.translatable("card.desc.myhunterxh." + cardId));
        tooltip.add(Component.translatable("card.myhunterxh.deposit_hint"));
    }
}
