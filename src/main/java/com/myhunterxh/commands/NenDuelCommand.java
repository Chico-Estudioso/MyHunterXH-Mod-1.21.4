package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Comando /nenduel: reta a otro jugador a un duelo de Nen. Framework de fase 1:
 * gestiona el reto y la aceptacion; la generacion de arena temporal 30x30 y la
 * deteccion de limites se construiran sobre este esqueleto.
 */
public final class NenDuelCommand {

    // retado -> retador
    private static final Map<UUID, UUID> PENDING = new HashMap<>();

    private NenDuelCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("nenduel")
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> challenge(ctx.getSource(),
                                EntityArgument.getPlayer(ctx, "player"))))
                .then(Commands.literal("accept").executes(ctx -> accept(ctx.getSource()))));
    }

    private static int challenge(CommandSourceStack source, ServerPlayer target) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer challenger = source.getPlayerOrException();
        if (challenger.getUUID().equals(target.getUUID())) {
            source.sendFailure(Component.translatable("duel.myhunterxh.self"));
            return 0;
        }
        PENDING.put(target.getUUID(), challenger.getUUID());
        target.sendSystemMessage(Component.translatable("duel.myhunterxh.challenge_received",
                challenger.getDisplayName()));
        source.sendSuccess(() -> Component.translatable("duel.myhunterxh.challenge_sent",
                target.getDisplayName()), false);
        return 1;
    }

    private static int accept(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = source.getPlayerOrException();
        UUID challengerId = PENDING.remove(target.getUUID());
        if (challengerId == null) {
            source.sendFailure(Component.translatable("duel.myhunterxh.none_pending"));
            return 0;
        }
        ServerPlayer challenger = target.getServer() == null ? null
                : target.getServer().getPlayerList().getPlayer(challengerId);
        if (challenger == null) {
            source.sendFailure(Component.translatable("duel.myhunterxh.challenger_offline"));
            return 0;
        }
        Component msg = Component.translatable("duel.myhunterxh.accepted",
                challenger.getDisplayName(), target.getDisplayName());
        challenger.sendSystemMessage(msg);
        target.sendSystemMessage(msg);
        return 1;
    }
}
