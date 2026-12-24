package com.myhunterxh.hunt;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.items.HuntArmorItem;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.GearLimit;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Lo que el equipo de caza hace mientras se lleva puesto: el aura del de espectro y el rango que pide tras renacer. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class HuntGear {

    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private HuntGear() {}

    @SubscribeEvent
    public static void onTick(final PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        double aura = 0;
        for (EquipmentSlot slot : WORN) {
            ItemStack stack = p.getItemBySlot(slot);
            if (!(stack.getItem() instanceof HuntArmorItem armor)) continue;
            HunterRank rank = GearLimit.missing(p, stack);
            if (rank != null) { // se lo quita solo: si no, bastaría con llevarlo puesto al renacer
                p.setItemSlot(slot, ItemStack.EMPTY);
                Harvest.give(p, stack);
                p.displayClientMessage(Component.translatable("innate.myhunterxh.gear", rank.getDisplayName()), true);
                continue;
            }
            aura += armor.set().auraBonus(HuntGrade.of(stack));
        }
        INenCapability cap = NenCapabilityProvider.get(p);
        if (Math.abs(aura - cap.hunt().gearAura()) < 1.0E-6) return;
        cap.hunt().setGearAura(aura);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(p);
    }

    @SubscribeEvent
    public static void onAttack(final AttackEntityEvent event) {
        ItemStack held = event.getEntity().getMainHandItem();
        if (HuntGrade.of(held) == null) return;
        HunterRank rank = GearLimit.missing(event.getEntity(), held);
        if (rank == null) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer p) p.displayClientMessage(Component.translatable("innate.myhunterxh.gear", rank.getDisplayName()), true);
    }
}
