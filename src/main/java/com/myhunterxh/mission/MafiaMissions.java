package com.myhunterxh.mission;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.network.OpenMafiaMissionPacket;
import com.myhunterxh.story.underworld.UnderworldEnding;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Misiones alternativas del Jefe Mafioso, disponibles cuando
 * reputaciónMafia > 50. Misiones de tipo "trabajo sucio": caza de objetivos
 * específicos con recompensas en efectivo (lingotes de oro) y reputación mafia.
 */
public final class MafiaMissions {

    private MafiaMissions() {}

    /**
     * ¿Aceptan las familias trabajar contigo? Por reputación, o porque <b>el Corredor te avala</b> mientras
     * dura el arco del Inframundo. Sin el aval era imposible empezar: los trabajos pedían una reputación
     * que solo se gana haciendo esos mismos trabajos.
     */
    public static boolean welcomes(INenCapability cap) {
        if (cap.getReputationMafia() > NenConfig.COMMON.repMafiaMissionsUnlock.get()) return true;
        return UnderworldStory.isVouched(cap);
    }

    /** Interacción con el Jefe Mafioso: abre la pantalla de trabajos de la mafia. */
    public static void interact(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenMafiaMissionPacket());
    }

    /** Acciones desde la pantalla de trabajos (aceptar / abandonar). */
    public static void handleAction(ServerPlayer player, String action) {
        INenCapability cap = NenCapabilityProvider.get(player);
        // Solo si el Jefe ofrece trabajos (misma puerta que el mob interact).
        if (!welcomes(cap)) return;
        switch (action) {
            case "accept" -> { if (!cap.hasMission()) assign(player, cap); }
            case "cancel" -> { if ("mafia_caza".equals(cap.getMissionType())) cancel(player, cap); }
            default -> {}
        }
    }

    private static void assign(ServerPlayer player, INenCapability cap) {
        RandomSource rng = player.getRandom();
        int repMafia = cap.getReputationMafia();
        NenConfig c = NenConfig.COMMON;

        // Objetivos según reputación con la mafia (umbrales en NenConfig).
        String target;
        int required;
        if (repMafia > c.mafiaRepThresholdHigh.get()) {
            target = "cazador_elite";
            required = 2;
        } else if (repMafia > c.mafiaRepThresholdMid.get()) {
            target = "cazador_experimentado";
            required = 3;
        } else {
            // rep 51-100: targets más suaves
            String[] pool = { "cazador_novel", "delincuente_nen" };
            target = pool[rng.nextInt(pool.length)];
            required = 4;
        }

        cap.setMissionType("mafia_caza");
        cap.setMissionTarget(target);
        cap.setMissionRequired(required);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(false);
        NenCapabilityProvider.sync(player);

        player.displayClientMessage(Component.translatable("mission.myhunterxh.mafia.assigned",
                required, Component.translatable("entity.myhunterxh." + target)), false);
        // Refresca la pantalla con el trabajo recién aceptado.
        PacketDistributor.sendToPlayer(player, new OpenMafiaMissionPacket());
    }

    private static void cancel(ServerPlayer player, INenCapability cap) {
        cap.setMissionType("");
        cap.setMissionTarget("");
        cap.setMissionRequired(0);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(false);
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(Component.translatable("mission.myhunterxh.mafia.cancelled"), false);
        PacketDistributor.sendToPlayer(player, new OpenMafiaMissionPacket());
    }

    /** Completa una misión de mafia (llamado desde Missions.onKill cuando tipo=mafia_caza). */
    public static void complete(ServerPlayer player, INenCapability cap) {
        // Recompensas: mucho oro, reputación con la mafia, sin XP de Cazador.
        NenConfig c = NenConfig.COMMON;
        int bonus = Math.max(0, cap.getReputationMafia() / 50);
        // El Cazarrecompensas gana en TODOS los contratos: aqui, oro/jenny extra y algo de
        // XP de Cazador (que estos trabajos normalmente no dan) escalado por su bonus de rol.
        float bountyMult = com.myhunterxh.nen.system.RoleAttributes.contractBonus(cap);
        boolean isBounty = cap.getHunterRole() == com.myhunterxh.nen.HunterRole.BOUNTY;
        giveItem(player, new ItemStack(Items.GOLD_INGOT,
                Math.round((c.mafiaGoldBase.get() + bonus * c.mafiaGoldPerBonus.get()) * bountyMult)));
        cap.addReputationMafia(c.mafiaRepReward.get() + bonus * c.mafiaRepRewardPerBonus.get());
        float jennyMult = UnderworldEnding.of(cap) == UnderworldEnding.FAMILIAS ? c.endingFamilyJenny.get().floatValue() : 1.0F;
        cap.addJenny(Math.round((c.mafiaJennyBase.get() + bonus * c.mafiaJennyPerBonus.get()) * bountyMult * jennyMult));
        if (isBounty) {
            int xp = Math.round((c.missionXpBase.get() + Missions.tier(cap) * c.missionXpPerTier.get())
                    * bountyMult);
            cap.addHunterXP(xp);
            player.displayClientMessage(Component.translatable("mission.myhunterxh.mafia.bounty_xp", xp), true);
        }
        cap.addMissionsCompleted(1);
        giveItem(player, new ItemStack(com.myhunterxh.common.registry.ModItems.JENNY.get(),
                c.mafiaJennyItemBase.get() + bonus * c.mafiaJennyItemPerBonus.get()));

        cap.setMissionType("");
        cap.setMissionTarget("");
        cap.setMissionRequired(0);
        cap.setMissionProgress(0);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(Component.translatable("mission.myhunterxh.mafia.completed"), false);
        UnderworldStory.onJobDone(player, cap);
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
