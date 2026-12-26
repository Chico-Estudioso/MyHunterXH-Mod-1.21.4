package com.myhunterxh.items;

import com.myhunterxh.client.ClientScreenOpener;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hunt.Marks;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.hunt.Trails;
import com.myhunterxh.hunt.Trick;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Supplier;

/** Cuchillo para sacar las partes de una presa y, mientras no se tiene el Gyo, para marcarla. Al aire, abre el cuaderno de caza. */
public class HuntKnifeItem extends Item {

    /** Los usos del cuchillo corriente. */
    public static final int PLAIN_USES = 200;

    private final double steady;
    private final Supplier<Ingredient> repair;

    /** @param steady lo que ensancha las zonas buenas de los minijuegos (0.2 = un 20 %) */
    public HuntKnifeItem(double steady, Supplier<Ingredient> repair, Properties properties) {
        super(properties);
        this.steady = steady;
        this.repair = repair;
    }

    public double steady() { return steady; }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack with) { return repair.get().test(with); }

    /** En una presa viva, la marca. En las demás criaturas, como si fuera al aire. */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof Player || PreyBook.of(target) == null) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) Marks.withKnife(p, target);
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown() && Trick.has(player, Trick.RASTRO)) {
            if (player instanceof ServerPlayer p) {
                Trails.follow(p);
                p.getCooldowns().addCooldown(p.getItemInHand(hand).getItem(), Trails.REST_TICKS);
            }
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        if (level.isClientSide()) ClientScreenOpener.openHuntBook();
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        if (steady > 0) {
            Lore.add(tooltip, Component.translatable("hunt.myhunterxh.steady", Math.round(steady * 100)).withStyle(ChatFormatting.GREEN));
        }
        Lore.add(tooltip, Component.translatable("hunt.myhunterxh.knife_mark").withStyle(ChatFormatting.GRAY));
        Lore.add(tooltip, Component.translatable("hunt.myhunterxh.knife_use").withStyle(ChatFormatting.GRAY));
        Lore.add(tooltip, Component.translatable("hunt.myhunterxh.knife_book").withStyle(ChatFormatting.GRAY));
        Lore.add(tooltip, Component.translatable("hunt.myhunterxh.knife_wear", NenConfig.COMMON.huntKnifePreys.get() * stack.getMaxDamage() / PLAIN_USES)
                .withStyle(ChatFormatting.YELLOW));
    }
}
