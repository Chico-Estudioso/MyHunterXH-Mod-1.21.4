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
import net.minecraft.world.level.Level;

/**
 * Carta de invocación de jefe: al usarla, teletransporta al jugador a Greed Island y lo enfrenta al
 * siguiente antagonista canónico que aún no haya derrotado. Se consume al iniciar el combate.
 */
public class BossCardItem extends Item {

    public BossCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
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
        BossDef next = Bosses.firstUndefeated(cap);
        if (next == null) {
            sp.displayClientMessage(Component.translatable("boss.myhunterxh.all_done"), true);
            return InteractionResult.FAIL;
        }
        if (BossArena.start(sp, next, BossMode.NORMAL)) {
            if (!sp.getAbilities().instabuild) {
                sp.getItemInHand(hand).shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }
}
