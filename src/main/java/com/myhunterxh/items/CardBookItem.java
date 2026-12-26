package com.myhunterxh.items;

import com.myhunterxh.card.CardItem;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.OpenCardBookPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * El Libro de cartas. Clic derecho abre la interfaz de tu colección; <b>shift</b>+clic derecho
 * deposita de golpe todas las cartas que lleves en el inventario.
 */
public class CardBookItem extends Item {

    public CardBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        if (sp.isShiftKeyDown()) {
            depositAll(sp);
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        PacketDistributor.sendToPlayer(sp, new OpenCardBookPacket());
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    /** Deposita en el Libro todas las cartas depositables del inventario. */
    private static void depositAll(ServerPlayer sp) {
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (cap == null) return;
        int total = 0;
        var inv = sp.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.getItem() instanceof CardItem card && card.cardId() != null) {
                cap.addCard(card.cardId(), st.getCount());
                total += st.getCount();
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        if (total > 0) {
            NenCapabilityProvider.sync(sp);
            sp.displayClientMessage(Component.translatable("book.myhunterxh.bulk", total), true);
        } else {
            sp.displayClientMessage(Component.translatable("book.myhunterxh.no_cards"), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                java.util.List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        Lore.add(tooltip, Component.translatable("item.myhunterxh.card_book.desc"));
        Lore.add(tooltip, Component.translatable("item.myhunterxh.card_book.desc2"));
    }
}

