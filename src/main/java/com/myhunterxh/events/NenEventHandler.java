package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.commands.ArenaCommand;
import com.myhunterxh.commands.GuildCommand;
import com.myhunterxh.commands.NenCommand;
import com.myhunterxh.commands.NenDuelCommand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Hub principal de eventos de servidor del mod. De momento centraliza el registro
 * de los comandos del Nen; otros handlers (jugador, combate) viven en sus propias
 * clases para mantener responsabilidades separadas.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class NenEventHandler {

    private NenEventHandler() {}

    @SubscribeEvent
    public static void onRegisterCommands(final RegisterCommandsEvent event) {
        NenCommand.register(event.getDispatcher());
        GuildCommand.register(event.getDispatcher());
        NenDuelCommand.register(event.getDispatcher());
        ArenaCommand.register(event.getDispatcher());
        com.myhunterxh.commands.ContactCommand.register(event.getDispatcher());
        com.myhunterxh.commands.GreedIslandCommand.register(event.getDispatcher());
        com.myhunterxh.commands.PorporaCommand.register(event.getDispatcher());
        com.myhunterxh.commands.BookCommand.register(event.getDispatcher());
    }
}
