package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.dimension.Porpora;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Comando del endgame {@code /porpora challenge <jefe>}: estando dentro de la Pórpora, reta a
 * cualquier jefe a <b>máximo poder</b> (rejugable). Abierto a todos los jugadores.
 */
public final class PorporaCommand {

    private PorporaCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("porpora")
                .then(Commands.literal("challenge")
                        .then(Commands.argument("boss", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        Bosses.ordered().stream().map(BossDef::id), b))
                                .executes(PorporaCommand::challenge))));
    }

    private static int challenge(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        if (!Porpora.isInside(player)) {
            ctx.getSource().sendFailure(Component.translatable("porpora.myhunterxh.not_inside"));
            return 0;
        }
        if (!Bosses.allDefeated(com.myhunterxh.nen.capability.NenCapabilityProvider.get(player))) {
            ctx.getSource().sendFailure(Component.translatable("porpora.myhunterxh.challenge_locked"));
            return 0;
        }
        String id = StringArgumentType.getString(ctx, "boss");
        BossDef def = Bosses.byId(id);
        if (def == null) {
            ctx.getSource().sendFailure(Component.literal("Unknown boss: " + id));
            return 0;
        }
        return BossArena.start(player, def, BossMode.EMPOWERED) ? 1 : 0;
    }
}
