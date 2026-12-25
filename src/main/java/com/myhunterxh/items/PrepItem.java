package com.myhunterxh.items;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.quimera.Prep;
import com.myhunterxh.quimera.Preps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.Level;

import java.util.List;

/** Un preparado de la Mesa de Alquimia o una venda de ligamento. Se toma como cualquier comida, y las reglas las pone {@link Preps}. */
public class PrepItem extends Item {

    private final Prep prep;

    public PrepItem(Prep prep, Properties properties) {
        super(properties(prep, properties.stacksTo(16)));
        this.prep = prep;
    }

    private static Properties properties(Prep prep, Properties p) {
        return switch (prep) {
            case ARROZ -> p.food(food(8, 0.8F));
            case PAN -> p.food(food(6, 0.6F));
            case TE -> p.food(food(1, 0.1F), Consumables.DEFAULT_DRINK);
            case GOMINOLA -> p.food(food(2, 0.1F));
            // Ni la lente ni las vendas se comen: se ponen.
            default -> p.component(net.minecraft.core.component.DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.2F)
                    .animation(ItemUseAnimation.BRUSH).sound(SoundEvents.ARMOR_EQUIP_LEATHER).hasConsumeParticles(false).build());
        };
    }

    private static FoodProperties food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).alwaysEdible().build();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        INenCapability cap = NenCapabilityProvider.getOrNull(player);
        return cap == null || !cap.isNenUnlocked() ? InteractionResult.FAIL : super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack left = super.finishUsingItem(stack, level, entity);
        if (entity instanceof ServerPlayer p) Preps.take(p, prep);
        return left;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Lore.add(tooltip, prep.text().copy().withStyle(ChatFormatting.GRAY));
        Lore.add(tooltip, Component.translatable("prep.myhunterxh.lasts", Preps.ticks(prep) / 1200).withStyle(ChatFormatting.DARK_GRAY));
    }
}
