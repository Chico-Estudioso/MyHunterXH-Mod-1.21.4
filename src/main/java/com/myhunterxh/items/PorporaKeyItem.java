package com.myhunterxh.items;

import com.myhunterxh.boss.Bosses;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Llave de la Pórpora Dimensión: solo funciona cuando el portador ha derrotado a todos los jefes de
 * Greed Island. Al usarla, entra al santuario de la Pórpora; usándola dentro, regresa al origen.
 * No se consume (es una llave reutilizable).
 */
public class PorporaKeyItem extends Item {

    public PorporaKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        if (Porpora.isInside(sp)) {
            Porpora.leave(sp);
            return InteractionResult.SUCCESS;
        }
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (cap == null || !Bosses.allDefeated(cap)) {
            sp.displayClientMessage(Component.translatable("porpora.myhunterxh.locked"), true);
            return InteractionResult.FAIL;
        }
        return Porpora.enter(sp) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }
}
