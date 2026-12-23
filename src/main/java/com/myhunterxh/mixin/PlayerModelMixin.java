package com.myhunterxh.mixin;

import com.myhunterxh.client.pose.PlayerPoser;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Después de la animación del juego, la nuestra. Es la única forma de posar al jugador sin otra biblioteca. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/PlayerRenderState;)V", at = @At("TAIL"))
    private void myhunterxh$castPose(PlayerRenderState state, CallbackInfo ci) {
        PlayerPoser.apply((PlayerModel) (Object) this, state);
    }
}
