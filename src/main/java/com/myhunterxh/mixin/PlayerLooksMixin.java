package com.myhunterxh.mixin;

import com.myhunterxh.client.robe.Veil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lo que un jugador lleva y no se enseña. Solo cuenta mientras se le está dibujando: qué se esconde lo dice {@link Veil}. */
@Mixin(Player.class)
public abstract class PlayerLooksMixin {

    @Inject(method = "getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void myhunterxh$hideWorn(EquipmentSlot slot, CallbackInfoReturnable<ItemStack> cir) {
        if (Veil.hides((Player) (Object) this, slot)) cir.setReturnValue(ItemStack.EMPTY);
    }

    @Inject(method = "isModelPartShown(Lnet/minecraft/world/entity/player/PlayerModelPart;)Z", at = @At("HEAD"), cancellable = true)
    private void myhunterxh$hidePart(PlayerModelPart part, CallbackInfoReturnable<Boolean> cir) {
        if (Veil.hides((Player) (Object) this, part)) cir.setReturnValue(false);
    }
}
