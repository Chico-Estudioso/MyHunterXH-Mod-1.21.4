package com.myhunterxh.items;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.expedition.Expedition;
import com.myhunterxh.island.IslandAccess;
import com.myhunterxh.island.IslandMap;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Llave de la Pórpora: fuera, lleva a la isla (se consigue al cerrar el arco 2); dentro, abre el mapa. No se gasta.
 */
public class PorporaKeyItem extends Item {

    public PorporaKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        if (Porpora.isInside(sp)) {
            // Mar adentro el plano de la isla no sirve: se abre el del Continente.
            if (Districts.isActThree(NenCapabilityProvider.get(sp)) && !IslandShape.isNear(sp.getX(), sp.getZ())) Expedition.openMap(sp);
            else IslandMap.open(sp);
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (!IslandAccess.canEnter(cap)) {
            sp.displayClientMessage(Component.translatable("porpora.myhunterxh.locked"), true);
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        if (BossArena.isInFight(sp.getUUID()) || StoryEncounters.isFighting(sp)) {
            sp.displayClientMessage(Component.translatable("porpora.myhunterxh.busy"), true);
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return IslandMap.enter(sp) ? InteractionResultHolder.success(player.getItemInHand(hand)) : InteractionResultHolder.fail(player.getItemInHand(hand));
    }
}
