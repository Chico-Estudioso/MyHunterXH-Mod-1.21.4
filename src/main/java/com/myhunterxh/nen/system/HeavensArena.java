package com.myhunterxh.nen.system;

import com.myhunterxh.coliseum.ColiseumTravel;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Coliseo del Cielo (Heavens Arena): combates por pisos contra retadores generados.
 * Reutiliza el duelo no letal de {@link NenMentor} (KO sin muerte) y, al ganar, sube de
 * piso y paga Jenny + XP de Cazador. Toda la logica es de servidor.
 */
public final class HeavensArena {

    private HeavensArena() {}

    /** Un luchador del Coliseo: su cara, su nombre (en lang) y de quién toma el tipo y el rango. */
    private record Fighter(String name, String face, Supplier<EntityType<MentorEntity>> like) {}

    private static final List<Fighter> TIER1 = List.of(
            new Fighter("bruto", "maton_callejero", ModEntities.GON),
            new Fighter("zurda", "delincuente_nen", ModEntities.KILLUA),
            new Fighter("doctor", "estudiante_medicina", ModEntities.LEORIO),
            new Fighter("guarda", "guardia_mafia", ModEntities.KURAPIKA),
            new Fighter("sonrisas", "comerciante_ambulante", ModEntities.ILLUMI),
            new Fighter("novel", "candidate", ModEntities.PAIRO));
    private static final List<Fighter> TIER2 = List.of(
            new Fighter("martillo", "mafioso_armado", ModEntities.BISCUIT),
            new Fighter("sombra", "asesino_sueldo", ModEntities.HISOKA),
            new Fighter("artillera", "soldado_peligroso", ModEntities.RAZOR),
            new Fighter("cartera", "mercader_tematico", ModEntities.SHIZUKU),
            new Fighter("renegado", "cazador_renegado", ModEntities.POUF));
    private static final List<Fighter> TIER3 = List.of(
            new Fighter("muralla", "mercenario_elite", ModEntities.UVOGIN),
            new Fighter("condesa", "cazador_elite", ModEntities.SILVA),
            new Fighter("leyenda", "guardia_real", ModEntities.MOREL),
            new Fighter("humo", "mercado_negro", ModEntities.NEFERPITOU));

    /** Contra quién toca en ese piso: siempre el mismo para cada cual, y nunca dos veces seguidas. Null es Hisoka, en persona. */
    private static Fighter pickOpponent(UUID who, int floor) {
        NenConfig cfg = NenConfig.COMMON;
        if (floor == cfg.arenaNenFloor.get()) return null;
        List<Fighter> tier = floor >= cfg.arenaNenFloor.get() ? TIER3 : floor >= cfg.arenaTier2Floor.get() ? TIER2 : TIER1;
        return tier.get(Math.floorMod(who.hashCode() + floor, tier.size()));
    }

    /** La cara de quien espera en ese piso (id de la entidad) y su nombre. */
    public record Rival(String face, Component name) {}

    public static Rival rival(UUID who, int floor) {
        Fighter f = pickOpponent(who, floor);
        return f == null ? new Rival("hisoka", ModEntities.HISOKA.get().getDescription()) : new Rival(f.face, Component.translatable("arena.myhunterxh.fighter." + f.name));
    }

    /** Lo que paga ese piso: Jenny y experiencia. */
    public static int jenny(int floor) { return NenConfig.COMMON.arenaJennyBase.get() + floor * NenConfig.COMMON.arenaJennyPerFloor.get(); }
    public static int xp(int floor) { return NenConfig.COMMON.arenaXpBase.get() + floor * NenConfig.COMMON.arenaXpPerFloor.get(); }

    /** Piso que el jugador disputaria en el proximo combate (el siguiente al superado). */
    public static int nextFloor(INenCapability cap) {
        return Math.max(1, cap.getArenaFloor() + 1);
    }

    /** Pide un combate: hay que estar en el Coliseo. Quien administra el mundo puede pelear donde quiera con {@code /arena fight}. */
    public static void requestBout(ServerPlayer player) {
        NenConfig cfg = NenConfig.COMMON;
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            player.displayClientMessage(Component.translatable("arena.myhunterxh.need_nen"), true);
            return;
        }
        if (Sparring.isSparring(player)) {
            player.displayClientMessage(Component.translatable("arena.myhunterxh.in_combat"), true);
            return;
        }
        if (cap.getSparCooldownTicks() > 0) {
            int secs = (cap.getSparCooldownTicks() + 19) / 20;
            player.displayClientMessage(Component.translatable("arena.myhunterxh.cooldown", secs), true);
            return;
        }
        int floor = nextFloor(cap);
        if (floor > cfg.arenaMaxFloor.get()) {
            player.displayClientMessage(Component.translatable("arena.myhunterxh.summit"), true);
            return;
        }
        boolean useNen = floor >= cfg.arenaNenFloor.get();
        // Pisos de Nen (200+): solo Cazadores titulados pueden competir.
        if (useNen && cap.getHunterRank().ordinal() < HunterRank.HUNTER.ordinal()) {
            player.displayClientMessage(Component.translatable("arena.myhunterxh.nen_floors",
                    cfg.arenaNenFloor.get()), true);
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) return;
        BlockPos pos = player.blockPosition().relative(player.getDirection(), 3);
        if (ColiseumTravel.isInside(player)) {
            pos = ColiseumTravel.toRing(player);
            if (pos == null) {
                player.displayClientMessage(Component.translatable("arena.myhunterxh.full"), true);
                return;
            }
        } else if (!player.hasPermissions(2)) {
            player.displayClientMessage(Component.translatable("arena.myhunterxh.come"), true);
            return;
        }

        // Al llegar a los pisos de Nen espera Hisoka, en persona. Los demás son luchadores de la casa.
        Fighter fighter = pickOpponent(player.getUUID(), floor);
        MentorEntity opp = (fighter == null ? ModEntities.HISOKA : fighter.like).get().spawn(level, pos, EntitySpawnReason.EVENT);
        if (opp != null && fighter != null) opp.disguise(fighter.face, Component.translatable("arena.myhunterxh.fighter." + fighter.name));
        if (opp == null) {
            player.displayClientMessage(Component.translatable("arena.myhunterxh.no_space"), true);
            return;
        }
        double hpMult = cfg.arenaHpBase.get() * (1.0 + floor * cfg.arenaHpPerFloor.get());
        double dmgMult = cfg.arenaDmgBase.get() * (1.0 + floor * cfg.arenaDmgPerFloor.get());
        if (!opp.startArenaBout(player, hpMult, dmgMult, useNen)) {
            opp.discard();
            return;
        }
        Component suffix = useNen ? Component.translatable("arena.myhunterxh.nen_user_suffix")
                : Component.empty();
        player.displayClientMessage(Component.translatable("arena.myhunterxh.bout_start",
                floor, opp.getDisplayName(), suffix), false);
        level.playSound(null, player.blockPosition(),
                ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 0.5F, 0.8F);
    }

    /** Resuelve el fin de un combate de arena: aplica cooldown y, si gano, sube de piso y paga. */
    public static void onBoutEnd(ServerPlayer player, NenMentor opp, boolean win, int durationTicks) {
        NenConfig cfg = NenConfig.COMMON;
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setSparCooldownTicks(cfg.arenaCooldownTicks.get());
        Component foe = opp.getDisplayName();

        if (win) {
            cap.addArenaFloor(1);
            HunterAttributes.train(player, cap, com.myhunterxh.nen.HunterAttribute.RESISTENCIA,
                    cfg.attrEffortArena.get());
            int floor = cap.getArenaFloor();
            int jenny = jenny(floor);
            cap.addJenny(jenny);
            int xp = cap.addHunterXP(xp(floor));
            NenProgression.recalculate(cap);
            player.displayClientMessage(Component.translatable("arena.myhunterxh.win",
                    foe, floor, jenny, xp), false);
            player.level().playSound(null, player.blockPosition(),
                    ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 0.8F, 1.2F);
        } else {
            player.setHealth(Math.max(player.getHealth(), player.getMaxHealth() * cfg.arenaLoserHealth.get().floatValue()));
            player.displayClientMessage(Component.translatable("arena.myhunterxh.lose",
                    foe, nextFloor(cap)), false);
        }
        ColiseumTravel.scored(player, cap, win);
        NenCapabilityProvider.sync(player);
    }

    /** Muestra el estado del Coliseo (piso superado y recompensa del proximo combate). */
    public static void sendStatus(ServerPlayer player) {
        NenConfig cfg = NenConfig.COMMON;
        INenCapability cap = NenCapabilityProvider.get(player);
        int floor = cap.getArenaFloor();
        int next = floor + 1;
        if (next > cfg.arenaMaxFloor.get()) {
            player.displayClientMessage(Component.translatable("arena.myhunterxh.status_summit", floor), false);
            return;
        }
        player.displayClientMessage(Component.translatable("arena.myhunterxh.status", floor, next, jenny(next), xp(next)), false);
    }
}
