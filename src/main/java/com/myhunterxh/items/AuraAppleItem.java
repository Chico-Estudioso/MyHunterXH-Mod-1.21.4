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
 * <b>Manzana de Nen</b> (Alquimia Quimera básica). Al consumirla, acelera la <b>recarga de aura</b>
 * (×{@link #REGEN_BOOST}) durante {@link #BUFF_TICKS} ticks, con un enfriamiento de {@link #CD_TICKS}.
 * Se apoya en el mapa de cooldowns (auto-decrementado cada tick) para el buff y el enfriamiento.
 */
public class AuraAppleItem extends Item {

    public static final String BUFF_KEY = "aura_apple_buff";
    public static final String CD_KEY = "aura_apple_cd";
    public static final int BUFF_TICKS = 1200;   // 1 min de recarga acelerada
    public static final int CD_TICKS = 2400;     // 2 min de enfriamiento
    public static final float REGEN_BOOST = 2.0F;

    public AuraAppleItem(Properties properties) {
        super(properties);
    }

    /** Multiplicador de regeneración de aura mientras el buff esté activo (1.0 si no). */
    public static float regenBoost(INenCapability cap) {
        return cap.getHatsuCooldown(BUFF_KEY) > 0 ? REGEN_BOOST : 1.0F;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        INenCapability cap = NenCapabilityProvider.getOrNull(player);
        if (cap == null || !cap.isNenUnlocked()) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        if (cap.getHatsuCooldown(CD_KEY) > 0) {
            if (!level.isClientSide()) {
                int mins = (cap.getHatsuCooldown(CD_KEY) + 1199) / 1200;
                player.displayClientMessage(
                        Component.translatable("item.myhunterxh.nen_apple.cooldown", mins), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }

        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            cap.setHatsuCooldown(BUFF_KEY, BUFF_TICKS);
            cap.setHatsuCooldown(CD_KEY, CD_TICKS);
            NenCapabilityProvider.sync(sp);
            level.playSound(null, sp.blockPosition(),
                    ModSounds.vanilla("entity.generic.eat"), SoundSource.PLAYERS, 0.9F, 1.1F);
            if (!sp.getAbilities().instabuild) player.getItemInHand(hand).shrink(1);
            sp.displayClientMessage(Component.translatable("item.myhunterxh.nen_apple.active"), true);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Lore.add(tooltip, Component.translatable("item.myhunterxh.nen_apple.desc"));
    }
}
