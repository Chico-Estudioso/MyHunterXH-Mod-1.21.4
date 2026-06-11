package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.List;
import java.util.function.Supplier;

/**
 * Coliseo del Cielo (Heavens Arena): combates por pisos contra retadores generados.
 * Reutiliza el duelo no letal de {@link NenMentor} (KO sin muerte) y, al ganar, sube de
 * piso y paga Jenny + XP de Cazador. Toda la logica es de servidor.
 */
public final class HeavensArena {

    private HeavensArena() {}

    // Retadores por tramo de piso (rango creciente). Se evitan mentores con mecanicas
    // especiales de interaccion (carta/hostilidad), que aqui no aplican.
    private static final List<Supplier<EntityType<MentorEntity>>> TIER1 = List.of(
            ModEntities.GON, ModEntities.KILLUA, ModEntities.LEORIO,
            ModEntities.KURAPIKA, ModEntities.ILLUMI, ModEntities.PAIRO);
    private static final List<Supplier<EntityType<MentorEntity>>> TIER2 = List.of(
            ModEntities.BISCUIT, ModEntities.HISOKA, ModEntities.RAZOR,
            ModEntities.SHIZUKU, ModEntities.KORTOPI, ModEntities.POUF);
    private static final List<Supplier<EntityType<MentorEntity>>> TIER3 = List.of(
            ModEntities.MERUEM, ModEntities.NEFERPITOU, ModEntities.MOREL, ModEntities.SILVA);

    private static Supplier<EntityType<MentorEntity>> pickOpponent(int floor, RandomSource rng) {
        NenConfig cfg = NenConfig.COMMON;
        List<Supplier<EntityType<MentorEntity>>> tier =
                floor >= cfg.arenaNenFloor.get() ? TIER3
                        : floor >= cfg.arenaTier2Floor.get() ? TIER2 : TIER1;
        return tier.get(rng.nextInt(tier.size()));
    }

    /** Piso que el jugador disputaria en el proximo combate (el siguiente al superado). */
    public static int nextFloor(INenCapability cap) {
        return Math.max(1, cap.getArenaFloor() + 1);
    }

    /** Solicita un combate de arena: valida estado, genera un retador escalado y arranca el duelo. */
    public static void requestBout(ServerPlayer player) {
        NenConfig cfg = NenConfig.COMMON;
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            player.displayClientMessage(Component.literal(
                    "§cNecesitas dominar el Nen para competir en el Coliseo."), true);
            return;
        }
        if (Sparring.isSparring(player)) {
            player.displayClientMessage(Component.literal("§eYa estás en un combate."), true);
            return;
        }
        if (cap.getSparCooldownTicks() > 0) {
            int secs = (cap.getSparCooldownTicks() + 19) / 20;
            player.displayClientMessage(Component.literal(
                    "§eRecupérate antes del próximo combate §7(" + secs + "s)"), true);
            return;
        }
        int floor = nextFloor(cap);
        if (floor > cfg.arenaMaxFloor.get()) {
            player.displayClientMessage(Component.literal(
                    "§6Ya has conquistado la cima del Coliseo del Cielo."), true);
            return;
        }
        boolean useNen = floor >= cfg.arenaNenFloor.get();
        // Pisos de Nen (200+): solo Cazadores titulados pueden competir.
        if (useNen && cap.getHunterRank().ordinal() < HunterRank.HUNTER.ordinal()) {
            player.displayClientMessage(Component.literal("§cLos pisos de Nen (" + cfg.arenaNenFloor.get()
                    + "+) exigen ser Cazador titulado."), true);
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) return;

        Supplier<EntityType<MentorEntity>> sup = pickOpponent(floor, player.getRandom());
        BlockPos pos = player.blockPosition().relative(player.getDirection(), 3);
        MentorEntity opp = sup.get().spawn(level, pos, EntitySpawnReason.EVENT);
        if (opp == null) {
            player.displayClientMessage(Component.literal("§cNo hay espacio para el combate aquí."), true);
            return;
        }
        double hpMult = 1.0 + floor * cfg.arenaHpPerFloor.get();
        double dmgMult = 1.0 + floor * cfg.arenaDmgPerFloor.get();
        if (!opp.startArenaBout(player, hpMult, dmgMult, useNen)) {
            opp.discard();
            return;
        }
        player.displayClientMessage(Component.literal("§6Coliseo — Piso " + floor
                + ": §e¡aparece " + opp.getDisplayName().getString() + "!"
                + (useNen ? " §d(usuario de Nen)" : "") + " §7Déjalo KO para subir."), false);
        level.playSound(null, player.blockPosition(),
                ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 0.5F, 0.8F);
    }

    /** Resuelve el fin de un combate de arena: aplica cooldown y, si gano, sube de piso y paga. */
    public static void onBoutEnd(ServerPlayer player, NenMentor opp, boolean win, int durationTicks) {
        NenConfig cfg = NenConfig.COMMON;
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setSparCooldownTicks(cfg.arenaCooldownTicks.get());
        String foe = opp.getDisplayName().getString();

        if (win) {
            cap.addArenaFloor(1);
            int floor = cap.getArenaFloor();
            int jenny = cfg.arenaJennyBase.get() + floor * cfg.arenaJennyPerFloor.get();
            int xp = cfg.arenaXpBase.get() + floor * cfg.arenaXpPerFloor.get();
            cap.addJenny(jenny);
            cap.addHunterXP(xp);
            NenProgression.recalculate(cap);
            player.displayClientMessage(Component.literal("§a¡Venciste a " + foe + "! Subes al §6piso "
                    + floor + "§a. §6+" + jenny + " Jenny §7+" + xp + " XP"), false);
            player.level().playSound(null, player.blockPosition(),
                    ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 0.8F, 1.2F);
        } else {
            player.displayClientMessage(Component.literal("§e" + foe + " te superó en el piso "
                    + nextFloor(cap) + ". ¡Vuelve a intentarlo!"), false);
        }
        NenCapabilityProvider.sync(player);
    }

    /** Muestra el estado del Coliseo (piso superado y recompensa del proximo combate). */
    public static void sendStatus(ServerPlayer player) {
        NenConfig cfg = NenConfig.COMMON;
        INenCapability cap = NenCapabilityProvider.get(player);
        int floor = cap.getArenaFloor();
        int next = floor + 1;
        if (next > cfg.arenaMaxFloor.get()) {
            player.displayClientMessage(Component.literal(
                    "§6Coliseo del Cielo: §ehas alcanzado la cima (piso " + floor + ")."), false);
            return;
        }
        int jenny = cfg.arenaJennyBase.get() + next * cfg.arenaJennyPerFloor.get();
        int xp = cfg.arenaXpBase.get() + next * cfg.arenaXpPerFloor.get();
        player.displayClientMessage(Component.literal("§6Coliseo del Cielo §7— piso superado: §f" + floor
                + " §7| próximo: §fpiso " + next + " §7(§6" + jenny + " Jenny§7, §f" + xp + " XP§7)"), false);
    }
}
