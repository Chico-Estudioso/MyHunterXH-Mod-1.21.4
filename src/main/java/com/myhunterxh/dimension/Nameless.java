package com.myhunterxh.dimension;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.dimension.nameless.NamelessShape;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * <b>El Sin Nombre</b>, la dimensión de después del final: no se acaba y cambia con la semilla del mundo. Aquí está solo cuál es
 * y qué forma tiene; quién entra y qué hace allí lo lleva el paquete {@code nameless}.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Nameless {

    public static final ResourceKey<Level> DIM = ResourceKey.create(Registries.DIMENSION, MyHunterXH.id("sin_nombre"));

    private static volatile NamelessShape shape = new NamelessShape(0);

    private Nameless() {}

    /** La forma que tiene en esta partida. Solo la conoce el servidor. */
    public static NamelessShape shape() { return shape; }

    public static boolean isHere(Level level) { return level.dimension() == DIM; }

    /** Antes de que se cargue ninguna dimensión: el generador ya la necesita. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAboutToStart(final ServerAboutToStartEvent event) {
        shape = new NamelessShape(event.getServer().getWorldData().worldGenOptions().seed());
    }
}
