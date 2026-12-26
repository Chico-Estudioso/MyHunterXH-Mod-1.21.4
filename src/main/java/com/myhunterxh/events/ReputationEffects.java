package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

import java.util.Set;

/**
 * Efectos pasivos de reputación sobre el comportamiento de los NPCs:
 * <ul>
 *   <li>reputaciónAsociación > 50 → Cazadores Experimentados no te atacan (ni represalia)
 *   <li>reputaciónMafia > 0       → Mafiosos (sin Nen) te ignoran
 * </ul>
 * El efecto de aliado activo de Cazadores de Élite se implementa en
 * {@link com.myhunterxh.entity.ai.ReputationAllyGoal} (meta de IA).
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ReputationEffects {

    private static final Set<String> MAFIOSO_BASIC_IDS = Set.of("maton_callejero", "mafioso_armado");

    private ReputationEffects() {}

    @SubscribeEvent
    public static void onChangeTarget(final LivingChangeTargetEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getNewAboutToBeSetTarget() instanceof Player player)) return;

        LivingEntity npc = event.getEntity();
        // En un grupo decide el grupo, no cada uno.
        if (npc instanceof WorldNpcEntity w && w.squad() != null) return;
        String npcId = BuiltInRegistries.ENTITY_TYPE.getKey(npc.getType()).getPath();
        INenCapability cap = player.getData(ModCapabilities.NEN);
        NenConfig c = NenConfig.COMMON;

        // Cazadores Experimentados no atacan al jugador con rep suficiente
        if ("cazador_experimentado".equals(npcId)
                && cap.getReputationAssociation() > c.repAssocNoAggroExp.get()) {
            event.setCanceled(true);
            return;
        }

        // Cazadores de Élite no atacan al jugador con rep suficiente
        if ("cazador_elite".equals(npcId)
                && cap.getReputationAssociation() > c.repAssocNoAggroElite.get()) {
            event.setCanceled(true);
            return;
        }

        // Avalado por el Corredor: las familias no te atacan... mientras no les pegues tú primero.
        if ((MAFIOSO_BASIC_IDS.contains(npcId) || "guardia_mafia".equals(npcId) || "jefe_mafioso".equals(npcId))
                && npc.getLastHurtByMob() != player
                && com.myhunterxh.mission.MafiaMissions.welcomes(cap)) {
            event.setCanceled(true);
            return;
        }

        // Matones y mafiosos armados ignoran al jugador con rep mafia suficiente
        if (MAFIOSO_BASIC_IDS.contains(npcId)
                && cap.getReputationMafia() > c.repMafiaIgnoreBasic.get()) {
            event.setCanceled(true);
            return;
        }

        // Guardias de la mafia ignoran al jugador con rep mafia suficiente
        if ("guardia_mafia".equals(npcId)
                && cap.getReputationMafia() > c.repMafiaIgnoreGuards.get()) {
            event.setCanceled(true);
        }
    }
}
