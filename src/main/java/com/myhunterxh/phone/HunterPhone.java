package com.myhunterxh.phone;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.UUID;

/**
 * Utilidades del Teléfono de Cazador (Fase 10.4). El teléfono está bindeado al jugador que lo
 * recibe: su UUID se guarda en el {@code CustomData} del ítem. Si otro jugador lo recoge no puede
 * usarlo. Un teléfono sin dueño (p. ej. dado por comando) se vincula al primero que lo usa.
 */
public final class HunterPhone {

    private static final String TAG_OWNER = "PhoneOwner";

    private HunterPhone() {}

    /** Crea un teléfono ya vinculado a {@code player}. */
    public static ItemStack createFor(Player player) {
        ItemStack stack = new ItemStack(com.myhunterxh.common.registry.ModItems.HUNTER_PHONE.get());
        bind(stack, player);
        return stack;
    }

    public static void bind(ItemStack stack, Player player) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID(TAG_OWNER, player.getUUID());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** UUID del dueño, o null si el teléfono aún no está vinculado. */
    public static UUID getOwner(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTag();
        return tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
    }

    public static boolean isOwner(ItemStack stack, Player player) {
        UUID owner = getOwner(stack);
        return owner == null || owner.equals(player.getUUID());
    }
}
