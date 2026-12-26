package com.myhunterxh.island;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.dimension.ArenaProtection;
import com.myhunterxh.dimension.Landing;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.expedition.ExpeditionAccess;
import com.myhunterxh.island.training.Trainings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

/** Reglas de la isla de Pórpora: fronteras, lugares protegidos, vecinos, entrenamientos y dónde se reaparece. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class IslandEvents {

    private IslandEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        Trainings.tick();
        if (event.getServer().getTickCount() % 10 != 0) return;
        ServerLevel island = event.getServer().getLevel(Porpora.DIM);
        if (island == null) return;
        for (ServerPlayer player : List.copyOf(island.players())) IslandAccess.check(player);
        com.myhunterxh.story.palace.PalaceStory.tick(island);
    }

    // ── Bloques ───────────────────────────────────────────────────────────────

    private static boolean forbidden(Entity who, net.minecraft.core.BlockPos pos) {
        return who != null && (who.level().dimension() == Porpora.DIM || com.myhunterxh.dimension.Nameless.isHere(who.level())) && ArenaProtection.isProtected(who.level(), pos)
                && !(who instanceof Player p && p.isCreative());
    }

    @SubscribeEvent
    public static void onBlockBreak(final BlockEvent.BreakEvent event) {
        if (forbidden(event.getPlayer(), event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBlockPlace(final BlockEvent.EntityPlaceEvent event) {
        if (forbidden(event.getEntity(), event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplosion(final ExplosionEvent.Detonate event) {
        // También en las arenas de Greed Island: si no, la explosión suelta el material aunque el bloque no se rompa.
        event.getAffectedBlocks().removeIf(pos -> ArenaProtection.isProtected(event.getLevel(), pos));
    }

    @SubscribeEvent
    public static void onPunch(final PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START
                && event.getEntity() instanceof ServerPlayer p && Trainings.punch(p, event.getPos())) {
            event.setCanceled(true);
        }
    }

    // ── Vecinos ───────────────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onTalk(final PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !IslandFolk.isResident(event.getTarget())) return;
        // Con la otra mano llega un segundo aviso: se da por atendido sin repetir.
        boolean handled = event.getHand() == net.minecraft.world.InteractionHand.OFF_HAND
                || IslandFolk.talk(p, event.getTarget());
        if (handled) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onHurt(final LivingIncomingDamageEvent event) {
        if (IslandFolk.isResident(event.getEntity())) event.setCanceled(true);
    }

    // ── Entrar, morir y salir ─────────────────────────────────────────────────

    /** Quien muere en la isla vuelve al santuario, salvo que tenga una cama en ella. */
    @SubscribeEvent
    public static void onRespawnPosition(final PlayerRespawnPositionEvent event) {
        if (event.isFromEndFight() || !(event.getEntity() instanceof ServerPlayer p) || !Porpora.isInside(p)
                || BossArena.isInFight(p.getUUID())) return;
        ServerLevel island = p.server.getLevel(Porpora.DIM);
        if (island == null || event.getDimensionTransition().newLevel() == island) return;
        ContinentSite beacon = ExpeditionAccess.shelter(p);
        Vec3 at = beacon == null ? Porpora.arrival(IslandSite.SANTUARIO) : ExpeditionAccess.spot(island, beacon);
        Landing.prepare(p, island, at.x, at.z);
        event.setDimensionTransition(new DimensionTransition(island, at, Vec3.ZERO,
                180.0F, 0.0F, DimensionTransition.DO_NOTHING));
    }

    @SubscribeEvent
    public static void onRespawn(final PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) IslandAccess.forget(p);
    }

    @SubscribeEvent
    public static void onChangeDimension(final PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) IslandAccess.forget(p);
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Trainings.cancel(p);
        IslandAccess.forget(p);
    }

    /** Antes de guardar: que no queden rocas ni bolas de un entrenamiento a medias. */
    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) {
        Trainings.cancelAll();
        IslandAccess.forgetAll();
    }
}
