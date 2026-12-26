package com.myhunterxh.mixin;

import com.myhunterxh.client.pose.PlayerPoser;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Después de la animación del juego, la nuestra. Es la única forma de posar al jugador sin otra biblioteca. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

    private static final String SETUP = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V";

    /** El juego no devuelve a su sitio todo lo que nosotros movemos: sin esto, la postura se quedaría puesta. */
    @Inject(method = SETUP, at = @At("HEAD"))
    private void myhunterxh$fromScratch(LivingEntity who, float walk, float walkSpeed, float age, float headYaw, float headPitch, CallbackInfo ci) {
        PlayerPoser.reset((PlayerModel<?>) (Object) this);
    }

    @Inject(method = SETUP, at = @At("TAIL"))
    private void myhunterxh$castPose(LivingEntity who, float walk, float walkSpeed, float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (who instanceof AbstractClientPlayer player) PlayerPoser.apply((PlayerModel<?>) (Object) this, player, walkSpeed, age, headPitch);
    }
}
