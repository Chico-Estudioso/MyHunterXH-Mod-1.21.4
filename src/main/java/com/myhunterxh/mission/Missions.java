package com.myhunterxh.mission;

import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.network.OpenMissionBoardPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Lógica del sistema de misiones. Al interactuar con el tablón se abre la GUI
 * (OpenMissionBoardPacket). Los botones de la GUI envían MissionActionPacket al servidor.
 */
public final class Missions {

    private static final int FRAGMENTS_PER_STAR = 5;

    private Missions() {}

    /** Interacción con el tablón: envía el paquete para abrir la GUI en el cliente. */
    public static void interact(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            player.displayClientMessage(
                    Component.literal("Solo los Cazadores examinados aceptan misiones."), false);
            return;
        }
        PacketDistributor.sendToPlayer(player, new OpenMissionBoardPacket());
    }

    /** Maneja las acciones enviadas desde los botones de la GUI. */
    public static void handleAction(ServerPlayer player, String action) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) return;
        switch (action) {
            case "accept" -> { if (!cap.hasMission()) assign(player, cap); }
            case "submit" -> {
                if (!cap.hasMission()) return;
                if ("entrega".equals(cap.getMissionType())) tryDeliver(player, cap);
                else if ("exploracion".equals(cap.getMissionType())) tryExplore(player, cap);
                else report(player, cap);
            }
            case "cancel" -> { if (cap.hasMission()) cancelMission(player, cap); }
        }
    }

    /** Nivel de tier del jugador (0 = sin estrella, 1 = 1★, 2+ = 2★+). */
    public static int tier(INenCapability cap) {
        return Math.max(0, cap.getHunterRank().ordinal() - HunterRank.HUNTER.ordinal());
    }

    /** Descripción legible de la misión activa. */
    public static String describeActive(INenCapability cap) {
        return describe(cap);
    }

    // ---- lógica interna -------------------------------------------------------

    private static void assign(ServerPlayer player, INenCapability cap) {
        RandomSource rng = player.getRandom();
        int t = tier(cap);
        int repAssoc = cap.getReputationAssociation();

        // Misiones de alto rango exclusivas con reputación suficiente (10% de probabilidad extra).
        if (repAssoc >= 100 && rng.nextInt(10) == 0) {
            assignEliteMission(player, cap, repAssoc);
            return;
        }

        int roll = rng.nextInt(3);

        String type;
        String target = "";
        int required;
        boolean fragment = false;

        if (roll == 0) {
            type = "caza";
            if (t >= 2) { target = "cazador_renegado"; required = 3; fragment = true; }
            else if (t == 1) { target = "delincuente_nen"; required = 4; }
            else { target = "maton_callejero"; required = 5; }
        } else if (roll == 1) {
            type = "entrega";
            target = "minecraft:iron_ingot";
            required = 8 + t * 4;
        } else {
            type = "exploracion";
            target = "puesto";
            required = 1;
        }

        // Para exploración: guardar posición de origen como "X:Z" en target
        if ("exploracion".equals(type)) {
            target = (int) player.getX() + ":" + (int) player.getZ();
        }

        cap.setMissionType(type);
        cap.setMissionTarget(target);
        cap.setMissionRequired(required);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(fragment);
        NenCapabilityProvider.sync(player);

        player.level().playSound(null, player.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("item.book.page_turn"), SoundSource.PLAYERS, 0.8F, 1.1F);
        player.displayClientMessage(Component.literal("§6Misión aceptada: §f" + describe(cap)), false);
        PacketDistributor.sendToPlayer(player, new OpenMissionBoardPacket());
    }

    /**
     * Misión de élite disponible solo con reputación ≥ 100.
     * Caza a los criminales más peligrosos y garantiza un fragmento de estrella.
     */
    private static void assignEliteMission(ServerPlayer player, INenCapability cap, int repAssoc) {
        String target;
        int required;
        if (repAssoc >= 200) {
            target   = "guardia_real";
            required = 2;
        } else {
            target   = "mercenario_elite";
            required = 3;
        }
        cap.setMissionType("caza_elite");
        cap.setMissionTarget(target);
        cap.setMissionRequired(required);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(true);
        NenCapabilityProvider.sync(player);
        player.level().playSound(null, player.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("item.book.page_turn"), SoundSource.PLAYERS, 0.8F, 1.3F);
        player.displayClientMessage(Component.literal(
                "§b[ÉLITE] §6Misión de Alto Rango: §fEliminar " + required + "x " + target + " §7(★ fragmento garantizado)"), false);
        PacketDistributor.sendToPlayer(player, new OpenMissionBoardPacket());
    }

    private static void report(ServerPlayer player, INenCapability cap) {
        player.displayClientMessage(Component.literal("Misión en curso: " + describe(cap)
                + " (" + cap.getMissionProgress() + "/" + cap.getMissionRequired() + ")"), false);
    }

    private static void tryDeliver(ServerPlayer player, INenCapability cap) {
        int needed = cap.getMissionRequired();
        int have = player.getInventory().countItem(itemFromId(cap.getMissionTarget()));
        if (have < needed) {
            player.displayClientMessage(Component.literal(
                    "Entrega: faltan recursos (" + have + "/" + needed + ")"), false);
            return;
        }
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

    private static void tryExplore(ServerPlayer player, INenCapability cap) {
        // target guardado como "X:Z" al aceptar; verificar distancia mínima de 200 bloques.
        String[] parts = cap.getMissionTarget().split(":");
        if (parts.length == 2) {
            try {
                double ox = Double.parseDouble(parts[0]);
                double oz = Double.parseDouble(parts[1]);
                double dx = player.getX() - ox;
                double dz = player.getZ() - oz;
                if (Math.sqrt(dx * dx + dz * dz) < 200.0) {
                    player.displayClientMessage(Component.literal(
                            "§cDebes viajar al menos 200 bloques del puesto de origen."), false);
                    return;
                }
            } catch (NumberFormatException ignored) {}
        }
        complete(player, cap);
    }

    private static void cancelMission(ServerPlayer player, INenCapability cap) {
        cap.setMissionType("");
        cap.setMissionTarget("");
        cap.setMissionRequired(0);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(false);
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(Component.literal("Misión cancelada."), false);
        PacketDistributor.sendToPlayer(player, new OpenMissionBoardPacket());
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
        if (!"caza".equals(cap.getMissionType()) && !"caza_elite".equals(cap.getMissionType())) return;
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
        int t = tier(cap);
        boolean elite = "caza_elite".equals(cap.getMissionType());

        cap.addHunterXP(elite ? 300 + t * 150 : 50 + t * 75);
        cap.addReputationAssociation(elite ? 25 + t * 10 : 10 + t * 5);
        cap.addJenny(elite ? 2000 + t * 1500 : 500 + t * 750);
        cap.addMissionsCompleted(1);
        giveItem(player, new ItemStack(Items.GOLD_INGOT, 3 + t * 2));
        giveItem(player, new ItemStack(t >= 2 ? Items.DIAMOND : Items.IRON_INGOT, 1 + t));
        giveItem(player, new ItemStack(com.myhunterxh.common.registry.ModItems.JENNY.get(), 5 + t * 5));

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
        player.level().playSound(null, player.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.6F, 1.2F);
        player.displayClientMessage(Component.literal("§a¡Misión completada! §fRecompensa entregada."), false);
        PacketDistributor.sendToPlayer(player, new OpenMissionBoardPacket());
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
            case "caza"      -> "Eliminar " + cap.getMissionRequired() + "x " + cap.getMissionTarget();
            case "caza_elite"-> "[ÉLITE] Eliminar " + cap.getMissionRequired() + "x " + cap.getMissionTarget();
            case "mafia_caza"-> "[MAFIA] Eliminar " + cap.getMissionRequired() + "x " + cap.getMissionTarget();
            case "entrega"   -> "Entregar " + cap.getMissionRequired() + "x " + cap.getMissionTarget();
            case "exploracion" -> "Llegar a otro Puesto (200+ bloques del origen)";
            default -> "-";
        };
    }
}
