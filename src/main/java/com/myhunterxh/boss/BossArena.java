package com.myhunterxh.boss;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.GreedIsland;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Gestiona los combates de jefe de Greed Island: teletransporta al jugador a una arena nueva, invoca
 * al jefe (mentor canónico en modo hostil letal), muestra su barra de vida y, por tick, resuelve la
 * victoria (jefe muerto → recompensa + registro) o la derrota (el jugador muere, cae al vacío o sale
 * de la dimensión → el jefe se descarta).
 */
public final class BossArena {

    private BossArena() {}

    private static final Map<UUID, BossFight> ACTIVE = new HashMap<>();

    public static boolean isInFight(UUID playerId) {
        return ACTIVE.containsKey(playerId);
    }

    /** Inicia el combate contra {@code def}. Devuelve false si no se pudo (sin dimensión, ya en combate…). */
    public static boolean start(ServerPlayer player, BossDef def) {
        if (ACTIVE.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.translatable("boss.myhunterxh.already"), true);
            return false;
        }
        BlockPos center = GreedIsland.enter(player);
        if (center == null) return false;
        ServerLevel dim = player.server.getLevel(GreedIsland.DIM);
        if (dim == null) {
            GreedIsland.leave(player);
            return false;
        }
        BlockPos spawnPos = center.offset(5, 1, 0);
        MentorEntity boss = def.type().get().spawn(dim, spawnPos, EntitySpawnReason.EVENT);
        if (boss == null) {
            GreedIsland.leave(player);
            return false;
        }
        boss.startBossFight(player, def.hpMult(), def.dmgMult());

        ServerBossEvent bar = new ServerBossEvent(boss.getDisplayName(),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        bar.addPlayer(player);
        ACTIVE.put(player.getUUID(), new BossFight(player.getUUID(), def, boss, bar));

        player.displayClientMessage(
                Component.translatable("boss.myhunterxh.start", boss.getDisplayName()), false);
        dim.playSound(null, player.blockPosition(),
                ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.HOSTILE, 0.8F, 0.7F);
        return true;
    }

    /** Avanza todos los combates activos. Llamado cada tick de servidor. */
    public static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;
        for (BossFight fight : List.copyOf(ACTIVE.values())) {
            ServerPlayer player = server.getPlayerList().getPlayer(fight.playerId);
            if (player == null) {            // desconectado: aborta el combate.
                abort(fight);
                continue;
            }
            if (player.level().dimension() != GreedIsland.DIM) { // murió/cayó/salió: derrota.
                lose(player, fight);
                continue;
            }
            if (!fight.boss.isAlive()) {     // jefe abatido: victoria.
                win(player, fight);
                continue;
            }
            fight.bar.setProgress(Mth.clamp(fight.boss.getHealth() / fight.boss.getMaxHealth(), 0F, 1F));
            if (fight.boss.getTarget() != player) fight.boss.setTarget(player);
        }
    }

    private static void win(ServerPlayer player, BossFight fight) {
        INenCapability cap = NenCapabilityProvider.get(player);
        boolean allBefore = Bosses.allDefeated(cap);
        cap.markBossDefeated(fight.def.id());
        cap.addHunterXP(fight.def.xpReward());
        cap.addJenny(fight.def.jennyReward());
        giveItem(player, new ItemStack(ModItems.NEN_ESSENCE.get()));
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(player);

        fight.bar.removeAllPlayers();
        ACTIVE.remove(player.getUUID());

        player.displayClientMessage(Component.translatable("boss.myhunterxh.win",
                fight.boss.getDisplayName(), fight.def.jennyReward(), fight.def.xpReward()), false);
        player.level().playSound(null, player.blockPosition(),
                ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 1.0F, 1.2F);
        if (Bosses.allDefeated(cap) && !allBefore) {
            // Hito: derrotar al último jefe desbloquea y entrega la Llave de la Pórpora.
            giveItem(player, new ItemStack(ModItems.PORPORA_KEY.get()));
            player.displayClientMessage(Component.translatable("boss.myhunterxh.all_done"), false);
            player.displayClientMessage(Component.translatable("porpora.myhunterxh.unlocked"), false);
        }
        GreedIsland.leave(player);
    }

    private static void lose(ServerPlayer player, BossFight fight) {
        if (fight.boss.isAlive()) fight.boss.discard();
        fight.bar.removeAllPlayers();
        ACTIVE.remove(player.getUUID());
        player.displayClientMessage(
                Component.translatable("boss.myhunterxh.lose", fight.boss.getDisplayName()), true);
    }

    private static void abort(BossFight fight) {
        if (fight.boss.isAlive()) fight.boss.discard();
        fight.bar.removeAllPlayers();
        ACTIVE.remove(fight.playerId);
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
