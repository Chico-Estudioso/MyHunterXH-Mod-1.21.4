package com.myhunterxh.mission;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.island.IslandFoes;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.ReputationStanding;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.StarTrials;
import com.myhunterxh.network.OpenMissionBoardPacket;
import com.myhunterxh.story.underworld.UnderworldEnding;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Lógica del sistema de misiones. Al interactuar con el tablón se abre la GUI
 * (OpenMissionBoardPacket). Los botones de la GUI envían MissionActionPacket al servidor.
 */
public final class Missions {

    /** Lo que se entrega en los contratos de la isla. */
    private static final String ISLAND_CRYSTAL = "myhunterxh:raw_nen_crystal";

    private Missions() {}

    /** Interacción con el tablón: envía el paquete para abrir la GUI en el cliente. */
    public static void interact(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            player.displayClientMessage(
                    Component.translatable("mission.myhunterxh.only_hunters"), false);
            return;
        }
        PacketDistributor.sendToPlayer(player, new OpenMissionBoardPacket());
    }

    /** Maneja las acciones enviadas desde los botones de la GUI, que se queda abierta y se actualiza sola. */
    public static void handleAction(ServerPlayer player, String action) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) return;
        // "accept" = aleatoria (compat); "accept:<tipo>" = el jugador elige el tipo en el tablon.
        if (action.startsWith("accept")) {
            if (!cap.hasMission()) {
                int sep = action.indexOf(':');
                assign(player, cap, sep >= 0 ? action.substring(sep + 1) : "");
            }
            return;
        }
        switch (action) {
            case "submit" -> {
                if (!cap.hasMission()) return;
                if ("entrega".equals(cap.getMissionType())) tryDeliver(player, cap);
                else if ("exploracion".equals(cap.getMissionType())) tryExplore(player, cap);
                else report(player, cap);
            }
            case "cancel" -> { if (cap.hasMission()) cancelMission(player, cap); }
            default -> {}
        }
    }

    /** Nivel de tier del jugador (0 = sin estrella, 1 = 1★, 2+ = 2★+). */
    public static int tier(INenCapability cap) {
        return Math.max(0, cap.getHunterRank().ordinal() - HunterRank.HUNTER.ordinal());
    }

    /** Descripción legible de la misión activa. */
    public static Component describeActive(INenCapability cap) {
        return describe(cap);
    }

    /** Segundos que faltan para que vuelva a salir un encargo de los que se hacen sin pelear; 0 si ya se puede. */
    public static int resting(INenCapability cap, String type) {
        return (cap.getHatsuCooldown("rest_" + type) + 19) / 20;
    }

    /** Si todavía no toca, lo dice y devuelve true. */
    static boolean refuseResting(ServerPlayer player, INenCapability cap, String type) {
        int left = resting(cap, type);
        if (left <= 0) return false;
        player.displayClientMessage(Component.translatable("mission.myhunterxh.resting", com.myhunterxh.card.CardUse.clock(left * 20)), true);
        return true;
    }

    /** XP extra al reunir una estrella: una parte de lo que falta de un rango a otro, para no saltarse ninguno. */
    public static int starBonus(INenCapability cap) {
        HunterRank[] ranks = HunterRank.values();
        int next = Math.min(ranks.length - 1, cap.getHunterRank().ordinal() + 1);
        int gap = ranks[next].getXpThreshold() - ranks[next - 1].getXpThreshold();
        var share = StarTrials.has(cap, ranks[next]) ? NenConfig.COMMON.missionStarBonusTrials : NenConfig.COMMON.missionStarBonus;
        return (int) Math.min(NenConfig.COMMON.missionStarBonusXp.get(), gap * share.get());
    }

    // ---- lógica interna -------------------------------------------------------

    /** Contratos de élite: por reputación, o siempre si le entregaste el Ojo de Aura a la Asociación. */
    public static boolean eliteUnlocked(INenCapability cap) {
        return cap.getReputationAssociation() >= NenConfig.COMMON.missionEliteRepRequirement.get()
                || UnderworldEnding.of(cap) == UnderworldEnding.ASOCIACION;
    }

    /** Lo que pide un encargo: a quién o qué, cuántos, y si da un fragmento de estrella. */
    public record Terms(String target, int required, boolean fragment) {}

    /** Lo que pediría hoy un encargo del tablón. En la isla de Pórpora el objetivo sale al azar. */
    public static Terms terms(INenCapability cap, String type, boolean island, RandomSource rng) {
        NenConfig c = NenConfig.COMMON;
        int t = tier(cap);
        return switch (type) {
            case "caza" -> island ? new Terms(IslandFoes.contractTarget(cap, rng), c.islandContractKills.get(), false)
                    : t >= 2 ? new Terms("cazador_renegado", 3, true)
                    : t == 1 ? new Terms("delincuente_nen", 4, false) : new Terms("maton_callejero", 5, false);
            case "caza_elite" -> island ? new Terms(IslandFoes.contractTarget(cap, rng), c.islandContractKills.get() * 2, true)
                    : cap.getReputationAssociation() >= c.missionEliteRepRequirementHigh.get() ? new Terms("guardia_real", 2, true)
                    : new Terms("mercenario_elite", 3, true);
            case "entrega" -> island ? new Terms(ISLAND_CRYSTAL, c.islandContractCrystals.get(), false)
                    : new Terms("minecraft:iron_ingot", 8 + t * 4, false);
            case "exploracion" -> new Terms("", 1, false);
            default -> null;
        };
    }

    /** Los de caza se pueden compartir con el grupo; los de llevar algo o ir a un sitio son de cada cual. */
    public static boolean isShareable(String type) { return "caza".equals(type) || "caza_elite".equals(type) || "exterminio".equals(type); }

    /** ¿Podría recibir ahora un encargo así? */
    public static boolean canTake(INenCapability cap, String type) {
        return cap.isNenUnlocked() && !cap.hasMission() && (!"caza_elite".equals(type) || eliteUnlocked(cap));
    }

    /** ¿Le daría un fragmento de estrella un encargo así? */
    public static boolean givesFragment(INenCapability cap, String type) { return "caza_elite".equals(type) || tier(cap) >= 2; }

    /** Lo que se cobra al terminar un encargo. */
    public record Pay(int xp, int jenny, int reputation, List<ItemStack> items) {}

    public static Pay pay(INenCapability cap, String type, String target) {
        int t = tier(cap);
        boolean elite = "caza_elite".equals(type);
        NenConfig c = NenConfig.COMMON;
        // Recompensa principal = XP de Cazador. El rol Cazarrecompensas la incrementa en
        // TODOS los contratos (board, ordenador o mafia, via su propio complete()).
        int baseXp = elite ? c.missionEliteXpBase.get() + t * c.missionEliteXpPerTier.get()
                           : c.missionXpBase.get() + t * c.missionXpPerTier.get();
        UnderworldEnding ending = UnderworldEnding.of(cap);
        float xpMult = ending == UnderworldEnding.ASOCIACION ? c.endingAssocXp.get().floatValue() : 1.0F;
        float jennyMult = ending == UnderworldEnding.FAMILIAS ? c.endingFamilyJenny.get().floatValue() : 1.0F;
        // Los contratos aceptados en la isla piden cosas de la isla y pagan mejor.
        if (IslandFoes.isFoe(target) || ISLAND_CRYSTAL.equals(target)) {
            xpMult *= c.islandContractMult.get().floatValue();
            jennyMult *= c.islandContractMult.get().floatValue();
        }
        return new Pay(Math.round(baseXp * xpMult * com.myhunterxh.nen.system.RoleAttributes.contractBonus(cap)),
                Math.round(jennyMult * (elite ? c.missionEliteJennyBase.get() + t * c.missionEliteJennyPerTier.get()
                        : c.missionJennyBase.get() + t * c.missionJennyPerTier.get())),
                elite ? c.missionEliteRepBase.get() + t * c.missionEliteRepPerTier.get()
                        : c.missionRepBase.get() + t * c.missionRepPerTier.get(),
                List.of(new ItemStack(Items.GOLD_INGOT, c.missionGoldBase.get() + t * c.missionGoldPerTier.get()),
                        new ItemStack(t >= 2 ? Items.DIAMOND : Items.IRON_INGOT,
                                c.missionBonusItemsBase.get() + t * c.missionBonusItemsPerTier.get()),
                        new ItemStack(com.myhunterxh.common.registry.ModItems.JENNY.get(),
                                c.missionJennyItemBase.get() + t * c.missionJennyItemPerTier.get())));
    }

    /**
     * Asigna una misión. {@code requested} vacío = aleatoria (compat); en otro caso es el
     * tipo elegido por el jugador en el tablón ("caza"/"entrega"/"exploracion"/"caza_elite").
     */
    private static void assign(ServerPlayer player, INenCapability cap, String requested) {
        RandomSource rng = player.getRandom();
        NenConfig c = NenConfig.COMMON;

        String type = requested == null ? "" : requested;
        if (type.isEmpty()) {
            // Aleatoria: con reputación suficiente, opción de misión de élite.
            if (eliteUnlocked(cap) && rng.nextInt(c.missionEliteChanceOneIn.get()) == 0) {
                type = "caza_elite";
            } else {
                type = switch (rng.nextInt(3)) {
                    case 0 -> "caza";
                    case 1 -> "entrega";
                    default -> "exploracion";
                };
            }
        }

        if ("caza_elite".equals(type)) {
            if (!eliteUnlocked(cap)) {
                player.displayClientMessage(Component.translatable("mission.myhunterxh.elite_rep_required",
                        c.missionEliteRepRequirement.get()), false);
                return;
            }
            assignEliteMission(player, cap);
            return;
        }

        if (refuseResting(player, cap, type)) return;
        Terms terms = terms(cap, type, Porpora.isInside(player), rng);
        if (terms == null) return;
        // La exploración guarda de dónde sales, como "X:Z".
        String target = "exploracion".equals(type) ? (int) player.getX() + ":" + (int) player.getZ() : terms.target();
        int required = terms.required();
        boolean fragment = terms.fragment();

        cap.setMissionType(type);
        cap.setMissionTarget(target);
        cap.setMissionRequired(required);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(fragment);
        NenCapabilityProvider.sync(player);

        player.level().playSound(null, player.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("item.book.page_turn"), SoundSource.PLAYERS, 0.8F, 1.1F);
        player.displayClientMessage(Component.translatable("mission.myhunterxh.accepted", describe(cap)), false);
        com.myhunterxh.story.Tutorial.once(player, "first_mission",
                "§a[Gon] §fCompletar misiones te da XP y reputación. Entrégala en el Puesto al terminar.");
    }

    /**
     * Misión de élite disponible solo con reputación ≥ 100.
     * Caza a los criminales más peligrosos y garantiza un fragmento de estrella.
     */
    private static void assignEliteMission(ServerPlayer player, INenCapability cap) {
        Terms terms = terms(cap, "caza_elite", Porpora.isInside(player), player.getRandom());
        String target = terms.target();
        int required = terms.required();
        cap.setMissionType("caza_elite");
        cap.setMissionTarget(target);
        cap.setMissionRequired(required);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(true);
        NenCapabilityProvider.sync(player);
        player.level().playSound(null, player.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("item.book.page_turn"), SoundSource.PLAYERS, 0.8F, 1.3F);
        player.displayClientMessage(Component.translatable("mission.myhunterxh.elite_assigned",
                required, Component.translatable("entity.myhunterxh." + target)), false);
    }

    private static void report(ServerPlayer player, INenCapability cap) {
        player.displayClientMessage(Component.translatable("mission.myhunterxh.in_progress",
                describe(cap), cap.getMissionProgress(), cap.getMissionRequired()), false);
    }

    private static void tryDeliver(ServerPlayer player, INenCapability cap) {
        int needed = cap.getMissionRequired();
        int have = player.getInventory().countItem(itemFromId(cap.getMissionTarget()));
        if (have < needed) {
            player.displayClientMessage(Component.translatable(
                    "mission.myhunterxh.deliver_missing", have, needed), false);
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
                    player.displayClientMessage(Component.translatable(
                            "mission.myhunterxh.explore_too_close"), false);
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
        player.displayClientMessage(Component.translatable("mission.myhunterxh.cancelled"), false);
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
                player.displayClientMessage(Component.translatable("mission.myhunterxh.mafia_progress",
                        cap.getMissionProgress(), cap.getMissionRequired()), true);
            }
            return;
        }
        String mt = cap.getMissionType();
        if (!"caza".equals(mt) && !"caza_elite".equals(mt) && !"exterminio".equals(mt)) return;
        if (!entityName.equals(cap.getMissionTarget())) return;
        cap.setMissionProgress(cap.getMissionProgress() + 1);
        if (cap.getMissionProgress() >= cap.getMissionRequired()) {
            complete(player, cap);
        } else {
            NenCapabilityProvider.sync(player);
            String key = "exterminio".equals(mt) ? "mission.myhunterxh.exterminate_progress"
                    : "mission.myhunterxh.hunt_progress";
            player.displayClientMessage(Component.translatable(key,
                    cap.getMissionProgress(), cap.getMissionRequired()), true);
        }
    }

    private static void complete(ServerPlayer player, INenCapability cap) {
        NenConfig c = NenConfig.COMMON;
        int oldRep = cap.getReputationAssociation();
        Pay pay = pay(cap, cap.getMissionType(), cap.getMissionTarget());
        cap.addHunterXP(pay.xp());
        cap.addReputationAssociation(pay.reputation());
        cap.addJenny(pay.jenny());
        cap.addMissionsCompleted(1);
        if ("entrega".equals(cap.getMissionType()) || "exploracion".equals(cap.getMissionType())) {
            cap.setHatsuCooldown("rest_" + cap.getMissionType(), c.missionRestSeconds.get() * 20);
        }
        for (ItemStack stack : pay.items()) giveItem(player, stack);

        if (cap.isMissionGivesFragment()) {
            cap.addStarFragments(1);
            int perStar = c.missionFragmentsPerStar.get();
            if (cap.getStarFragments() >= perStar) {
                cap.setStarFragments(cap.getStarFragments() - perStar);
                cap.addHunterXP(starBonus(cap));
                player.displayClientMessage(Component.translatable("mission.myhunterxh.star_earned"), false);
            } else {
                player.displayClientMessage(Component.translatable("mission.myhunterxh.fragment",
                        cap.getStarFragments(), perStar), false);
            }
        }

        cap.setMissionType("");
        cap.setMissionTarget("");
        cap.setMissionRequired(0);
        cap.setMissionProgress(0);
        cap.setMissionGivesFragment(false);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(player);
        ReputationStanding.announceIfChanged(player, oldRep, cap.getReputationAssociation());
        UnderworldStory.onJobDone(player, cap);
        player.level().playSound(null, player.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.6F, 1.2F);
        player.displayClientMessage(Component.translatable("mission.myhunterxh.completed"), false);
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static net.minecraft.world.item.Item itemFromId(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                net.minecraft.resources.ResourceLocation.parse(id));
    }

    private static Component describe(INenCapability cap) {
        int req = cap.getMissionRequired();
        return switch (cap.getMissionType()) {
            case "caza"      -> Component.translatable("mission.myhunterxh.desc.caza", req, targetName(cap));
            case "caza_elite"-> Component.translatable("mission.myhunterxh.desc.caza_elite", req, targetName(cap));
            case "mafia_caza"-> Component.translatable("mission.myhunterxh.desc.mafia_caza", req, targetName(cap));
            case "exterminio"-> Component.translatable("mission.myhunterxh.desc.exterminio", req, targetName(cap));
            case "entrega"   -> Component.translatable("mission.myhunterxh.desc.entrega", req, targetName(cap));
            case "exploracion" -> Component.translatable("mission.myhunterxh.desc.exploracion");
            default -> Component.translatable("mission.myhunterxh.desc.none");
        };
    }

    /** Nombre traducible del objetivo de la misión (entidad del mod, mob vanilla o item). */
    private static Component targetName(INenCapability cap) {
        String type = cap.getMissionType();
        String target = cap.getMissionTarget();
        if ("entrega".equals(type)) {
            return Component.translatable(itemFromId(target).getDescriptionId());
        }
        if ("exterminio".equals(type)) {
            return Component.translatable("entity.minecraft." + target);
        }
        return Component.translatable("entity.myhunterxh." + target);
    }
}
