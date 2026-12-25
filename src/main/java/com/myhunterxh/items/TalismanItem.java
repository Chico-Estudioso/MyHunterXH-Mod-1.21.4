package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.TalismanAttributes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Talisman de Nen ligado a un {@link NenType}. Clic derecho lo SINTONIZA (una sola ranura,
 * guardada en la capability): mientras esta sintonizado otorga su set de atributos escalado
 * por la afinidad con TU tipo de Nen (ver {@link TalismanAttributes}). Volver a usarlo lo
 * retira. No hace falta llevarlo encima una vez sintonizado.
 */
public class TalismanItem extends DescribedItem {

    private final NenType type;

    public TalismanItem(NenType type, Properties properties) {
        super(() -> Component.translatable("item.myhunterxh.talisman.desc", Component.translatable("nen.myhunterxh.type." + type.getSerialName())), properties);
        this.type = type;
    }

    public NenType getNenType() {
        return type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (cap == null || !cap.isNenUnlocked() || cap.getNenType() == NenType.UNKNOWN) {
            if (!level.isClientSide()) {
                player.displayClientMessage(
                        Component.translatable("item.myhunterxh.talisman.locked"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            boolean already = type.getSerialName().equals(cap.getAttunedTalisman());
            if (already) {
                cap.setAttunedTalisman("");
                refresh(serverPlayer, cap);
                player.displayClientMessage(Component.translatable(
                        "item.myhunterxh.talisman.removed",
                        Component.translatable(type.getTranslationKey())), true);
            } else {
                cap.setAttunedTalisman(type.getSerialName());
                refresh(serverPlayer, cap);
                int pct = Math.round(TalismanAttributes.affinity(cap.getNenType(), type) * 100.0F);
                player.displayClientMessage(Component.translatable(
                        "item.myhunterxh.talisman.attuned",
                        Component.translatable(type.getTranslationKey()), pct), true);
            }
            level.playSound(null, player.blockPosition(),
                    ModSounds.vanilla("block.amethyst_block.chime"), SoundSource.PLAYERS, 0.7F, 1.2F);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    private static void refresh(ServerPlayer player, INenCapability cap) {
        TalismanAttributes.apply(player, cap);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(player);
    }
}
