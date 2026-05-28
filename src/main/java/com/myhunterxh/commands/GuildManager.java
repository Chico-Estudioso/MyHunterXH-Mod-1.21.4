package com.myhunterxh.commands;

import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Gestor en memoria de Gremios de Cazadores (maximo 6 miembros). Framework de fase 1:
 * no persiste entre reinicios todavia; el buff de "Aura Grupal" y la vision de auras
 * compartida se construyen sobre estas estructuras.
 */
public final class GuildManager {

    public static final int MAX_MEMBERS = 6;

    private static final GuildManager INSTANCE = new GuildManager();

    public static GuildManager get() {
        return INSTANCE;
    }

    public static final class Guild {
        public final String name;
        public final List<UUID> members = new ArrayList<>();

        Guild(String name) {
            this.name = name;
        }
    }

    private final Map<String, Guild> guildsByName = new HashMap<>();
    private final Map<UUID, String> guildByPlayer = new HashMap<>();
    // invitaciones pendientes: invitado -> nombre de gremio
    private final Map<UUID, String> pendingInvites = new HashMap<>();

    private GuildManager() {}

    public boolean create(Player owner, String name) {
        if (guildsByName.containsKey(name)) return false;
        if (guildByPlayer.containsKey(owner.getUUID())) return false;
        Guild guild = new Guild(name);
        guild.members.add(owner.getUUID());
        guildsByName.put(name, guild);
        guildByPlayer.put(owner.getUUID(), name);
        return true;
    }

    public void invite(Player target, String guildName) {
        pendingInvites.put(target.getUUID(), guildName);
    }

    public boolean accept(Player player) {
        String name = pendingInvites.remove(player.getUUID());
        if (name == null) return false;
        Guild guild = guildsByName.get(name);
        if (guild == null || guild.members.size() >= MAX_MEMBERS) return false;
        if (guildByPlayer.containsKey(player.getUUID())) return false;
        guild.members.add(player.getUUID());
        guildByPlayer.put(player.getUUID(), name);
        return true;
    }

    public boolean leave(Player player) {
        String name = guildByPlayer.remove(player.getUUID());
        if (name == null) return false;
        Guild guild = guildsByName.get(name);
        if (guild != null) {
            guild.members.remove(player.getUUID());
            if (guild.members.isEmpty()) {
                guildsByName.remove(name);
            }
        }
        return true;
    }

    @Nullable
    public Guild guildOf(Player player) {
        String name = guildByPlayer.get(player.getUUID());
        return name == null ? null : guildsByName.get(name);
    }

    public boolean sameGuild(Player a, Player b) {
        String ga = guildByPlayer.get(a.getUUID());
        return ga != null && ga.equals(guildByPlayer.get(b.getUUID()));
    }
}
