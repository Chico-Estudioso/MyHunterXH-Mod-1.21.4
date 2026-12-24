package com.myhunterxh.mixin;

import com.myhunterxh.boss.fight.ArenaGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Los bloques de las arenas de los jefes no cambian, los toque quien los toque. Las reglas, en {@link ArenaGuard}. */
@Mixin(Level.class)
public abstract class ArenaBlocksMixin {

    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), cancellable = true)
    private void myhunterxh$keepArena(BlockPos pos, BlockState state, int flags, int depth, CallbackInfoReturnable<Boolean> cir) {
        if (ArenaGuard.refuses((Level) (Object) this, pos, state)) cir.setReturnValue(false);
    }

    /** Romper suelta el objeto antes de quitar el bloque: hay que pararlo aquí o la arena daría materiales sin fin. */
    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z",
            at = @At("HEAD"), cancellable = true)
    private void myhunterxh$keepArenaWhole(BlockPos pos, boolean drop, Entity by, int depth, CallbackInfoReturnable<Boolean> cir) {
        if (ArenaGuard.refuses((Level) (Object) this, pos, Blocks.AIR.defaultBlockState())) cir.setReturnValue(false);
    }
}
