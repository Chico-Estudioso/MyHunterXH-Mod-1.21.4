package com.myhunterxh.items;

import com.myhunterxh.hunt.Wound;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.function.Supplier;

/** Arma hecha con piezas de caza. Pega como una espada de su letra, y casi no estropea lo que caza. */
public class HuntWeaponItem extends Item {

    private final Wound wound;
    private final Supplier<Ingredient> repair;

    public HuntWeaponItem(Wound wound, Supplier<Ingredient> repair, Properties properties) {
        super(properties);
        this.wound = wound;
        this.repair = repair;
    }

    public Wound wound() { return wound; }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack with) { return repair.get().test(with); }

    @Override
    public int getEnchantmentValue() { return 15; }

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
