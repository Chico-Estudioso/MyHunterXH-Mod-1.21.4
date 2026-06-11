package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.myhunterxh.nen.system.HeavensArena;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Comando /arena del Coliseo del Cielo: solicitar un combate o consultar el estado.
 * Abierto a todos los jugadores.
 */
public final class ArenaCommand {

    private ArenaCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("arena")
                .then(Commands.literal("fight").executes(ctx -> fight(ctx.getSource())))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource()))));
    }

    private static int fight(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        HeavensArena.requestBout(player);
        return 1;
    }

    private static int status(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        HeavensArena.sendStatus(player);
        return 1;
    }
}
