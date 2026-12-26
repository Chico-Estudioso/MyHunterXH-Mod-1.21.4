package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Cofrecito de Básicos (Ciencia Quimera / Mercader Temático). Se compra con reputación (gating del
 * catálogo) y al usarlo entrega un <b>mini-lote aleatorio</b> de ítems básicos del mercader
 * ambulante.
 */
public class BasicsChestItem extends DescribedItem {

    public BasicsChestItem(Properties properties) {
        super(() -> Component.translatable("item.myhunterxh.basics_chest.desc"), properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            Item[] pool = {
                    ModItems.BASE_RICE.get(), ModItems.AURA_WHEAT.get(), ModItems.JASMINE_CRYSTAL.get(),
                    ModItems.SILVER_DISC.get(), ModItems.QUETELIN_CUBE.get()
            };
            RandomSource rng = sp.getRandom();
            for (int i = 0; i < 3; i++) {
                ItemStack give = new ItemStack(pool[rng.nextInt(pool.length)], 1 + rng.nextInt(3));
                if (!sp.getInventory().add(give)) sp.drop(give, false);
            }
            stack.shrink(1);
            level.playSound(null, sp.blockPosition(),
                    ModSounds.vanilla("block.chest.open"), SoundSource.PLAYERS, 0.8F, 1.2F);
            sp.displayClientMessage(Component.translatable("quimera.myhunterxh.chest_opened"), true);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}
