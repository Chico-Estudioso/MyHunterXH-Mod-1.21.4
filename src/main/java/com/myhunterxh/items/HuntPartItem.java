package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.Harvest;
import com.myhunterxh.hunt.HuntForge;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/** Una pieza sacada de una presa. Guarda de quién era y su letra; las iguales se apilan. */
public class HuntPartItem extends Item {

    private static final String PREY = "Prey";

    private final PartKind kind;

    public HuntPartItem(PartKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public PartKind kind() { return kind; }

    public static ItemStack create(PartKind kind, String prey, Grade grade, int count) {
        ItemStack stack = new ItemStack(ModItems.HUNT_PARTS.get(kind).get(), count);
        CompoundTag tag = new CompoundTag();
        tag.putString(PREY, prey);
        tag.putByte(HuntGrade.KEY, (byte) grade.ordinal());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static String preyOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString(PREY);
    }

    @Override
    public Component getName(ItemStack stack) {
        Prey prey = PreyBook.byId(preyOf(stack));
        Grade grade = HuntGrade.of(stack);
        if (prey == null || grade == null) return super.getName(stack);
        return Component.translatable("item.myhunterxh.hunt_part.of", super.getName(stack), prey.name()).withColor(grade.color);
    }

    /** Una insignia se entrega con clic derecho. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        Grade grade = HuntGrade.of(held);
        if (kind != PartKind.BADGE || grade == null) return InteractionResultHolder.pass(player.getItemInHand(hand));
        if (player instanceof ServerPlayer p) {
            String prey = preyOf(held);
            int rep = Harvest.turnInBadge(p, prey, grade);
            held.shrink(1);
            p.displayClientMessage(Component.translatable(Harvest.isHunter(prey) ? "hunt.myhunterxh.badge_mafia" : "hunt.myhunterxh.badge_association",
                    rep), true);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        HuntGrade.line(stack, tooltip);
        if (kind == PartKind.BADGE) {
            Lore.add(tooltip, Component.translatable("hunt.myhunterxh.badge_use").withStyle(ChatFormatting.GRAY));
            return;
        }
        for (Component use : HuntForge.usesOf(kind)) tooltip.add(Component.literal("· ").append(use).withStyle(ChatFormatting.GRAY));
    }
}
