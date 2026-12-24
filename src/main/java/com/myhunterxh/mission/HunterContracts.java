package com.myhunterxh.mission;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.OpenHunterComputerPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Contratos del Ordenador de Cazador. Reutiliza el unico slot de mision de la capability
 * (igual que el tablon y la mafia) para no duplicar estado: el progreso de caza/exterminio
 * lo sigue avanzando {@link Missions#onKill}, la entrega {@code tryDeliver} y la exploracion
 * {@code tryExplore} a traves de los botones del tablon/ordenador.
 *
 * <p>Categorias (segun el mega-prompt):</p>
 * <ul>
 *   <li><b>Cazarrecompensas</b>: eliminar un objetivo concreto (NPC del mod).</li>
 *   <li><b>Recoleccion</b>: conseguir X items del mod dificiles de obtener.</li>
 *   <li><b>Exploracion</b>: alejarse a coordenadas/estructura.</li>
 *   <li><b>Eliminacion masiva</b>: matar X de un tipo de mob vanilla.</li>
 * </ul>
 * La recompensa principal es <b>XP de Cazador</b> (ver {@link Missions} complete()), y el
 * rol Cazarrecompensas recibe bonus en cualquiera de estos contratos.
 */
public final class HunterContracts {

    /** Categorias ofrecidas por el ordenador. */
    public enum Category { BOUNTY, GATHER, EXPLORE, MASS }

    private HunterContracts() {}

    /** Clic derecho del Ordenador (con tarjeta): abre la GUI de contratos en el cliente. */
    public static void open(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            player.displayClientMessage(
                    Component.translatable("mission.myhunterxh.computer_need_card"), true);
            return;
        }
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new OpenHunterComputerPacket());
    }

    /** Cómo se guarda cada categoría en la misión activa. */
    public static String type(Category category) {
        return switch (category) {
            case BOUNTY -> "caza";
            case GATHER -> "entrega";
            case EXPLORE -> "exploracion";
            case MASS -> "exterminio";
        };
    }

    /** Lo que pide cada contrato según tu rango. */
    public static Missions.Terms terms(Category category, int t) {
        return switch (category) {
            case BOUNTY -> new Missions.Terms(t >= 2 ? "cazador_renegado" : t == 1 ? "asesino_sueldo" : "delincuente_nen", 2 + t, t >= 2);
            case GATHER -> new Missions.Terms("myhunterxh:nen_imbued_token", 3 + t, false);
            case EXPLORE -> new Missions.Terms("", 1, false);
            case MASS -> new Missions.Terms(t == 0 ? "zombie" : t == 1 ? "skeleton" : "pillager", 10 + t * 5, t >= 2);
        };
    }

    /** Acepta un contrato de la categoria indicada (si no hay otro activo). */
    public static void accept(ServerPlayer player, Category category) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) return;
        if (cap.hasMission()) {
            player.displayClientMessage(Component.translatable("mission.myhunterxh.contract_active"), true);
            return;
        }
        if (Missions.refuseResting(player, cap, type(category))) return;
        Missions.Terms terms = terms(category, Missions.tier(cap));
        set(cap, type(category), category == Category.EXPLORE ? (int) player.getX() + ":" + (int) player.getZ() : terms.target(),
                terms.required(), terms.fragment());
        NenCapabilityProvider.sync(player);
        player.level().playSound(null, player.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("block.note_block.pling"),
                SoundSource.PLAYERS, 0.7F, 1.4F);
        player.displayClientMessage(Component.translatable("mission.myhunterxh.contract_accepted",
                Missions.describeActive(cap)), false);
    }

    /** Reenvia al manejador comun del tablon (entrega/exploracion/cancelar). */
    public static void submit(ServerPlayer player) {
        Missions.handleAction(player, "submit");
    }

    public static void cancel(ServerPlayer player) {
        Missions.handleAction(player, "cancel");
    }

    private static void set(INenCapability cap, String type, String target, int required, boolean fragment) {
        cap.setMissionType(type);
        cap.setMissionTarget(target);
        cap.setMissionRequired(required);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(fragment);
    }
}
