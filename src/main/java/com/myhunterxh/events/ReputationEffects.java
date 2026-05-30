package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModCapabilities;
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

    /** Rep. con la Asociación necesaria para que cazadores experimentados no ataquen. */
    private static final int REP_ASSOC_NO_AGGRO_EXP   = 50;
    /** Rep. con la Asociación necesaria para que cazadores élite no ataquen. */
    private static final int REP_ASSOC_NO_AGGRO_ELITE  = 100;
    /** Rep. con la Mafia necesaria para que matones/armados ignoren al jugador. */
    private static final int REP_MAFIA_IGNORE_BASIC    = 0;
    /** Rep. con la Mafia necesaria para que los guardias de la mafia ignoren al jugador. */
    private static final int REP_MAFIA_IGNORE_GUARDS   = 100;

    private static final Set<String> MAFIOSO_BASIC_IDS = Set.of("maton_callejero", "mafioso_armado");

    private ReputationEffects() {}

    @SubscribeEvent
    public static void onChangeTarget(final LivingChangeTargetEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getNewAboutToBeSetTarget() instanceof Player player)) return;

        LivingEntity npc = event.getEntity();
        String npcId = BuiltInRegistries.ENTITY_TYPE.getKey(npc.getType()).getPath();
        INenCapability cap = player.getData(ModCapabilities.NEN);

        // Cazadores Experimentados no atacan al jugador con rep > 50
        if ("cazador_experimentado".equals(npcId)
                && cap.getReputationAssociation() > REP_ASSOC_NO_AGGRO_EXP) {
            event.setCanceled(true);
            return;
        }

        // Cazadores de Élite no atacan al jugador con rep > 100
        if ("cazador_elite".equals(npcId)
                && cap.getReputationAssociation() > REP_ASSOC_NO_AGGRO_ELITE) {
            event.setCanceled(true);
            return;
        }

        // Matones y mafiosos armados ignoran al jugador con rep mafia > 0
        if (MAFIOSO_BASIC_IDS.contains(npcId)
                && cap.getReputationMafia() > REP_MAFIA_IGNORE_BASIC) {
            event.setCanceled(true);
            return;
        }

        // Guardias de la mafia ignoran al jugador con rep mafia > 100
        if ("guardia_mafia".equals(npcId)
                && cap.getReputationMafia() > REP_MAFIA_IGNORE_GUARDS) {
            event.setCanceled(true);
        }
    }
}
