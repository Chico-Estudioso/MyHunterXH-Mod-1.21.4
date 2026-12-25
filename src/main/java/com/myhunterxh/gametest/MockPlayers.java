package com.myhunterxh.gametest;

import com.mojang.authlib.GameProfile;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.UUID;

/** Jugadores simulados para las pruebas. */
public final class MockPlayers {

    private MockPlayers() {}

    /** Como el jugador simulado de Minecraft, pero su conexión acepta los paquetes del mod. */
    public static ServerPlayer connect(ServerLevel level) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "prueba"), false);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        // Las pruebas de estrella, el estandarte y la túnica son para quien juega: aquí solo estorbarían. Quien las prueba, las enciende.
        NenCapabilityProvider.get(p).stars().setEnrolled(false);
        return p;
    }
}
