package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.myhunterxh.phone.PhonePlayerContacts;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * Comando de contactos del Teléfono: {@code /hxhcontact accept <uuid>}. Lo dispara el botón
 * [Aceptar] del chat cuando otro jugador te envía una solicitud de contacto (Fase 10.4b).
 */
public final class ContactCommand {

    private ContactCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("hxhcontact")
                .then(Commands.literal("accept")
                        .then(Commands.argument("uuid", StringArgumentType.string())
                                .executes(ctx -> {
                                    if (ctx.getSource().getEntity() instanceof ServerPlayer sp) {
                                        PhonePlayerContacts.accept(sp, StringArgumentType.getString(ctx, "uuid"));
                                    }
                                    return 1;
                                }))));
    }
}
