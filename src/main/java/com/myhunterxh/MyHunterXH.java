package com.myhunterxh;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.network.NenPacketHandler;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

/**
 * Clase principal del mod MyHunterXH.
 * Punto de entrada para NeoForge 1.21.1. Registra los DeferredRegister en el
 * bus del mod y engancha los eventos de ciclo de vida y red.
 */
@Mod(MyHunterXH.MOD_ID)
public class MyHunterXH {

    public static final String MOD_ID = "myhunterxh";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MyHunterXH(IEventBus modBus, ModContainer modContainer) {
        LOGGER.info("[MyHunterXH] Inicializando sistema de Nen...");

        // Configuracion: todos los valores numericos del Nen.
        modContainer.registerConfig(ModConfig.Type.COMMON, NenConfig.SPEC);

        // Registros diferidos en el bus del mod.
        // ModBlocks primero: registra el BlockItem del tablon dentro de ModItems.ITEMS.
        com.myhunterxh.common.registry.ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModEffects.register(modBus);
        ModSounds.register(modBus);
        com.myhunterxh.common.registry.ModParticles.register(modBus);
        ModCapabilities.register(modBus);
        ModEntities.register(modBus);
        com.myhunterxh.common.registry.ModWorldNpcs.register(modBus);
        com.myhunterxh.common.registry.ModStructures.register(modBus);
        com.myhunterxh.common.registry.ModWorldgen.register(modBus);

        // Red (payloads de NeoForge).
        modBus.addListener(NenPacketHandler::register);

        // Setup comun.
        modBus.addListener(this::commonSetup);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        com.myhunterxh.hatsu.Hatsus.init();
        com.myhunterxh.nen.mau.Maus.init();
        LOGGER.info("[MyHunterXH] Setup comun completado. Nen listo.");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
