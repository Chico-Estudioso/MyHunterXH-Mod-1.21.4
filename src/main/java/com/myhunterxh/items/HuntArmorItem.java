package com.myhunterxh.items;

import com.myhunterxh.hunt.HuntForge;
import com.myhunterxh.hunt.HuntSet;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.equipment.ArmorType;

import java.util.List;

/** Pieza de una armadura de caza. Lo que protege y lo que da lo pone la forja, según su letra. */
public class HuntArmorItem extends Item {

    private final HuntSet set;
    private final ArmorType type;

    public HuntArmorItem(HuntSet set, ArmorType type, Properties properties) {
        super(properties);
        this.set = set;
        this.type = type;
    }

    public HuntSet set() { return set; }
    public ArmorType armorType() { return type; }

    /** Aura máxima que da esta pieza, con su letra y su temple. */
    public double auraBonus(ItemStack stack) { return set.auraBonus(HuntGrade.of(stack)) * HuntForge.temperPower(HuntGrade.temper(stack)); }

    @Override
    public Component getName(ItemStack stack) { return HuntGrade.colored(super.getName(stack), stack); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        HuntGrade.line(stack, tooltip);
        double aura = auraBonus(stack);
        if (aura > 0) {
            tooltip.add(Component.translatable("hunt.myhunterxh.gear_aura", String.format(java.util.Locale.ROOT, "%.1f", aura * 100))
                    .withStyle(ChatFormatting.BLUE));
        }
    }
}
