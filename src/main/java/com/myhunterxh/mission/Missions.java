package com.myhunterxh.mission;

import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Logica del sistema de misiones (tablon de los Puestos de Cazadores). Interaccion por
 * mensajes: asigna una mision segun el rango, reporta progreso y entrega recompensas.
 */
public final class Missions {

    private static final int FRAGMENTS_PER_STAR = 5;

    private Missions() {}

    /** Interaccion del jugador con un tablon de misiones. */
    public static void interact(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            player.displayClientMessage(Component.literal("Solo los Cazadores examinados aceptan misiones."), false);
            return;
        }
        if (!cap.hasMission()) {
            assign(player, cap);
            return;
        }
        switch (cap.getMissionType()) {
            case "entrega" -> tryDeliver(player, cap);
            case "exploracion" -> complete(player, cap); // llegar a otro tablon la completa
            default -> report(player, cap);              // caza: se completa al matar
        }
    }

    private static void assign(ServerPlayer player, INenCapability cap) {
        RandomSource rng = player.getRandom();
        HunterRank rank = cap.getHunterRank();
        int tier = Math.max(0, rank.ordinal() - HunterRank.HUNTER.ordinal()); // 0=sin estrella, 1=1*, 2+=2*
        int roll = rng.nextInt(3);

        String type;
        String target = "";
        int required;
        boolean fragment = false;

        if (roll == 0) {
            type = "caza";
            if (tier >= 2) { target = "cazador_renegado"; required = 3; fragment = true; }
            else if (tier == 1) { target = "delincuente_nen"; required = 4; }
            else { target = "maton_callejero"; required = 5; }
        } else if (roll == 1) {
            type = "entrega";
            target = "minecraft:iron_ingot";
            required = 8 + tier * 4;
        } else {
            type = "exploracion";
            target = "puesto";
            required = 1;
        }

        cap.setMissionType(type);
        cap.setMissionTarget(target);
        cap.setMissionRequired(required);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(fragment);
        NenCapabilityProvider.sync(player);

        player.displayClientMessage(Component.literal("Nueva mision: " + describe(cap)), false);
    }

    private static void report(ServerPlayer player, INenCapability cap) {
        player.displayClientMessage(Component.literal("Mision en curso: " + describe(cap)
                + " (" + cap.getMissionProgress() + "/" + cap.getMissionRequired() + ")"), false);
    }

    private static void tryDeliver(ServerPlayer player, INenCapability cap) {
        int needed = cap.getMissionRequired();
        int have = player.getInventory().countItem(itemFromId(cap.getMissionTarget()));
        if (have < needed) {
            player.displayClientMessage(Component.literal("Entrega: faltan recursos ("
                    + have + "/" + needed + ")"), false);
            return;
        }
        // Consume los items requeridos.
        int toRemove = needed;
        for (int i = 0; i < player.getInventory().getContainerSize() && toRemove > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(itemFromId(cap.getMissionTarget()))) {
                int take = Math.min(toRemove, stack.getCount());
                stack.shrink(take);
                toRemove -= take;
            }
        }
        complete(player, cap);
    }

    /** Avanza el progreso de una misión de caza (o mafia_caza) al matar al objetivo. */
    public static void onKill(ServerPlayer player, String entityName) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if ("mafia_caza".equals(cap.getMissionType())) {
            if (!entityName.equals(cap.getMissionTarget())) return;
            cap.setMissionProgress(cap.getMissionProgress() + 1);
            if (cap.getMissionProgress() >= cap.getMissionRequired()) {
                MafiaMissions.complete(player, cap);
            } else {
                NenCapabilityProvider.sync(player);
                player.displayClientMessage(Component.literal("[Mafia] " + cap.getMissionProgress()
                        + "/" + cap.getMissionRequired()), true);
            }
            return;
        }
        if (!"caza".equals(cap.getMissionType())) return;
        if (!entityName.equals(cap.getMissionTarget())) return;
        cap.setMissionProgress(cap.getMissionProgress() + 1);
        if (cap.getMissionProgress() >= cap.getMissionRequired()) {
            complete(player, cap);
        } else {
            NenCapabilityProvider.sync(player);
            player.displayClientMessage(Component.literal("Caza: " + cap.getMissionProgress()
                    + "/" + cap.getMissionRequired()), true);
        }
    }

    private static void complete(ServerPlayer player, INenCapability cap) {
        int tier = Math.max(0, cap.getHunterRank().ordinal() - HunterRank.HUNTER.ordinal());

        // Recompensas: XP de Nen, oro, materiales y reputacion.
        cap.addHunterXP(50 + tier * 75);
        cap.addReputationAssociation(10 + tier * 5);
        giveItem(player, new ItemStack(Items.GOLD_INGOT, 3 + tier * 2));
        giveItem(player, new ItemStack(tier >= 2 ? Items.DIAMOND : Items.IRON_INGOT, 1 + tier));

        if (cap.isMissionGivesFragment()) {
            cap.addStarFragments(1);
            if (cap.getStarFragments() >= FRAGMENTS_PER_STAR) {
                cap.setStarFragments(cap.getStarFragments() - FRAGMENTS_PER_STAR);
                cap.addHunterXP(2000);
                player.displayClientMessage(Component.literal("¡Has reunido una estrella de Cazador!"), false);
            } else {
                player.displayClientMessage(Component.literal("Fragmento de estrella ("
                        + cap.getStarFragments() + "/" + FRAGMENTS_PER_STAR + ")"), false);
            }
        }

        cap.setMissionType("");
        cap.setMissionTarget("");
        cap.setMissionRequired(0);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(false);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(Component.literal("¡Mision completada! Recompensa entregada."), false);
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static net.minecraft.world.item.Item itemFromId(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                net.minecraft.resources.ResourceLocation.parse(id));
    }

    private static String describe(INenCapability cap) {
        return switch (cap.getMissionType()) {
            case "caza" -> "Eliminar " + cap.getMissionRequired() + "x " + cap.getMissionTarget();
            case "entrega" -> "Entregar " + cap.getMissionRequired() + "x " + cap.getMissionTarget() + " en otro Puesto";
            case "exploracion" -> "Llegar a otro Puesto de Cazadores";
            default -> "-";
        };
    }
}
