package com.myhunterxh.mixin;

import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.BooleanSupplier;

/**
 * Un fallo de Minecraft: al cerrar, soltar el terreno no tiene límite de tiempo. Si queda un trozo a medio generar, el hilo principal da vueltas
 * esperándolo, y el trozo espera a ese mismo hilo: la partida se queda en «Guardando mundo» para siempre. Con el límite que ya tiene un tick normal,
 * suelta lo que puede, atiende lo demás y sigue en la vuelta siguiente. No se pierde nada: Minecraft repite hasta que no queda trabajo.
 */
@Mixin(ChunkMap.class)
public abstract class ClosingMixin {

    /** Lo que dura un tick, en nanosegundos. */
    @Unique
    private static final long MYHUNTERXH$TURN = 50_000_000L;

    @ModifyVariable(method = "processUnloads(Ljava/util/function/BooleanSupplier;)V", at = @At("HEAD"), argsOnly = true)
    private BooleanSupplier myhunterxh$takeTurns(BooleanSupplier hasMoreTime) {
        long until = System.nanoTime() + MYHUNTERXH$TURN;
        return () -> System.nanoTime() - until < 0 && hasMoreTime.getAsBoolean();
    }
}
