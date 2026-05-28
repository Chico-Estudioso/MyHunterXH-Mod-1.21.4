package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Comando /guild: crear, invitar, aceptar y abandonar gremios de Cazadores.
 */
public final class GuildCommand {

    private GuildCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("guild")
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> create(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("invite")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> invite(ctx.getSource(),
                                        EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("accept").executes(ctx -> accept(ctx.getSource())))
                .then(Commands.literal("leave").executes(ctx -> leave(ctx.getSource()))));
    }

    private static int create(CommandSourceStack source, String name) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (GuildManager.get().create(player, name)) {
            source.sendSuccess(() -> Component.literal("Gremio creado: " + name), true);
            return 1;
        }
        source.sendFailure(Component.literal("No se pudo crear el gremio (nombre en uso o ya perteneces a uno)."));
        return 0;
    }

    private static int invite(CommandSourceStack source, ServerPlayer target) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        GuildManager.Guild guild = GuildManager.get().guildOf(player);
        if (guild == null) {
            source.sendFailure(Component.literal("No perteneces a ningun gremio."));
            return 0;
        }
        GuildManager.get().invite(target, guild.name);
        target.sendSystemMessage(Component.literal("Invitacion al gremio '" + guild.name + "'. Usa /guild accept."));
        source.sendSuccess(() -> Component.literal("Invitacion enviada a " + target.getName().getString()), true);
        return 1;
    }

    private static int accept(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (GuildManager.get().accept(player)) {
            source.sendSuccess(() -> Component.literal("Te has unido al gremio."), true);
            return 1;
        }
        source.sendFailure(Component.literal("No hay invitacion valida o el gremio esta lleno."));
        return 0;
    }

    private static int leave(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (GuildManager.get().leave(player)) {
            source.sendSuccess(() -> Component.literal("Has abandonado tu gremio."), true);
            return 1;
        }
        source.sendFailure(Component.literal("No perteneces a ningun gremio."));
        return 0;
    }
}
