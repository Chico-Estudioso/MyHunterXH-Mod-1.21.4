package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Vial de Aura Máxima (Ciencia Quimera): consumible que aumenta tu <b>aura máxima</b> en
 * {@link #BOOST}, hasta un tope de {@link #CAP}. Pasado el tope deja de tener efecto (no puedes
 * subir indefinidamente). Requiere el Nen desbloqueado.
 */
public class AuraMaxVialItem extends Item {

    /** Aura máxima que añade cada vial. */
    public static final float BOOST = 20.0F;
    /** Tope de aura máxima extra que se puede acumular con estos viales. */
    public static final float CAP = 200.0F;

    public AuraMaxVialItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        INenCapability cap = NenCapabilityProvider.get(player);

        if (cap == null || !cap.isNenUnlocked()) {
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        if (cap.getBonusMaxAura() >= CAP) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("quimera.myhunterxh.max_aura_cap"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            float before = cap.getBonusMaxAura();
            cap.addBonusMaxAura(BOOST, CAP);
            float added = cap.getBonusMaxAura() - before;
            NenCapabilityProvider.sync(serverPlayer);
            level.playSound(null, player.blockPosition(),
                    ModSounds.vanilla("entity.generic.drink"), SoundSource.PLAYERS, 0.8F, 1.2F);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            serverPlayer.displayClientMessage(
                    Component.translatable("quimera.myhunterxh.max_aura_up", (int) added), true);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.myhunterxh.aura_max_vial.desc", (int) BOOST, (int) CAP));
    }
}
