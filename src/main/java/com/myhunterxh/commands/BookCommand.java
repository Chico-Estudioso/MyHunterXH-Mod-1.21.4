package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.myhunterxh.card.CardDef;
import com.myhunterxh.card.CardUse;
import com.myhunterxh.card.Cards;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

/**
 * Interfaz temporal del Libro vía comandos ({@code /book list}, {@code /book use <carta>}) hasta que
 * esté la GUI (Fase 2b). Lista la colección de cartas del jugador y permite usarlas.
 */
public final class BookCommand {

    private BookCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("book")
                .then(Commands.literal("list").executes(ctx -> list(ctx.getSource())))
                .then(Commands.literal("use")
                        .then(Commands.argument("card", StringArgumentType.word())
                                .suggests((c, b) -> {
                                    ServerPlayer p = c.getSource().getPlayer();
                                    if (p == null) return b.buildFuture();
                                    INenCapability cap = NenCapabilityProvider.get(p);
                                    return SharedSuggestionProvider.suggest(
                                            cap.getOwnedCards().keySet().stream(), b);
                                })
                                .executes(BookCommand::useCard))));
    }

    private static int list(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        Map<String, Integer> owned = cap.getOwnedCards();
        if (owned.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("book.myhunterxh.empty"), false);
            return 1;
        }
        source.sendSuccess(() -> Component.translatable("book.myhunterxh.header"), false);
        owned.forEach((id, count) -> {
            CardDef def = Cards.byId(id);
            Component rarity = def != null
                    ? Component.literal(" [" + def.rarity().name() + "]").withStyle(def.rarity().color())
                    : Component.empty();
            source.sendSuccess(() -> Component.literal("§7- §f" + id + " §7x" + count).append(rarity), false);
        });
        return 1;
    }

    private static int useCard(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        String id = StringArgumentType.getString(ctx, "card");
        return CardUse.use(player, id) ? 1 : 0;
    }
}
