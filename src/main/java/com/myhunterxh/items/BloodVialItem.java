package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * Vial de sangre de una criatura, obtenido con la app de Shu <b>Sangre mortal</b> (azada). Guarda en
 * su componente de datos el <b>id de la entidad</b> de la que procede; su tooltip muestra el nombre
 * del mob. Materia prima para futuras recetas (transfusiones, alquimia, etc.).
 */
public class BloodVialItem extends Item {

    private static final String TAG_MOB = "MobId";

    public BloodVialItem(Properties properties) {
        super(properties);
    }

    /** Crea {@code count} viales de sangre de la entidad dada. */
    public static ItemStack create(EntityType<?> type, int count) {
        ItemStack stack = new ItemStack(ModItems.BLOOD_VIAL.get(), count);
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_MOB, BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** Nombre del mob del vial, o {@code null} si está vacío/desconocido. */
    public static Component mobName(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        String id = data.copyTag().getString(TAG_MOB);
        if (id.isEmpty()) return null;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return null;
        return BuiltInRegistries.ENTITY_TYPE.getOptional(rl)
                .map(EntityType::getDescription)
                .orElse(Component.literal(id));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Component mob = mobName(stack);
        if (mob != null) {
            tooltip.add(Component.translatable("item.myhunterxh.blood_vial.of", mob));
        } else {
            tooltip.add(Component.translatable("item.myhunterxh.blood_vial.empty"));
        }
    }
}
