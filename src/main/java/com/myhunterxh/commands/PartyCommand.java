package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.myhunterxh.party.Parties;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;

/** {@code /grupo invitar|aceptar|salir|echar|encargo}: lo mismo que los botones del Teléfono. */
public final class PartyCommand {

    private PartyCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("grupo")
                .then(toward("invitar", "invite"))
                .then(toward("echar", "kick"))
                .then(alone("aceptar", "accept"))
                .then(alone("salir", "leave"))
                .then(alone("encargo", "job")));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> alone(String word, String action) {
        return Commands.literal(word).executes(ctx -> run(ctx.getSource(), action));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> toward(String word, String action) {
        return Commands.literal(word).then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> run(ctx.getSource(), action + ":" + EntityArgument.getPlayer(ctx, "player").getGameProfile().getName())));
    }

    private static int run(CommandSourceStack source, String action) throws CommandSyntaxException {
        Parties.handle(source.getPlayerOrException(), action);
        return 1;
    }
}
