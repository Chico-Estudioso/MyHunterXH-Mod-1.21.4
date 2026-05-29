package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Regla global: los NPC con Nen solo aparecen si hay cerca un jugador examinado cuyo
 * rango alcanza el requisito del NPC (escala de peligro por rango). Solo afecta a los
 * spawns naturales/de generacion.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class NenSpawnGate {

    private static final double CHECK_RADIUS = 96.0;

    private NenSpawnGate() {}

    @SubscribeEvent
    public static void onFinalizeSpawn(final FinalizeSpawnEvent event) {
        if (!(event.getEntity() instanceof WorldNpcEntity npc)) return;

        EntitySpawnReason reason = event.getSpawnType();
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return;

        ModWorldNpcs.NpcDef def = ModWorldNpcs.npcDef(
                BuiltInRegistries.ENTITY_TYPE.getKey(npc.getType()).getPath());
        if (def == null || def.requiredRank() == null) return;

        Player nearest = npc.level().getNearestPlayer(npc, CHECK_RADIUS);
        boolean allowed = false;
        if (nearest != null) {
            INenCapability cap = NenCapabilityProvider.getOrNull(nearest);
            if (cap != null && cap.isNenUnlocked()
                    && cap.getHunterRank().ordinal() >= def.requiredRank().ordinal()) {
                allowed = true;
            }
        }
        if (!allowed) {
            event.setSpawnCancelled(true);
        }
    }
}
