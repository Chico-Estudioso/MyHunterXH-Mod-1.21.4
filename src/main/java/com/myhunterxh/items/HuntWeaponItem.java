package com.myhunterxh.items;

import com.myhunterxh.hunt.Wound;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Arma hecha con piezas de caza. Pega como una espada de su letra, y casi no estropea lo que caza. */
public class HuntWeaponItem extends Item {

    private final Wound wound;

    public HuntWeaponItem(Wound wound, Properties properties) {
        super(properties);
        this.wound = wound;
    }

    public Wound wound() { return wound; }

    @Override
    public Component getName(ItemStack stack) { return HuntGrade.colored(super.getName(stack), stack); }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) { return true; }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        HuntGrade.line(stack, tooltip);
        tooltip.add(Component.translatable("hunt.myhunterxh.weapon_clean").withStyle(ChatFormatting.GRAY));
    }
}
