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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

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

    /** A quién pueden mandarte, según lo que se fían de ti. Si hay varios, sale uno al azar. */
    public static List<String> targets(INenCapability cap) {
        NenConfig c = NenConfig.COMMON;
        int rep = cap.getReputationMafia();
        return rep > c.mafiaRepThresholdHigh.get() ? List.of("cazador_elite")
                : rep > c.mafiaRepThresholdMid.get() ? List.of("cazador_experimentado")
                : List.of("cazador_novel", "delincuente_nen");
    }

    public static int required(INenCapability cap) {
        NenConfig c = NenConfig.COMMON;
        int rep = cap.getReputationMafia();
        return rep > c.mafiaRepThresholdHigh.get() ? 2 : rep > c.mafiaRepThresholdMid.get() ? 3 : 4;
    }

    /** Lo que pagan: oro, Jenny y reputación. XP de Cazador, solo a quien es Cazarrecompensas. */
    public static Missions.Pay pay(INenCapability cap) {
        NenConfig c = NenConfig.COMMON;
        int bonus = Math.max(0, cap.getReputationMafia() / 50);
        float bounty = com.myhunterxh.nen.system.RoleAttributes.contractBonus(cap);
        float jenny = UnderworldEnding.of(cap) == UnderworldEnding.FAMILIAS ? c.endingFamilyJenny.get().floatValue() : 1.0F;
        int xp = cap.getHunterRole() != com.myhunterxh.nen.HunterRole.BOUNTY ? 0
                : Math.round((c.missionXpBase.get() + Missions.tier(cap) * c.missionXpPerTier.get()) * bounty);
        return new Missions.Pay(xp, Math.round((c.mafiaJennyBase.get() + bonus * c.mafiaJennyPerBonus.get()) * bounty * jenny),
                c.mafiaRepReward.get() + bonus * c.mafiaRepRewardPerBonus.get(),
                List.of(new ItemStack(Items.GOLD_INGOT, Math.round((c.mafiaGoldBase.get() + bonus * c.mafiaGoldPerBonus.get()) * bounty)),
                        new ItemStack(com.myhunterxh.common.registry.ModItems.JENNY.get(),
                                c.mafiaJennyItemBase.get() + bonus * c.mafiaJennyItemPerBonus.get())));
    }

    private static void assign(ServerPlayer player, INenCapability cap) {
        List<String> pool = targets(cap);
        String target = pool.get(player.getRandom().nextInt(pool.size()));
        int required = required(cap);

        cap.setMissionType("mafia_caza");
        cap.setMissionTarget(target);
        cap.setMissionRequired(required);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(false);
        NenCapabilityProvider.sync(player);

        player.displayClientMessage(Component.translatable("mission.myhunterxh.mafia.assigned",
                required, Component.translatable("entity.myhunterxh." + target)), false);
    }

    private static void cancel(ServerPlayer player, INenCapability cap) {
        cap.setMissionType("");
        cap.setMissionTarget("");
        cap.setMissionRequired(0);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(false);
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(Component.translatable("mission.myhunterxh.mafia.cancelled"), false);
    }

    /** Completa una misión de mafia (llamado desde Missions.onKill cuando tipo=mafia_caza). */
    public static void complete(ServerPlayer player, INenCapability cap) {
        Missions.Pay pay = pay(cap);
        for (ItemStack stack : pay.items()) giveItem(player, stack);
        cap.addReputationMafia(pay.reputation());
        cap.addJenny(pay.jenny());
        if (pay.xp() > 0) {
            int xp = cap.addHunterXP(pay.xp());
            player.displayClientMessage(Component.translatable("mission.myhunterxh.mafia.bounty_xp", xp), true);
        }
        cap.addMissionsCompleted(1);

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
