package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Cofrecito de Básicos (Ciencia Quimera / Mercader Temático). Se compra con reputación (gating del
 * catálogo) y al usarlo entrega un <b>mini-lote aleatorio</b> de ítems básicos del mercader
 * ambulante.
 */
public class BasicsChestItem extends Item {

    public BasicsChestItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            Item[] pool = {
                    ModItems.BASE_RICE.get(), ModItems.AURA_WHEAT.get(), ModItems.LIGHT_FATE_THREAD.get(),
                    ModItems.FIRE_ROACH_LEG.get(), ModItems.JASMINE_CRYSTAL.get(), ModItems.SILVERWHITE_HIDE.get(),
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
        return InteractionResult.SUCCESS;
    }
}
