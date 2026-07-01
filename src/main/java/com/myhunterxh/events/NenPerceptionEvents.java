package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Percepción de minerales (nen_vision / "El Cristal"): mientras el jugador tenga el efecto
 * {@link ModEffects#MINERAL_SENSE}, cada segundo se emiten partículas doradas sobre las menas
 * cercanas (16 bloques) para resaltarlas.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class NenPerceptionEvents {

    private static final int RADIUS = 16;
    private static final DustParticleOptions HIGHLIGHT = new DustParticleOptions(0xFFD24A, 1.0F);

    private NenPerceptionEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (ServerPlayer p : level.players()) {
                if (!p.hasEffect(ModEffects.MINERAL_SENSE)) continue;
                BlockPos c = p.blockPosition();
                for (BlockPos pos : BlockPos.betweenClosed(
                        c.offset(-RADIUS, -RADIUS, -RADIUS), c.offset(RADIUS, RADIUS, RADIUS))) {
                    if (level.getBlockState(pos).is(Tags.Blocks.ORES)) {
                        level.sendParticles(HIGHLIGHT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                                1, 0.0, 0.0, 0.0, 0.0);
                    }
                }
            }
        }
    }
}
