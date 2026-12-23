package com.myhunterxh.worldgen;

import com.myhunterxh.MyHunterXH;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.WorldGenLevel;

import java.util.function.Consumer;

/**
 * Habitantes de las estructuras. Se añaden a la región que se está generando y no al mundo: el generador corre en
 * varios hilos y {@code EntityType.spawn} sobre el {@code ServerLevel} no es seguro desde ellos.
 */
public final class StructureNpcs {

    private StructureNpcs() {}

    /** Guardia o enemigo: se queda guardado con su estructura. */
    public static void guard(WorldGenLevel level, BlockPos pos, EntityType<? extends Mob> type) {
        add(level, pos, type, npc -> { });
    }

    /** Habitante de un plano, por su nombre de registro en el mod. */
    public static void resident(WorldGenLevel level, BlockPos pos, String entity, Consumer<Mob> setup) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(MyHunterXH.id(entity));
        add(level, pos, type, setup);
    }

    private static void add(WorldGenLevel level, BlockPos pos, EntityType<?> type, Consumer<Mob> setup) {
        if (!(type.create(level.getLevel(), EntitySpawnReason.STRUCTURE) instanceof Mob npc)) return;
        npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        npc.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
        npc.setPersistenceRequired();
        setup.accept(npc);
        level.addFreshEntityWithPassengers(npc);
    }
}
