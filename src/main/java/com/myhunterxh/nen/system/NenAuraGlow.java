package com.myhunterxh.nen.system;

import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Contorno de aura (Fase visual 1): mientras el jugador tiene el aura activa (Ten y técnicas
 * superiores, no Zetsu), se le aplica un "glowing" cuyo color es el de su tipo de Nen, visible
 * para todos los jugadores cercanos. El color se consigue metiendo al jugador en un equipo de
 * scoreboard coloreado por tipo (con fuego amigo permitido para no alterar el PvP).
 */
public final class NenAuraGlow {

    private NenAuraGlow() {}

    private static final String TEAM_PREFIX = "nen_aura_";

    /** Llamado en el tick de servidor del jugador. Enciende/apaga el contorno según el aura. */
    public static void tick(ServerPlayer player, INenCapability cap) {
        NenTechnique tech = cap.getActiveTechnique();
        boolean want = cap.isNenUnlocked() && cap.isNenActivated() && tech != NenTechnique.ZETSU;

        if (want) {
            ensureTeam(player, cap.getNenType());
            if (!player.hasGlowingTag()) player.setGlowingTag(true);
        } else {
            if (player.hasGlowingTag()) player.setGlowingTag(false);
            clearTeam(player);
        }
    }

    /** Apaga el contorno y saca al jugador del equipo de aura (al desconectar, morir, etc.). */
    public static void clear(ServerPlayer player) {
        if (player.hasGlowingTag()) player.setGlowingTag(false);
        clearTeam(player);
    }

    private static void ensureTeam(ServerPlayer player, NenType type) {
        if (player.getServer() == null) return;
        Scoreboard sb = player.getServer().getScoreboard();
        String name = TEAM_PREFIX + type.getSerialName();
        PlayerTeam team = sb.getPlayerTeam(name);
        if (team == null) {
            team = sb.addPlayerTeam(name);
            team.setColor(color(type));
            team.setAllowFriendlyFire(true);       // no romper el PvP entre el mismo tipo
            team.setSeeFriendlyInvisibles(false);
        }
        PlayerTeam current = sb.getPlayersTeam(player.getScoreboardName());
        if (current != team) {
            sb.addPlayerToTeam(player.getScoreboardName(), team);
        }
    }

    private static void clearTeam(ServerPlayer player) {
        if (player.getServer() == null) return;
        Scoreboard sb = player.getServer().getScoreboard();
        PlayerTeam current = sb.getPlayersTeam(player.getScoreboardName());
        if (current != null && current.getName().startsWith(TEAM_PREFIX)) {
            sb.removePlayerFromTeam(player.getScoreboardName(), current);
        }
    }

    /** Color de equipo (de la paleta de 16 de Minecraft) más cercano a cada tipo de Nen. */
    private static ChatFormatting color(NenType type) {
        return switch (type) {
            case ENHANCER -> ChatFormatting.GOLD;
            case TRANSMUTER -> ChatFormatting.AQUA;
            case EMITTER -> ChatFormatting.RED;
            case CONJURER -> ChatFormatting.GREEN;
            case MANIPULATOR -> ChatFormatting.DARK_PURPLE;
            case SPECIALIST -> ChatFormatting.LIGHT_PURPLE;
            default -> ChatFormatting.WHITE;
        };
    }
}
