package com.myhunterxh.happening;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nameless.Echoes;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

/** Lo que mueve el mundo: los sucesos, que la gente huya de los golpes y lo que se dice de cada cual. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class HappeningEvents {

    /** Una misma pelea no avisa a los de alrededor más de una vez por segundo. */
    private static final int ALARM_EVERY = 20;
    private static final Map<LivingEntity, Long> ALARMED = new WeakHashMap<>();

    private HappeningEvents() {}

    @SubscribeEvent
    public static void onTick(final ServerTickEvent.Post event) { Happenings.tick(event.getServer()); }

    /** Lo que aguanta quien lleva una caravana se cuenta en golpes, no en vida. Después de todos: es la última palabra. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncoming(final LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof WorldNpcEntity npc) || npc.level().isClientSide() || event.getSource().getEntity() instanceof ServerPlayer || !Happenings.isMerchant(npc)) return;
        event.setAmount(npc.getMaxHealth() / NenConfig.COMMON.happenCaravanBlows.get());
    }

    /** Hay golpes: los que no pelean se apartan. */
    @SubscribeEvent
    public static void onHurt(final LivingDamageEvent.Post event) {
        LivingEntity hurt = event.getEntity();
        if (!(hurt.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof LivingEntity from) || from == hurt) return;
        double reach = NenConfig.COMMON.fleeRadius.get();
        long now = level.getGameTime(), last = ALARMED.getOrDefault(hurt, -1000L);
        if (reach <= 0 || now - last < ALARM_EVERY && now >= last) return;
        ALARMED.put(hurt, now);
        for (WorldNpcEntity npc : level.getEntitiesOfClass(WorldNpcEntity.class, hurt.getBoundingBox().inflate(reach), WorldNpcEntity::isCivilian)) {
            npc.alarm(npc == hurt ? from.position() : hurt.position());
        }
    }

    @SubscribeEvent
    public static void onDeath(final LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        LivingEntity dead = event.getEntity();
        if (dead instanceof MentorEntity boss && boss.isBoss() && !Echoes.isEcho(boss)) Happenings.say(p, Talk.Word.GOOD);
        if (dead instanceof WorldNpcEntity npc && npc.isCivilian() && !StoryEncounters.belongsToStory(npc)) Happenings.say(p, Talk.Word.BAD);
    }

    /** Alguien de un suceso que vuelve del disco: el suyo ya pasó. */
    @SubscribeEvent
    public static void onJoin(final EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.loadedFromDisk() && event.getEntity() instanceof LivingEntity && event.getEntity().getPersistentData().contains(Happening.TAG)) event.setCanceled(true);
    }

    /** A una presa enorme no se la ordeña, ni se la ata, ni se la doma con un hueso. */
    @SubscribeEvent
    public static void onInteract(final PlayerInteractEvent.EntityInteract event) {
        if (Happenings.giantLevel(event.getTarget()) <= 0) return;
        event.setCancellationResult(InteractionResult.PASS);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogin(final PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Happenings.sync(p);
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) { Happenings.clear(); }
}
