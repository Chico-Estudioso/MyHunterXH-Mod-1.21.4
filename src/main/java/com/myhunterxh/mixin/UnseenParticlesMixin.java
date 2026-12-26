package com.myhunterxh.mixin;

import com.myhunterxh.nen.in.Unseen;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Las partículas de lo que alguien hace escondido con In solo le llegan a quien lo ve. Las reglas, en {@link Unseen}. */
@Mixin(ServerLevel.class)
public abstract class UnseenParticlesMixin {

    @Inject(method = "sendParticles(Lnet/minecraft/server/level/ServerPlayer;ZDDDLnet/minecraft/network/protocol/Packet;)Z",
            at = @At("HEAD"), cancellable = true)
    private void myhunterxh$hide(ServerPlayer viewer, boolean far, double x, double y, double z, Packet<?> packet, CallbackInfoReturnable<Boolean> cir) {
        if (Unseen.hides(viewer)) cir.setReturnValue(false);
    }
}
