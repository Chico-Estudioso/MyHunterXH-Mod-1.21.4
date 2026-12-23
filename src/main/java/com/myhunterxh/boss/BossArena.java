package com.myhunterxh.boss;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.GreedIsland;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.island.IslandAccess;
import com.myhunterxh.island.IslandStory;
import com.myhunterxh.card.Cards;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Gestiona los combates de jefe. Según el {@link BossMode}: en {@code NORMAL} teletransporta a una
 * arena de Greed Island (jefe nerfeado, progresión de una vez); en {@code EMPOWERED} a una arena de
 * la Pórpora (jefe a máximo poder, rejugable). Invoca al jefe (mentor en modo hostil letal), muestra
 * su barra de vida y, por tick, resuelve victoria (jefe muerto → recompensa) o derrota (el jugador
 * muere, cae al vacío o sale de la dimensión → el jefe se descarta).
 */
public final class BossArena {

    private BossArena() {}

    private static final Map<UUID, BossFight> ACTIVE = new HashMap<>();

    public static boolean isInFight(UUID playerId) {
        return ACTIVE.containsKey(playerId);
    }

    /** Inicia el combate contra {@code def} en el modo dado. Devuelve false si no se pudo. */
    public static boolean start(ServerPlayer player, BossDef def, BossMode mode) {
        if (ACTIVE.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.translatable("boss.myhunterxh.already"), true);
            return false;
        }
        ResourceKey<Level> dimKey = mode == BossMode.EMPOWERED ? Porpora.DIM : GreedIsland.DIM;
        ServerLevel dim = player.server.getLevel(dimKey);
        if (dim == null) {
            player.displayClientMessage(Component.translatable("boss.myhunterxh.no_dim"), true);
            return false;
        }
        // Captura el punto de origen para devolver al jugador al terminar.
        ResourceKey<Level> returnDim = player.level().dimension();
        Vec3 returnPos = player.position();
        float returnYaw = player.getYRot();
        float returnPitch = player.getXRot();

        BlockPos center = mode == BossMode.EMPOWERED
                ? Porpora.allocateArena(dim) : GreedIsland.allocateArena(dim);
        BlockPos spawn = center.above();
        player.teleportTo(dim, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5,
                Set.<Relative>of(), returnYaw, 0.0F, true);

        MentorEntity boss = def.type().get().spawn(dim, center.offset(5, 1, 0), EntitySpawnReason.EVENT);
        if (boss == null) {
            teleportTo(player, returnDim, returnPos, returnYaw, returnPitch);
            return false;
        }
        boss.startBossFight(player, def.hpMult(mode), def.atk(mode));

        BossEvent.BossBarColor color = mode == BossMode.EMPOWERED
                ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED;
        ServerBossEvent bar = new ServerBossEvent(boss.getDisplayName(), color,
                BossEvent.BossBarOverlay.NOTCHED_10);
        bar.addPlayer(player);
        ACTIVE.put(player.getUUID(), new BossFight(player.getUUID(), def, mode, boss, bar,
                returnDim, returnPos, returnYaw, returnPitch));

        String startKey = mode == BossMode.EMPOWERED
                ? "boss.myhunterxh.start_emp" : "boss.myhunterxh.start";
        player.displayClientMessage(Component.translatable(startKey, boss.getDisplayName()), false);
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
            if (player.level().dimension() != arenaDim(fight.mode)) { // murió/cayó/salió: derrota.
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

    private static ResourceKey<Level> arenaDim(BossMode mode) {
        return mode == BossMode.EMPOWERED ? Porpora.DIM : GreedIsland.DIM;
    }

    private static void win(ServerPlayer player, BossFight fight) {
        INenCapability cap = NenCapabilityProvider.get(player);
        BossMode mode = fight.mode;

        boolean milestone = false;
        if (mode == BossMode.NORMAL) {
            boolean allBefore = Bosses.allDefeated(cap);
            cap.markBossDefeated(fight.def.id());
            milestone = Bosses.allDefeated(cap) && !allBefore;
        }
        cap.addHunterXP(fight.def.xp(mode));
        cap.addJenny(fight.def.jenny(mode));
        giveItem(player, new ItemStack(ModItems.NEN_ESSENCE.get()));
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(player);

        fight.bar.removeAllPlayers();
        ACTIVE.remove(player.getUUID());

        player.displayClientMessage(Component.translatable("boss.myhunterxh.win",
                fight.boss.getDisplayName(), fight.def.jenny(mode), fight.def.xp(mode)), false);
        player.level().playSound(null, player.blockPosition(),
                ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 1.0F, 1.2F);

        // A máximo poder (Pórpora) el jefe entrega su reliquia única, una vez por jefe.
        if (mode == BossMode.EMPOWERED) {
            var relicHolder = ModItems.RELICS.get(fight.def.id());
            if (relicHolder != null) {
                ItemStack relic = new ItemStack(relicHolder.get());
                if (!player.getInventory().contains(relic)) {
                    giveItem(player, relic);
                    player.displayClientMessage(Component.translatable("relic.myhunterxh.dropped",
                            fight.boss.getDisplayName()), false);
                }
            }
        }
        if (milestone) {
            // Hito: derrotar al último jefe nerfeado desbloquea y entrega la Llave de la Pórpora.
            player.displayClientMessage(Component.translatable("boss.myhunterxh.all_done"), false);
            player.displayClientMessage(Component.translatable("porpora.myhunterxh.welcome"), false);
            IslandStory.afterMeruem(player);
        }
        if (mode == BossMode.NORMAL) {
            // Cada jefe abre una zona de la isla, y con el primero se tiene ya la llave.
            for (IslandZone zone : IslandZone.sectors()) {
                if (fight.def.id().equals(zone.boss)) {
                    player.displayClientMessage(Component.translatable("island.myhunterxh.zone_opened",
                            Component.translatable(zone.key())), false);
                }
            }
            if (IslandAccess.giveKey(player)) {
                player.displayClientMessage(Component.translatable("porpora.myhunterxh.unlocked"), false);
            }
        }
        teleportTo(player, fight.returnDim, fight.returnPos, fight.returnYaw, fight.returnPitch);
    }

    /** Perder no cuesta la carta: se vuelve a intentar sin tener que fabricarla otra vez. */
    private static void giveBackCard(ServerPlayer player, BossFight fight) {
        if (fight.mode != BossMode.NORMAL) return;
        INenCapability cap = NenCapabilityProvider.get(player);
        String card = Cards.bossCardId(fight.def.id());
        if (cap.getCardCount(card) == 0) cap.addCard(card, 1);
        NenCapabilityProvider.sync(player);
    }

    private static void lose(ServerPlayer player, BossFight fight) {
        giveBackCard(player, fight);
        if (fight.boss.isAlive()) fight.boss.discard();
        fight.bar.removeAllPlayers();
        ACTIVE.remove(player.getUUID());
        player.displayClientMessage(
                Component.translatable("boss.myhunterxh.lose", fight.boss.getDisplayName()), true);
    }

    /**
     * Rendición no-letal: el combate de jefe nunca mata al jugador. Cuando recibiría un golpe mortal,
     * en su lugar termina el combate, lo cura, le limpia los efectos y lo devuelve a su origen — sin
     * muerte ni pérdida de inventario.
     */
    public static void forfeit(ServerPlayer player) {
        BossFight fight = ACTIVE.remove(player.getUUID());
        if (fight == null) return;
        giveBackCard(player, fight);
        if (fight.boss.isAlive()) fight.boss.discard();
        fight.bar.removeAllPlayers();
        player.setHealth(player.getMaxHealth());
        player.removeAllEffects();
        player.clearFire();
        player.displayClientMessage(
                Component.translatable("boss.myhunterxh.lose", fight.boss.getDisplayName()), true);
        teleportTo(player, fight.returnDim, fight.returnPos, fight.returnYaw, fight.returnPitch);
    }

    private static void abort(BossFight fight) {
        if (fight.boss.isAlive()) fight.boss.discard();
        fight.bar.removeAllPlayers();
        ACTIVE.remove(fight.playerId);
    }

    private static void teleportTo(ServerPlayer player, ResourceKey<Level> dimKey, Vec3 pos,
                                   float yaw, float pitch) {
        ServerLevel dest = player.server.getLevel(dimKey);
        if (dest == null) dest = player.server.overworld();
        player.teleportTo(dest, pos.x, pos.y, pos.z, Set.<Relative>of(), yaw, pitch, true);
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
