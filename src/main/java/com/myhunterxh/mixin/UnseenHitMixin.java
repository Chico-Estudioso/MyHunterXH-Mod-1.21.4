package com.myhunterxh.mixin;

import com.myhunterxh.nen.in.Unseen;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A quien le da algo escondido con In no sabe quién ha sido. Las reglas, en {@link Unseen}. */
@Mixin(LivingEntity.class)
public abstract class UnseenHitMixin {

    @Inject(method = "setLastHurtByMob(Lnet/minecraft/world/entity/LivingEntity;)V", at = @At("HEAD"), cancellable = true)
    private void myhunterxh$fool(@Nullable LivingEntity by, CallbackInfo ci) {
        if (by != null && Unseen.fools((LivingEntity) (Object) this, by)) ci.cancel();
    }
}
