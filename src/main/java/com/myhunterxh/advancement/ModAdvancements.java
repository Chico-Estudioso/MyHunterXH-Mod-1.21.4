package com.myhunterxh.advancement;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerPlayer;

/**
 * Concede los advancements (logros nativos de Minecraft) del mod a partir del estado de la
 * capability de Nen. Todos los logros usan el disparador {@code minecraft:impossible} y se
 * otorgan desde codigo: {@link #evaluate} se llama en cada sincronizacion de la capability
 * (un unico punto de enganche), de modo que cualquier cambio de progresion los reevalua.
 * Cada concesion es idempotente: si el logro ya esta hecho, no hace nada.
 */
public final class ModAdvancements {

    private ModAdvancements() {}

    /** Reevalua todos los hitos del jugador y concede los logros alcanzados. Solo servidor. */
    public static void evaluate(ServerPlayer player, INenCapability cap) {
        if (player.getServer() == null) return;

        if (cap.isCharacterCreated()) grant(player, "root");
        if (cap.getHunterRole() != HunterRole.NONE) grant(player, "role_chosen");
        if (cap.isExamCompleted() || cap.isNenUnlocked()) grant(player, "exam");
        if (cap.isNenUnlocked() && cap.getNenType() != NenType.UNKNOWN) grant(player, "reveal_type");

        int hatsu = cap.getLearnedHatsu().size();
        if (hatsu >= 1) grant(player, "first_hatsu");
        if (hatsu >= 3) grant(player, "hatsu_repertoire");

        int bestMastery = 0;
        for (int uses : cap.getAbilityUsage().values()) {
            bestMastery = Math.max(bestMastery, com.myhunterxh.hatsu.HatsuMastery.level(uses));
        }
        if (bestMastery >= com.myhunterxh.hatsu.HatsuMastery.MAX_LEVEL) grant(player, "hatsu_master");

        HunterRank rank = cap.getHunterRank();
        if (rank.ordinal() >= HunterRank.STAR_1.ordinal()) grant(player, "rank_star");
        if (rank.ordinal() >= HunterRank.STAR_5.ordinal()) grant(player, "rank_elite");

        int floor = cap.getArenaFloor();
        if (floor >= 10) grant(player, "arena_10");
        if (floor >= 50) grant(player, "arena_50");
        if (floor >= 100) grant(player, "arena_100");

        int missions = cap.getMissionsCompleted();
        if (missions >= 10) grant(player, "missions_10");
        if (missions >= 50) grant(player, "missions_50");

        if (cap.isDefeatedMeruem()) grant(player, "defeat_meruem");
    }

    /** Concede el advancement del mod con el id indicado (sin namespace) si aun no esta hecho. */
    public static void grant(ServerPlayer player, String id) {
        if (player.getServer() == null) return;
        ServerAdvancementManager manager = player.getServer().getAdvancements();
        AdvancementHolder advancement = manager.get(MyHunterXH.id(id));
        if (advancement == null) return;
        PlayerAdvancements tracker = player.getAdvancements();
        AdvancementProgress progress = tracker.getOrStartProgress(advancement);
        if (progress.isDone()) return;
        for (String criterion : progress.getRemainingCriteria()) {
            tracker.award(advancement, criterion);
        }
    }
}
