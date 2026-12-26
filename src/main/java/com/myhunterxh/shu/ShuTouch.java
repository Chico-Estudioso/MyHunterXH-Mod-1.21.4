package com.myhunterxh.shu;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hatsu.CastAnim;
import com.myhunterxh.hatsu.CastFocus;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.items.ShuUtility;
import com.myhunterxh.nen.QuickUse;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Recubrir de aura lo que se empuña (周): agachado y clic derecho. La pregunta es la misma en los dos lados, para que el cliente no tense un arco que el servidor no tensa. */
public final class ShuTouch {

    private ShuTouch() {}

    /** ¿Es algo que se empuña? Un arma, una herramienta o lo que haga daño al golpear, sea del mod que sea. La comida y los bloques no. */
    public static boolean suits(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return ShuCategory.of(stack) != null || stack.getItem() instanceof ShuUtility
                || stack.getAttributeModifiers().modifiers().stream().anyMatch(e -> e.attribute().is(Attributes.ATTACK_DAMAGE));
    }

    /** ¿Este clic la recubre? Si ya lleva aura, no: el clic hace lo que haría siempre. */
    public static boolean wants(Player player, ItemStack stack) {
        if (!player.isShiftKeyDown() || !suits(stack)) return false;
        INenCapability cap = NenCapabilityProvider.get(player);
        return cap.isNenUnlocked() && cap.isNenActivated() && !QuickUse.SHU.isOff(cap)
                && cap.getCurrentAura() >= NenConfig.COMMON.imbueAuraCost.get()
                && NenImbuedItem.remainingTicks(stack, player.level().getGameTime()) <= NenConfig.COMMON.imbueRenewTicks.get();
    }

    /** La recubre, con su gesto. */
    public static boolean coat(ServerPlayer p, ItemStack stack) {
        if (!NenImbuedItem.imbue(stack, NenCapabilityProvider.get(p), p.level().getGameTime())) return false;
        NenCapabilityProvider.sync(p);
        CastAnim.release(p, CastFocus.EDGE);
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("block.enchantment_table.use"), SoundSource.PLAYERS, 0.7F, 1.4F);
        p.displayClientMessage(Component.translatable("combat.myhunterxh.shu", stack.getHoverName()), true);
        return true;
    }
}
