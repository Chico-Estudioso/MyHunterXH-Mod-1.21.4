package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.WorldNpcEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

import java.util.function.Supplier;

/** Reglas de colocacion de spawn de los mentores (para el spawn natural por biomas). */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModSpawns {

    private ModSpawns() {}

    @SubscribeEvent
    public static void onRegisterSpawnPlacements(final RegisterSpawnPlacementsEvent event) {
        for (Supplier<EntityType<MentorEntity>> mentor : ModEntities.mentorTypes()) {
            event.register(mentor.get(),
                    SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, random) -> true,
                    RegisterSpawnPlacementsEvent.Operation.OR);
        }
        for (Supplier<EntityType<WorldNpcEntity>> npc : ModWorldNpcs.npcTypes()) {
            event.register(npc.get(),
                    SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, random) -> true,
                    RegisterSpawnPlacementsEvent.Operation.OR);
        }
    }
}
