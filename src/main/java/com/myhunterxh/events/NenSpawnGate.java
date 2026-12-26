package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.fight.ArenaGuard;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.company.Clans;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.island.IslandFoes;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.underworld.UnderworldEnding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

import java.util.Set;

/**
 * Regla global de aparicion de NPCs (solo spawns naturales/de generacion), modulada por
 * la reputacion del jugador examinado mas cercano:
 * <ul>
 *   <li>NPC con Nen: aparecen si el rango del jugador alcanza el requisito. Para los
 *       criminales, una reputacion muy baja (notorio) baja el requisito un tier (te
 *       buscan mas) y una reputacion alta (respetado) lo sube (te evitan).</li>
 *   <li>Mafiosos (sin Nen): no aparecen cerca de un jugador aliado de la mafia.</li>
 *   <li>Ningún enemigo aparece junto a la cama de alguien ni en la aldea de un clan ({@link #isHome}).</li>
 * </ul>
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class NenSpawnGate {

    private static final Set<String> MAFIA_FACTION_IDS =
            Set.of("maton_callejero", "mafioso_armado", "guardia_mafia");

    private NenSpawnGate() {}

    @SubscribeEvent
    public static void onFinalizeSpawn(final FinalizeSpawnEvent event) {
        MobSpawnType reason = event.getSpawnType();
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) return;

        // Un combate con un jefe es entre dos: en su arena no aparece nadie más.
        if (ArenaGuard.inRoom(event.getEntity().level(), event.getX(), event.getY(), event.getZ())) {
            event.setSpawnCancelled(true);
            return;
        }
        if (!(event.getEntity() instanceof WorldNpcEntity npc)) return;

        String id = BuiltInRegistries.ENTITY_TYPE.getKey(npc.getType()).getPath();
        ModWorldNpcs.NpcDef def = ModWorldNpcs.npcDef(id);
        if (def == null) return;

        // En la isla no manda el rango: quien ha entrado ya sabe pelear.
        if (IslandFoes.isFoe(id) && IslandFoes.onIsland(npc.level())) {
            if (!IslandFoes.canAppear(npc, reason)) event.setSpawnCancelled(true);
            return;
        }

        NenConfig c = NenConfig.COMMON;
        // Tu casa y la aldea de tu clan son sitio seguro.
        if (def.hostile() && isHome(npc)) {
            event.setSpawnCancelled(true);
            return;
        }
        Player nearest = npc.level().getNearestPlayer(npc, c.spawnCheckRadius.get().doubleValue());
        INenCapability cap = nearest != null ? NenCapabilityProvider.getOrNull(nearest) : null;

        // Mafiosos (sin Nen): se retiran del territorio de un jugador aliado de la mafia.
        if (MAFIA_FACTION_IDS.contains(id)) {
            if (cap != null && cap.getReputationMafia() >= c.spawnMafiaAllyThreshold.get()) {
                event.setSpawnCancelled(true);
            }
            return;
        }

        // NPCs sin requisito de rango (civiles): no se tocan.
        if (def.requiredRank() == null) return;

        boolean allowed = false;
        if (cap != null && cap.isNenUnlocked()) {
            int effectiveReq = def.requiredRank().ordinal();
            // Los criminales con Nen reaccionan a tu reputacion con la Asociacion.
            if (def.hostile() && def.hasNen()) {
                int rep = cap.getReputationAssociation();
                // Notorio, o con el Ojo de Aura sin sellar encima: te buscan.
                if (rep <= c.spawnNotoriousThreshold.get()
                        || UnderworldEnding.of(cap) == UnderworldEnding.PROPIO) effectiveReq -= 1;
                else if (rep >= c.spawnRespectedThreshold.get()) effectiveReq += 1;  // respetado: te evitan
            }
            if (cap.getHunterRank().ordinal() >= effectiveReq) allowed = true;
        }
        if (!allowed) {
            event.setSpawnCancelled(true);
        }
    }

    /** ¿Está junto a la cama de alguien conectado, o en la aldea de un clan? */
    public static boolean isHome(Entity e) { return e.level() instanceof ServerLevel level && isHome(level, e.blockPosition()); }

    public static boolean isHome(ServerLevel level, BlockPos at) {
        if (level.dimension() != Level.OVERWORLD) return false;
        int home = NenConfig.COMMON.spawnHomeRadius.get(), clan = NenConfig.COMMON.spawnClanRadius.get();
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            BlockPos bed = p.getRespawnDimension() == Level.OVERWORLD ? p.getRespawnPosition() : null;
            if (home > 0 && bed != null && bed.closerThan(at, home)) return true;
        }
        return clan > 0 && Clans.of(level.getServer()).isNear(at, clan);
    }
}
