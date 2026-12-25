package com.myhunterxh.island;

import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.island.training.IslandTraining;
import com.myhunterxh.island.training.Trainings;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.OpenShopPacket;
import com.myhunterxh.story.StoryChoices;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Los vecinos fijos de la isla: no se mueven, no se les puede hacer daño y cada uno atiende a lo suyo. */
public final class IslandFolk {

    private static final String TAG = "IslandRole";
    private static final int HINTS = 8;
    /** Lo que se les escapa a los que ya te han visto: primero lo de cualquier vuelta y después lo del tercer acto. */
    public static final int AGAIN = 6, SEA = 4;

    private IslandFolk() {}

    /** Convierte a una entidad recién creada en vecino. {@code role} vacío = atiende como siempre. */
    public static void settle(Mob npc, String role, String name, int yaw) {
        npc.setNoAi(true);
        npc.setInvulnerable(true);
        npc.setPersistenceRequired();
        npc.setYRot(yaw);
        npc.setYBodyRot(yaw);
        npc.setYHeadRot(yaw);
        if (!name.isEmpty()) {
            npc.setCustomName(Component.literal(name));
            npc.setCustomNameVisible(true);
        }
        npc.getPersistentData().putString(TAG, role);
    }

    public static boolean isResident(Entity e) {
        return e.getPersistentData().contains(TAG);
    }

    public static boolean isRole(Entity e, String role) {
        return role.equals(e.getPersistentData().getString(TAG));
    }

    /** Hablarle. True si lo ha atendido él (si no, sigue lo normal de esa entidad). */
    static boolean talk(ServerPlayer p, Entity npc) {
        if (!isResident(npc)) return false;
        switch (npc.getPersistentData().getString(TAG)) {
            case "naipe" -> PacketDistributor.sendToPlayer(p, new OpenShopPacket("naipe"));
            case "contratos" -> Missions.interact(p);
            case "barquero" -> ferry(p, npc);
            case "vecino" -> p.sendSystemMessage(Component.translatable("island.myhunterxh.hint",
                    npc.getDisplayName(), Component.translatable(says(p))));
            case "maestro" -> teach(p, npc);
            case "primero" -> { if (!com.myhunterxh.expedition.ActThree.talk(p)) com.myhunterxh.prestige.Offering.open(p); }
            case "guardian" -> p.displayClientMessage(Component.translatable("island.myhunterxh.guardian"), true);
            default -> { return false; }
        }
        return true;
    }

    /** Un consejo o, a quien ya ha renacido, la mitad de las veces algo que no debería recordar. */
    private static String says(ServerPlayer p) {
        var cap = com.myhunterxh.nen.capability.NenCapabilityProvider.get(p);
        if (!cap.innate().isReborn() || p.getRandom().nextBoolean()) return "island.myhunterxh.hint" + (1 + p.getRandom().nextInt(HINTS));
        return "island.myhunterxh.again" + (1 + p.getRandom().nextInt(com.myhunterxh.expedition.Districts.isActThree(cap) ? AGAIN + SEA : AGAIN));
    }

    private static String entityId(Entity npc) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(npc.getType()).getPath();
    }

    private static void ferry(ServerPlayer p, Entity npc) {
        StoryChoices.ask(p, entityId(npc), "Barquero", "Llevo gente a casa. Traer, no traigo: aquí se entra por la llave.",
                List.of(new StoryChoices.Option("home", "Volver a casa", "Al sitio desde el que entraste"),
                        new StoryChoices.Option("map", "Mirar el mapa", ""),
                        new StoryChoices.Option("stay", "Me quedo", "")),
                (player, id) -> {
                    if ("home".equals(id)) IslandMap.goHome(player);
                    else if ("map".equals(id)) IslandMap.open(player);
                }, null);
    }

    private static void teach(ServerPlayer p, Entity npc) {
        IslandSite site = IslandSite.near(npc.getX(), npc.getZ(), 0);
        IslandTraining training = site == null ? null : IslandTraining.of(site.zone);
        if (training == null || Trainings.isTraining(p)) return;
        boolean paid = NenCapabilityProvider.get(p).getTrainingDay(training.zone.id) == Trainings.today(p);
        StoryChoices.ask(p, training.teacher, training.teacherName, training.rules,
                List.of(new StoryChoices.Option("go", "Empezar", training.marksText()),
                        new StoryChoices.Option("no", "Ahora no", paid ? "Hoy ya has cobrado este entrenamiento" : "")),
                (player, id) -> {
                    if ("go".equals(id)) Trainings.start(player, training);
                }, null);
    }
}
