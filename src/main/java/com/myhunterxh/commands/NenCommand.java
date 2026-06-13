package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenAssignment;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Comando /nen. Subcomandos de consulta (status) abiertos a todos y subcomandos de
 * administracion (unlock, addxp, settype, reset) restringidos a operadores.
 */
public final class NenCommand {

    private NenCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("nen")
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("logros").executes(ctx -> achievements(ctx.getSource())))
                .then(Commands.literal("unlock")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> unlock(ctx.getSource())))
                .then(Commands.literal("addxp")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(ctx -> addXp(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "amount")))))
                .then(Commands.literal("settype")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("type", StringArgumentType.word())
                                .executes(ctx -> setType(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "type")))))
                .then(Commands.literal("reset")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> reset(ctx.getSource()))));

        // /hxh debug: utilidad de testeo (op nivel 2). No afecta a los gates de produccion.
        dispatcher.register(Commands.literal("hxh")
                .then(Commands.literal("debug")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> debug(ctx.getSource()))));
    }

    /** Deja al jugador listo para testear: nivel 30 (Ten/Ren/Zetsu), aura llena y tipo asignado. */
    private static int debug(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);

        boolean wasUnlocked = cap.isNenUnlocked();
        cap.setNenUnlocked(true);
        cap.setExamCompleted(true);
        if (!wasUnlocked) {
            cap.setNenType(NenAssignment.roll(player.getRandom()));
        }

        NenAssignment.ensureAffinity(cap, player.getRandom());

        // XP que da nivel 30 con la curva n^2*4 (nivel = floor(sqrt(xp/4)) + 1).
        cap.setHunterXP((30 - 1) * (30 - 1) * 4);
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());

        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.debug",
                cap.getHunterLevel(),
                Component.translatable(cap.getNenType().getTranslationKey()),
                String.format("%.0f", cap.getCurrentAura()),
                String.format("%.0f", cap.getMaxAura())), true);
        return 1;
    }

    private static int status(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.no_nen"), false);
            return 1;
        }
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.status",
                Component.translatable(cap.getNenType().getTranslationKey()),
                String.format("%.1f", cap.getCurrentAura()),
                String.format("%.1f", cap.getMaxAura()),
                cap.getHunterLevel(),
                Component.translatable(cap.getHunterRank().getTranslationKey()),
                Component.translatable(cap.getActiveTechnique().getTranslationKey()),
                cap.getHunterXP()), false);
        return 1;
    }

    /** Lista los logros de Nen con su progreso y estado (completado / pendiente). */
    private static int achievements(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.no_nen"), false);
            return 1;
        }
        int done = cap.getCompletedAchievements().size();
        int total = com.myhunterxh.nen.system.NenAchievements.values().length;
        source.sendSuccess(() -> Component.translatable(
                "cmd.myhunterxh.nen.achievements_header", done, total), false);
        for (com.myhunterxh.nen.system.NenAchievements a
                : com.myhunterxh.nen.system.NenAchievements.values()) {
            boolean completed = cap.isAchievementCompleted(a.id);
            String line = completed
                    ? "§a✔ " + a.title + " §7- " + a.description
                    : "§7✖ §f" + a.title + " §8(" + a.format(a.progress(cap)) + "/" + a.format(a.threshold)
                            + ") §7- " + a.description + " §8[+" + a.xpReward + " XP]";
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return 1;
    }

    private static int unlock(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setNenUnlocked(true);
        cap.setExamCompleted(true);
        cap.setNenType(NenAssignment.roll(player.getRandom()));
        NenAssignment.ensureAffinity(cap, player.getRandom());
        cap.setCurrentAura(cap.getMaxAura());
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.unlocked",
                Component.translatable(cap.getNenType().getTranslationKey())), true);
        return 1;
    }

    private static int addXp(CommandSourceStack source, int amount) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.addHunterXP(amount);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.addxp", amount, cap.getHunterXP()), true);
        return 1;
    }

    private static int setType(CommandSourceStack source, String typeName) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        NenType type = NenType.byName(typeName);
        cap.setNenType(type);
        NenAssignment.ensureAffinity(cap, player.getRandom());
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.settype",
                Component.translatable(type.getTranslationKey())), true);
        return 1;
    }

    private static int reset(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setNenUnlocked(false);
        cap.setExamCompleted(false);
        cap.setNenActivated(false);
        cap.setHunterXP(0);
        cap.setHunterSpecialization(0);
        cap.setActiveTechnique(com.myhunterxh.nen.NenTechnique.NONE);
        cap.setCurrentAura(0);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.reset"), true);
        return 1;
    }
}
