package com.myhunterxh.nen.innate;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.items.HuntPartItem;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Set;

/**
 * Al renacer los objetos se quedan, pero los potentes del mod piden rango para usarse: si no, bastaría con guardarlos en
 * un cofre antes de entrar en el Palacio. Solo afecta a quien ha renacido, y nunca a lo de Minecraft.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class GearLimit {

    private static final Set<String> ONE_STAR = Set.of("aura_vial", "nen_apple", "aura_core");
    private static final Set<String> TWO_STARS = Set.of("shu_emblem", "shu_seal");
    private static final Set<String> THREE_STARS = Set.of("aura_max_vial", "nen_essence");

    private GearLimit() {}

    /** Rango que pide un objeto a quien ha renacido, o null si no pide ninguno. */
    public static HunterRank rankFor(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals(MyHunterXH.MOD_ID)) return null;
        String name = id.getPath();
        // El equipo de caza pide tantas estrellas como letras lleva por encima de D.
        Grade grade = stack.getItem() instanceof HuntPartItem ? null : HuntGrade.of(stack);
        if (grade != null) return grade == Grade.D ? null : HunterRank.values()[HunterRank.STAR_1.ordinal() + grade.ordinal() - 1];
        if (THREE_STARS.contains(name)) return HunterRank.STAR_3;
        if (TWO_STARS.contains(name) || name.startsWith("talisman_") || name.startsWith("relic_")) return HunterRank.STAR_2;
        return ONE_STAR.contains(name) ? HunterRank.STAR_1 : null;
    }

    /** El rango que le falta a este jugador para usarlo, o null si puede. */
    public static HunterRank missing(Player p, ItemStack stack) {
        if (stack.isEmpty() || p.isCreative() || !NenConfig.COMMON.rebirthGearLimit.get()) return null;
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        if (cap == null || !cap.innate().isReborn()) return null;
        HunterRank rank = rankFor(stack);
        return rank != null && cap.getHunterRank().ordinal() < rank.ordinal() ? rank : null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUse(final PlayerInteractEvent.RightClickItem event) {
        HunterRank rank = missing(event.getEntity(), event.getItemStack());
        if (rank == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        if (!event.getLevel().isClientSide()) {
            event.getEntity().displayClientMessage(Component.translatable("innate.myhunterxh.gear", rank.getDisplayName()), true);
        }
    }
}
