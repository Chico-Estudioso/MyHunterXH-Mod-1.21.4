package com.myhunterxh.client;

import com.myhunterxh.MyHunterXH;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Terreno que aún no ha llegado no es aire. La 1.21.1 trata igual las dos cosas: tras un viaje largo, el cliente se deja caer por donde
 * todavía no hay suelo y el servidor lo devuelve arriba una y otra vez. Aquí se espera quieto a que llegue.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class GroundWait {

    private GroundWait() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer p) || p.isSpectator() || p.isPassenger() || p.isFallFlying() || p.getAbilities().flying) return;
        ChunkPos at = p.chunkPosition();
        if (p.clientLevel.getChunkSource().hasChunk(at.x, at.z)) return;
        p.setDeltaMovement(Vec3.ZERO); // la gravedad de este tick cuenta para el siguiente, que vuelve a empezar de cero
        p.resetFallDistance();
    }
}
