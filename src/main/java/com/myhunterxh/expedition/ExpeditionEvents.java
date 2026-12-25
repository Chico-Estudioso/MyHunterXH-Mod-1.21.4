package com.myhunterxh.expedition;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ContinentBlocks;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.ExpeditionSyncPacket;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingDrownEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

/** Lo que pasa solo en el Continente: el aire, las Puertas y tocar lo que hay construido. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ExpeditionEvents {

    /** Aire que se gasta por tick sin haber comido el fruto: el doble que bajo el agua. */
    private static final int AIR = 2;

    private ExpeditionEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        int now = event.getServer().getTickCount();
        ServerLevel island = event.getServer().getLevel(Porpora.DIM);
        if (island != null && now % 2 == 0 && !island.players().isEmpty()) {
            GateDoors.tick(island);
            WallDoors.tick(island);
            Currents.tick(island, now);
        }
        WallCall.tick(event.getServer());
        if (now % Expedition.STEP != 0) return;
        if (island != null) for (ServerPlayer p : List.copyOf(island.players())) Expedition.tick(p);
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            if (NenCapabilityProvider.get(p).expedition().takeDirty()) ExpeditionSyncPacket.send(p);
        }
    }

    // ── El aire ───────────────────────────────────────────────────────────────

    /** ¿Está donde el aire no le sirve? Igual en el servidor y en su cliente. */
    public static boolean isChoking(Player p) {
        return p.level().dimension() == Porpora.DIM && !p.isCreative() && !p.isSpectator()
                && ContinentShape.inWorld(p.getX(), p.getZ()) && ContinentShape.realmAt(p.getX(), p.getZ()).isContinent()
                && !NenCapabilityProvider.get(p).expedition().canBreathe();
    }

    @SubscribeEvent
    public static void onBreathe(final LivingBreatheEvent event) {
        if (!(event.getEntity() instanceof Player p) || !isChoking(p)) return;
        event.setCanBreathe(false);
        event.setConsumeAirAmount(AIR);
        if (!(p instanceof ServerPlayer sp)) return;
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (cap.expedition().hasSeen(ExpeditionState.SEEN_AIR) || StoryDialogue.isPlaying(sp)) return;
        cap.expedition().see(ExpeditionState.SEEN_AIR);
        StoryDialogue.play(sp, List.of(
                "§8§o(Respiras. No entra nada. Vuelves a intentarlo y es peor.)",
                "§8[Objetivo] §fEste aire no es para ti. Vuelve hacia la isla y cómete el §afruto§f del árbol de la semilla."));
    }

    @SubscribeEvent
    public static void onDrown(final LivingDrownEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && isChoking(p)) {
            // Minecraft golpea cada 20 de aire, y aquí se gasta más deprisa: entre todos los golpes de un segundo suman lo que pide la configuración.
            event.setDamageAmount(Pressure.painOf(p, NenConfig.COMMON.airDamage.get().floatValue() / AIR));
        }
    }

    // ── Tocar lo construido ───────────────────────────────────────────────────

    @SubscribeEvent
    public static void onTouch(final PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().dimension() != Porpora.DIM) return;
        BlockPos pos = event.getPos();
        BlockState state = event.getLevel().getBlockState(pos);
        boolean altar = state.is(ContinentBlocks.CALAMITY_ALTAR.get()), beacon = state.is(ContinentBlocks.EXPEDITION_BEACON.get());
        boolean memory = state.is(ContinentBlocks.MEMORY_PLATE.get()), door = isDoor(state);
        if (!altar && !beacon && !memory && !door && !state.is(Blocks.LECTERN)) return;
        ContinentSite site = ContinentSite.near(pos.getX(), pos.getZ(), 0);
        if (site == null || door && site.kind != ContinentSite.Kind.SEALED_GATE || memory && site.kind != ContinentSite.Kind.MEMORY) return;
        if (event.getEntity() instanceof ServerPlayer p && event.getHand() == InteractionHand.MAIN_HAND) {
            if (altar) challenge(p, site);
            else if (memory) Expedition.remember(p, site);
            else if (door) WallCall.touch(p, site);
            else if (beacon) {
                ActFour.returnCord(p, site);
                Expedition.openMap(p);
            }
            else if (!Expedition.read(p, site)) return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** De lo que están hechas las hojas de una puerta. */
    private static boolean isDoor(BlockState state) {
        return state.is(ContinentBlocks.ALL.get("confin_door").get()) || state.is(ContinentBlocks.ALL.get("confin_rune").get());
    }

    /** Poner la mano en el altar de una guarida. */
    public static void challenge(ServerPlayer p, ContinentSite site) {
        if (site.kind != ContinentSite.Kind.LAIR || StoryEncounters.isFighting(p) || BossArena.isInFight(p.getUUID())) return;
        ExpeditionState state = NenCapabilityProvider.get(p).expedition();
        Component name = Component.translatable("calamity.myhunterxh." + site.realm.calamity);
        if (site.realm.calamity.isEmpty() || !Districts.isReached(state, site.realm)) {
            p.displayClientMessage(Component.translatable("expedition.myhunterxh.altar.far"), true);
        } else if (state.hasBreath(site.realm)) {
            if (!StoryEncounters.recentlyLost(p) && !Offering.wake(p, site)) p.displayClientMessage(Component.translatable("expedition.myhunterxh.altar.done", name), true);
        } else if (!Districts.isLairOpen(state, site.realm)) {
            p.displayClientMessage(Component.translatable(Districts.isOuter(site.realm) ? "expedition.myhunterxh.altar.forgotten" : "expedition.myhunterxh.altar.sealed",
                    Districts.sealsLit(state, site.realm), Districts.needed(site.realm)), true);
        } else if (!StoryEncounters.recentlyLost(p)) {
            StoryEncounters.start(p, new BreathEncounter(p, site, false));
        }
    }

    // ── Irse ──────────────────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Expedition.forget(p);
        WallCall.forget(p);
        Currents.forget(p);
        ActFour.forget(p);
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) {
        Expedition.forgetAll();
        WallCall.forgetAll();
        Currents.forgetAll();
        ActFour.forgetAll();
    }
}
