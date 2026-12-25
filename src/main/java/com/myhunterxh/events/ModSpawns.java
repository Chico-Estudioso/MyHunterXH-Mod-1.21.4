package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.WorldNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

import java.util.function.Supplier;

/** Dónde puede aparecer cada cual por su cuenta: en el mundo normal, siempre a cielo abierto. Nadie sale dentro de una casa. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModSpawns {

    private ModSpawns() {}

    @SubscribeEvent
    public static void onRegisterSpawnPlacements(final RegisterSpawnPlacementsEvent event) {
        for (Supplier<EntityType<MentorEntity>> mentor : ModEntities.mentorTypes()) {
            event.register(mentor.get(),
                    SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, random) -> isOpen(level, reason, pos),
                    RegisterSpawnPlacementsEvent.Operation.OR);
        }
        for (Supplier<EntityType<WorldNpcEntity>> npc : ModWorldNpcs.npcTypes()) {
            event.register(npc.get(),
                    SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, random) -> isOpen(level, reason, pos),
                    RegisterSpawnPlacementsEvent.Operation.OR);
        }
    }

    /** Sin techo encima (los árboles no cuentan). Solo se mira en el mundo normal y para quien aparece por su cuenta. */
    public static boolean isOpen(ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION || level.getLevel().dimension() != Level.OVERWORLD) return true;
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) <= pos.getY();
    }
}
