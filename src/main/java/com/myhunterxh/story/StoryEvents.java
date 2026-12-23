package com.myhunterxh.story;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Engancha la historia al juego: la introducción, los diálogos, los combates de historia y la llegada a los lugares
 * del arco 2.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class StoryEvents {

    private StoryEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        IntroSequence.tick(event.getServer());
        StoryDialogue.tick(event.getServer());
        StoryEncounters.tick(event.getServer());
        if (event.getServer().getTickCount() % 20 == 0) {
            for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) UnderworldStory.checkArrival(p);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(final BlockEvent.BreakEvent event) {
        if (event.getPlayer() != null && IntroSequence.isActive(event.getPlayer().getUUID())) {
            event.setCanceled(true);
        }
    }

    /** El último de la cola: las reglas del capítulo se aplican al daño ya calculado. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(final LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        float amount = StoryEncounters.filterDamage(event.getEntity(), event.getSource(), event.getAmount());
        if (amount != event.getAmount()) event.setAmount(amount);
    }

    /** El primero de la cola: si el guion te salva, no se gasta ninguna otra protección. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLethal(final LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && StoryEncounters.saves(p)) {
            event.setCanceled(true);
            p.setHealth(1.0F);
        }
    }

    /** El último de la cola: aquí ya es seguro que ha muerto. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(final LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) StoryEncounters.onPlayerDeath(p);
    }

    /** Un PNJ de historia, o que vino por una llamada, y que viene del disco es resto de una partida cerrada a medias: no debe volver. */
    @SubscribeEvent
    public static void onEntityJoin(final EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.loadedFromDisk()
                && (StoryEncounters.belongsToStory(event.getEntity())
                || event.getEntity().getPersistentData().getBoolean("PhoneSummon")
                || event.getEntity().getPersistentData().getBoolean("PhoneDuel"))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            StoryEncounters.forget(p);
            StoryDialogue.clear(p);
            StoryChoices.clear(p);
            StoryPlaces.forget(p);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(final ServerStoppingEvent event) {
        IntroSequence.endAll();
        StoryEncounters.endAll();
        StoryDialogue.clearAll();
        StoryChoices.clearAll();
        StoryPlaces.forgetAll();
    }
}
