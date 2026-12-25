package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.RelicAttributes;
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
 * Reliquia única de un jefe (equipo de endgame obtenido en la Pórpora). Clic derecho la SINTONIZA
 * (una sola ranura de reliquia, guardada en la capability, aparte del talismán): mientras está
 * sintonizada otorga su set de atributos temático (ver {@link RelicAttributes}). Volver a usarla la
 * retira. No hace falta llevarla encima una vez sintonizada.
 */
public class RelicItem extends Item {

    private final String bossId;

    public RelicItem(String bossId, Properties properties) {
        super(properties);
        this.bossId = bossId;
    }

    public String getBossId() {
        return bossId;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (cap == null) {
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        boolean already = bossId.equals(cap.getEquippedRelic());
        cap.setEquippedRelic(already ? "" : bossId);
        RelicAttributes.apply(serverPlayer, cap);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(serverPlayer);
        player.displayClientMessage(Component.translatable(
                already ? "relic.myhunterxh.removed" : "relic.myhunterxh.attuned",
                Component.translatable("item.myhunterxh.relic_" + bossId)), true);
        level.playSound(null, player.blockPosition(),
                ModSounds.vanilla("block.amethyst_block.chime"), SoundSource.PLAYERS, 0.7F, 0.8F);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.myhunterxh.relic_" + bossId + ".desc"));
        tooltip.add(Component.translatable("relic.myhunterxh.hint"));
    }
}
