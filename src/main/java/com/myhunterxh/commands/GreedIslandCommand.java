package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.myhunterxh.dimension.GreedIsland;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Comando de depuración {@code /greedisland enter|leave} para probar la dimensión-arena mientras se
 * construye el framework de combate (Fase A1). Restringido a operadores; será reemplazado por las
 * cartas de invocación de boss en A2.
 */
public final class GreedIslandCommand {

    private GreedIslandCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("greedisland")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("enter").executes(ctx -> enter(ctx.getSource())))
                .then(Commands.literal("leave").executes(ctx -> leave(ctx.getSource()))));
    }

    private static int enter(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        return GreedIsland.enter(player) != null ? 1 : 0;
    }

    private static int leave(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        GreedIsland.leave(player);
        return 1;
    }
}
