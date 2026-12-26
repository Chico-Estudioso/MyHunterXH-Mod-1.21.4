package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.myhunterxh.party.Duels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;

/** {@code /nenduel <jugador>} y {@code /nenduel accept}: un duelo entre dos personas en el que nadie muere. */
public final class NenDuelCommand {

    private NenDuelCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("nenduel")
                .then(Commands.literal("accept").executes(ctx -> say(ctx.getSource(), Duels.accept(ctx.getSource().getPlayerOrException()))))
                .then(Commands.argument("player", EntityArgument.player()).executes(ctx ->
                        say(ctx.getSource(), Duels.challenge(ctx.getSource().getPlayerOrException(), EntityArgument.getPlayer(ctx, "player"))))));
    }

    private static int say(CommandSourceStack source, Component said) {
        if (said != null) source.sendSystemMessage(said);
        return 1;
    }
}
