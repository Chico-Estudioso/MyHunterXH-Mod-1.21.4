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

    private static final int REP_ASSOC_NO_AGGRO = 50;
    private static final int REP_MAFIA_IGNORE   = 0;

    /** IDs de entidad considerados "mafiosos" para el efecto de reputación. */
    private static final Set<String> MAFIOSO_IDS = Set.of(
            "maton_callejero", "mafioso_armado", "guardia_mafia");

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
                && cap.getReputationAssociation() > REP_ASSOC_NO_AGGRO) {
            event.setCanceled(true);
            return;
        }

        // Mafiosos ignoran al jugador con rep > 0
        if (MAFIOSO_IDS.contains(npcId)
                && cap.getReputationMafia() > REP_MAFIA_IGNORE) {
            event.setCanceled(true);
        }
    }
}
