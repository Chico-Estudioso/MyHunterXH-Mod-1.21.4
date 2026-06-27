package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.dimension.GreedIsland;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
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
                .then(Commands.literal("leave").executes(ctx -> leave(ctx.getSource())))
                .then(Commands.literal("fight")
                        .then(Commands.argument("boss", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        Bosses.ordered().stream().map(BossDef::id), b))
                                .executes(GreedIslandCommand::fight)))
                .then(Commands.literal("porpora").executes(ctx -> porpora(ctx.getSource()))));
    }

    private static int porpora(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        // Debug: alterna entrada/salida de la Pórpora sin exigir haber vencido a los jefes.
        if (com.myhunterxh.dimension.Porpora.isInside(player)) {
            com.myhunterxh.dimension.Porpora.leave(player);
            return 1;
        }
        return com.myhunterxh.dimension.Porpora.enter(player) ? 1 : 0;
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

    private static int fight(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        String id = StringArgumentType.getString(ctx, "boss");
        BossDef def = Bosses.byId(id);
        if (def == null) {
            ctx.getSource().sendFailure(Component.literal("Unknown boss: " + id));
            return 0;
        }
        return BossArena.start(player, def, com.myhunterxh.boss.BossMode.NORMAL) ? 1 : 0;
    }
}
