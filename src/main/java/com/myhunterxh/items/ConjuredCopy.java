package com.myhunterxh.items;

import com.myhunterxh.MyHunterXH;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.GrindstoneEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Lo que sale de Copiar Objeto: vale para usarlo, no para quedárselo. Se deshace solo al cumplirse su hora, esté en la mochila de
 * quien esté, y ni el yunque ni la piedra de afilar lo aceptan: si no, sería una fábrica de encantamientos.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ConjuredCopy {

    private static final String UNTIL = "myhunterxh_copy_until";

    private ConjuredCopy() {}

    /** Una copia que no se desgasta y dura hasta ese tick del mundo. */
    public static ItemStack of(ItemStack original, long until) {
        ItemStack copy = original.copyWithCount(1);
        // Sin durabilidad ni se gasta ni se puede juntar con otra en la mesa para sacar una de verdad.
        copy.remove(DataComponents.DAMAGE);
        copy.remove(DataComponents.MAX_DAMAGE);
        CustomData.update(DataComponents.CUSTOM_DATA, copy, tag -> tag.putLong(UNTIL, until));
        return copy;
    }

    private static long until(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(UNTIL)) return 0L;
        CompoundTag tag = data.copyTag();
        return tag.getLong(UNTIL);
    }

    public static boolean isCopy(ItemStack stack) { return !stack.isEmpty() && until(stack) > 0L; }

    @SubscribeEvent
    public static void onPlayerTick(final PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        Inventory bag = p.getInventory();
        long now = p.level().getGameTime();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            long until = stack.isEmpty() ? 0L : until(stack);
            if (until == 0L || until > now) continue;
            p.displayClientMessage(Component.translatable("hatsu.myhunterxh.copy_object.gone", stack.getHoverName()), true);
            bag.setItem(i, ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public static void onAnvil(final AnvilUpdateEvent event) {
        if (isCopy(event.getLeft()) || isCopy(event.getRight())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onGrindstone(final GrindstoneEvent.OnPlaceItem event) {
        if (isCopy(event.getTopItem()) || isCopy(event.getBottomItem())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTooltip(final ItemTooltipEvent event) {
        if (event.getEntity() == null || !isCopy(event.getItemStack())) return;
        long left = Math.max(0L, until(event.getItemStack()) - event.getEntity().level().getGameTime()) / 20L;
        event.getToolTip().add(1, Component.translatable("hatsu.myhunterxh.copy_object.tooltip", left / 60, String.format("%02d", left % 60))
                .withStyle(net.minecraft.ChatFormatting.GREEN));
    }
}
