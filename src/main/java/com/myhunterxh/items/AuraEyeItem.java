package com.myhunterxh.items;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.AuraEye;
import com.myhunterxh.story.underworld.UnderworldStory;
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

/** Ojo de Aura, el talismán del arco 2. Clic derecho: abre los nodos ({@link AuraEye}). */
public class AuraEyeItem extends Item {

    public AuraEyeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer p)) return InteractionResultHolder.success(player.getItemInHand(hand));
        INenCapability cap = NenCapabilityProvider.get(p);
        String refusal = refusal(p, cap);
        if (refusal != null) {
            p.displayClientMessage(Component.literal(refusal), true);
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        AuraEye.open(p, cap);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    /** Por qué no se puede usar ahora, o null si se puede. */
    private static String refusal(ServerPlayer p, INenCapability cap) {
        if (!cap.isNenUnlocked()) return "§7No sientes nada. Aún no has despertado tu Nen.";
        if (!UnderworldStory.canOpenNodes(p, cap)) return "§7Late en tu mano, pero no sabes despertarlo.";
        if (AuraEye.isOpen(cap)) return "§cTus nodos ya están abiertos.";
        if (AuraEye.isClosed(cap)) return "§8Tus nodos están cerrados: " + seconds(AuraEye.closedTicks(cap));
        if (AuraEye.restTicks(cap) > 0) return "§7El Ojo descansa: " + seconds(AuraEye.restTicks(cap));
        return null;
    }

    private static String seconds(int ticks) {
        int s = (ticks + 19) / 20;
        return s >= 60 ? s / 60 + " min " + s % 60 + " s" : s + " s";
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Lore.add(tooltip, Component.translatable("item.myhunterxh.ojo_de_aura.desc"));
        Lore.add(tooltip, Component.translatable("item.myhunterxh.ojo_de_aura.price"));
    }
}
