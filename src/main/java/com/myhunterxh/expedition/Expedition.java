package com.myhunterxh.expedition;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.network.ExpeditionSyncPacket;
import com.myhunterxh.network.GpsTargetPacket;
import com.myhunterxh.network.OpenContinentMapPacket;
import com.myhunterxh.network.PressurePacket;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Estar en el Continente: descubrir el mapa, encender faros y sellos, aguantar la presión de cada distrito y moverse de un faro a
 * otro. Qué está abierto lo dice {@link Districts}; las guaridas son de {@link BreathEncounter}.
 */
public final class Expedition {

    /** Cada cuántos ticks se mira a cada jugador. */
    public static final int STEP = 10;
    /** A esta distancia de un faro encendido, o del campamento, no hay presión. */
    private static final double CALM = 40;
    /** A qué distancia se enciende un faro y se sostiene un sello. */
    private static final double BEACON_REACH = 12, SEAL_REACH = 5.5;
    /** Viajar también se puede desde el puerto y el santuario de la isla, y hacia el puerto. */
    public static final String HARBOUR = "puerto";

    /** Lo que solo importa mientras se está allí. */
    private static final class Trip {
        private Realm realm;
        private float pressure;
        private ContinentSite seal;
        private float charge;
    }

    private static final Map<UUID, Trip> TRIPS = new HashMap<>();

    private Expedition() {}

    static void forget(ServerPlayer p) { TRIPS.remove(p.getUUID()); }

    static void forgetAll() { TRIPS.clear(); }

    /** La presión se va de golpe. */
    public static void calm(ServerPlayer p) {
        Trip trip = TRIPS.get(p.getUUID());
        if (trip != null) trip.pressure = 0;
    }

    // ── Cada medio segundo ────────────────────────────────────────────────────

    static void tick(ServerPlayer p) {
        double x = p.getX(), z = p.getZ();
        if (!p.isAlive() || p.isSpectator() || BossArena.isInFight(p.getUUID()) || IslandShape.isNear(x, z)
                || Math.hypot(x - IslandShape.CENTER_X, z - IslandShape.CENTER_Z) > ContinentShape.LIMIT) {
            forget(p);
            return;
        }
        INenCapability cap = NenCapabilityProvider.get(p);
        ExpeditionState state = cap.expedition();
        Trip trip = TRIPS.computeIfAbsent(p.getUUID(), id -> new Trip());
        Realm realm = ContinentShape.realmAt(x, z);
        state.explore(x, z, 1);
        if (realm != trip.realm) {
            if (realm.isDistrict()) arrive(p, cap, realm);
            trip.realm = realm;
        }
        ContinentSite site = ContinentSite.near(x, z, 0);
        if (site != null && (site.kind == ContinentSite.Kind.BEACON || site.kind == ContinentSite.Kind.CAMP) && !state.hasBeacon(site)
                && site.distance(x, z) <= (site.kind == ContinentSite.Kind.CAMP ? site.kind.reach : BEACON_REACH)) lightBeacon(p, state, site);
        Districts.Answer answer = Districts.answer(realm);
        if (answer == null) {
            trip.pressure = 0;
            trip.seal = null;
            return;
        }
        boolean held = answer.isHeld(cap), calm = isCalm(state, realm, x, z) || StoryEncounters.isFighting(p);
        float seal = seal(p, cap, trip, site, realm, held);
        press(p, cap, trip, realm, held, calm);
        PacketDistributor.sendToPlayer(p, new PressurePacket(realm.ordinal(), trip.pressure, seal, held, calm));
    }

    private static void arrive(ServerPlayer p, INenCapability cap, Realm realm) {
        ExpeditionState state = cap.expedition();
        Districts.Answer answer = Districts.answer(realm);
        Component line = answer == null ? Component.translatable(realm.key() + ".tag")
                : Districts.isFree(state, realm) ? Component.translatable("expedition.myhunterxh.arrive_free").withColor(0x8FE6A0)
                : Component.translatable("expedition.myhunterxh.arrive", answer.label(cap));
        title(p, Component.translatable(realm.key()).withColor(realm.color | 0x303030), line);
        p.playNotifySound(ModSounds.vanilla("ambient.cave"), SoundSource.AMBIENT, 0.8F, 0.7F);
        if (answer == null || state.hasSeen(ExpeditionState.SEEN_PRESSURE)) return;
        state.see(ExpeditionState.SEEN_PRESSURE);
        StoryDialogue.play(p, List.of(
                "§8§o(Algo te empuja desde todas partes. No es viento. Es aura, y no es de nadie.)",
                "§8[Objetivo] §fCada distrito se aguanta con una técnica. Aquí, §bTen§f. Sin ella, la presión sube hasta hacerte daño.",
                "§8[Objetivo] §fBusca el §6campamento§f y enciende los §btres sellos§f del Umbral. Están en el mapa."));
    }

    private static boolean isCalm(ExpeditionState state, Realm realm, double x, double z) {
        if (Districts.isFree(state, realm)) return true;
        ContinentSite beacon = Districts.beacon(realm);
        return beacon != null && state.hasBeacon(beacon) && beacon.distance(x, z) <= CALM;
    }

    /** Sube sin la técnica del distrito y baja con ella. Llena, duele. */
    private static void press(ServerPlayer p, INenCapability cap, Trip trip, Realm realm, boolean held, boolean calm) {
        NenConfig c = NenConfig.COMMON;
        if (calm || held) {
            trip.pressure = Math.max(0, trip.pressure - STEP / (20.0F * c.pressureRelief.get() * (calm ? 0.4F : 1.0F)));
            return;
        }
        if (p.isCreative()) return;
        float before = trip.pressure;
        trip.pressure = Math.min(1, before + STEP / (20.0F * c.pressureSeconds[realm.order() - 1].get()));
        Component need = Districts.answer(realm).label(cap);
        if (before < 0.6F && trip.pressure >= 0.6F) p.displayClientMessage(Component.translatable("expedition.myhunterxh.pressing", need), true);
        if (trip.pressure > 0.6F && p.tickCount % 40 < STEP) {
            p.playNotifySound(ModSounds.vanilla("entity.warden.heartbeat"), SoundSource.AMBIENT, trip.pressure * 1.4F, 0.6F + trip.pressure * 0.4F);
        }
        if (trip.pressure < 1 || p.tickCount % 20 >= STEP) return;
        p.displayClientMessage(Component.translatable("expedition.myhunterxh.crushed", need), true);
        cap.setCurrentAura(Math.max(0, cap.getCurrentAura() - cap.getMaxAura() * c.pressureAura.get().floatValue()));
        pain(p, p.damageSources().magic(), c.pressureDamage.get().floatValue());
    }

    /** Quita justo esa parte de la vida máxima: del aire y de la presión no te protege la postura que lleves. */
    static void pain(ServerPlayer p, DamageSource source, float share) { p.hurtServer(p.serverLevel(), source, painOf(p, share)); }

    static float painOf(ServerPlayer p, float share) {
        return p.getMaxHealth() * share / Math.max(0.05F, 1.0F - Stances.defense(p, NenCapabilityProvider.get(p)));
    }

    // ── Sellos ────────────────────────────────────────────────────────────────

    /** Lo que lleva encendido el sello que tiene al lado, o -1 si no hay ninguno por encender. */
    private static float seal(ServerPlayer p, INenCapability cap, Trip trip, ContinentSite site, Realm realm, boolean held) {
        ExpeditionState state = cap.expedition();
        if (site == null || site.kind != ContinentSite.Kind.SEAL || site.realm != realm || state.hasSeal(site)
                || site.distance(p.getX(), p.getZ()) > SEAL_REACH || Math.abs(p.getY() - site.floor) > 6) {
            trip.seal = null;
            return -1;
        }
        if (trip.seal != site) {
            trip.seal = site;
            trip.charge = 0;
        }
        float step = STEP / (20.0F * NenConfig.COMMON.sealSeconds[realm.order() - 1].get());
        trip.charge = Math.max(0, trip.charge + (held ? step : -step));
        ServerLevel level = p.serverLevel();
        if (!held) {
            p.displayClientMessage(Component.translatable("expedition.myhunterxh.seal.hold", Districts.answer(realm).label(cap)), true);
            return trip.charge;
        }
        level.sendParticles(ParticleTypes.GLOW, site.x + 0.5, site.floor + 2.5, site.z + 0.5, 4 + (int) (14 * trip.charge), 0.5, 0.9, 0.5, 0.04);
        level.playSound(null, site.x, site.floor + 2, site.z, ModSounds.vanilla("block.amethyst_block.chime"), SoundSource.BLOCKS, 0.7F, 0.6F + trip.charge);
        if (trip.charge < 1) return trip.charge;
        trip.seal = null;
        lightSeal(p, cap, site);
        return 1;
    }

    static void lightSeal(ServerPlayer p, INenCapability cap, ContinentSite site) {
        ExpeditionState state = cap.expedition();
        Realm realm = site.realm;
        state.light(site);
        int lit = Districts.sealsLit(state, realm);
        ServerLevel level = p.serverLevel();
        level.playSound(null, site.x, site.floor + 2, site.z, ModSounds.vanilla("block.beacon.activate"), SoundSource.BLOCKS, 2.0F, 0.9F);
        level.sendParticles(ParticleTypes.END_ROD, site.x + 0.5, site.floor + 3, site.z + 0.5, 90, 0.4, 6.0, 0.4, 0.05);
        if (lit < Districts.SEALS) {
            p.sendSystemMessage(Component.translatable("expedition.myhunterxh.seal.lit", lit, Districts.SEALS, Component.translatable(realm.key())));
            guideTo(p, Districts.seals(realm).stream().filter(s -> !state.hasSeal(s)).findFirst().orElse(null));
        } else if (Districts.isFree(state, realm)) {
            freed(p, cap, realm);
        } else if (!realm.calamity.isEmpty()) {
            title(p, Component.translatable("site.myhunterxh.guarida_" + realm.id).withColor(0xFFB35C),
                    Component.translatable("expedition.myhunterxh.lair_open"));
            p.sendSystemMessage(Component.translatable("expedition.myhunterxh.lair_open.long", Component.translatable("calamity.myhunterxh." + realm.calamity)));
            guideTo(p, ContinentSite.of(realm, ContinentSite.Kind.LAIR));
        }
        ExpeditionSyncPacket.send(p);
    }

    /** Un distrito liberado: paga, se abre el siguiente y ya valen las cartas. */
    static void freed(ServerPlayer p, INenCapability cap, Realm realm) {
        int xp = NenConfig.COMMON.districtXp.get() * realm.order(), jenny = NenConfig.COMMON.districtJenny.get() * realm.order();
        cap.addHunterXP(xp);
        cap.addJenny(jenny);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(p);
        ExpeditionSyncPacket.send(p);
        title(p, Component.translatable(realm.key()).withColor(0x8FE6A0), Component.translatable("expedition.myhunterxh.freed"));
        p.playNotifySound(ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 1.0F, 0.9F);
        p.sendSystemMessage(Component.translatable("expedition.myhunterxh.freed.long", Component.translatable(realm.key()), xp, jenny));
        Realm next = Districts.current(cap.expedition());
        if (next == null) return;
        MutableComponent name = Component.translatable(next.key());
        p.sendSystemMessage(Component.translatable("expedition.myhunterxh.next", name, Districts.answer(next).label(cap)));
        guideTo(p, Districts.beacon(next));
    }

    // ── Faros y cuadernos ─────────────────────────────────────────────────────

    private static void lightBeacon(ServerPlayer p, ExpeditionState state, ContinentSite site) {
        state.light(site);
        ServerLevel level = p.serverLevel();
        level.playSound(null, site.x, site.floor + 3, site.z, ModSounds.vanilla("item.firecharge.use"), SoundSource.BLOCKS, 2.0F, 0.6F);
        level.sendParticles(ParticleTypes.FLAME, site.x + 0.5, site.floor + 4, site.z + 0.5, 60, 0.8, 1.5, 0.8, 0.05);
        title(p, Component.translatable(site.key()).withColor(0xFFC36B), Component.translatable("expedition.myhunterxh.beacon"));
        read(p, site);
        ExpeditionSyncPacket.send(p);
    }

    /** La hoja del cuaderno que hay en un lugar. False si ahí no hay ninguna. */
    static boolean read(ServerPlayer p, ContinentSite site) {
        if (!hasLog(site)) return false;
        if (StoryDialogue.isPlaying(p)) return true;
        p.playNotifySound(ModSounds.vanilla("item.book.page_turn"), SoundSource.PLAYERS, 1.0F, 0.9F);
        p.sendSystemMessage(Component.translatable("expedition.myhunterxh.log", Component.translatable("log.myhunterxh." + site.id).withColor(0xE8DDC0)));
        return true;
    }

    /** Hay una hoja en cada faro, en el campamento y en la guarida de Zobae. */
    public static boolean hasLog(ContinentSite site) {
        return site != null && (site.kind == ContinentSite.Kind.BEACON || site.kind == ContinentSite.Kind.CAMP
                || site.kind == ContinentSite.Kind.LAIR && site.realm == Realm.BLANCO);
    }

    // ── El mapa ───────────────────────────────────────────────────────────────

    /** Desde dónde se puede viajar ahora mismo, o "". */
    private static String here(ServerPlayer p, ExpeditionState state) {
        if (!Porpora.isInside(p)) return "";
        double x = p.getX(), z = p.getZ();
        IslandSite home = IslandSite.near(x, z, 8);
        if (home == IslandSite.PUERTO || home == IslandSite.SANTUARIO) return HARBOUR;
        ContinentSite site = ContinentSite.near(x, z, 4);
        return site != null && state.hasBeacon(site) ? site.id : "";
    }

    public static void openMap(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!Districts.isActThree(cap) && !cap.expedition().isGuest()) {
            p.displayClientMessage(Component.translatable("expedition.myhunterxh.map_blank"), true);
            return;
        }
        ExpeditionSyncPacket.send(p);
        PacketDistributor.sendToPlayer(p, new OpenContinentMapPacket(here(p, cap.expedition())));
    }

    /** Un botón del mapa. Todo se vuelve a comprobar aquí. */
    public static void act(ServerPlayer p, String action) {
        int sep = action.indexOf(':');
        if (sep < 0 || !p.isAlive()) return;
        String what = action.substring(0, sep), id = action.substring(sep + 1);
        ExpeditionState state = NenCapabilityProvider.get(p).expedition();
        ContinentSite site = ContinentSite.byId(id);
        switch (what) {
            case "guide" -> {
                if (!Porpora.isInside(p)) p.displayClientMessage(Component.translatable("expedition.myhunterxh.only_there"), true);
                else guideTo(p, site);
            }
            case "read" -> { if (site != null && (state.hasBeacon(site) || state.hasBreath(site.realm))) read(p, site); }
            case "travel" -> travel(p, state, id, site);
            default -> { }
        }
    }

    private static void travel(ServerPlayer p, ExpeditionState state, String id, ContinentSite site) {
        String here = here(p, state);
        if (here.isEmpty() || here.equals(id)) {
            if (here.isEmpty()) p.displayClientMessage(Component.translatable("expedition.myhunterxh.travel_where"), true);
            return;
        }
        if (BossArena.isInFight(p.getUUID()) || StoryEncounters.isFighting(p)) return;
        boolean home = HARBOUR.equals(id);
        if (!home && (site == null || !state.hasBeacon(site) || ExpeditionAccess.refusal(p, site.x, site.z) != null)) return;
        p.serverLevel().sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1, p.getZ(), 60, 0.4, 0.8, 0.4, 0.4);
        if (home) Porpora.travel(p, IslandSite.PUERTO);
        else ExpeditionAccess.travel(p, site);
        p.playNotifySound(ModSounds.vanilla("entity.enderman.teleport"), SoundSource.PLAYERS, 0.7F, 0.7F);
    }

    static void guideTo(ServerPlayer p, ContinentSite site) {
        if (site != null) PacketDistributor.sendToPlayer(p, new GpsTargetPacket(new BlockPos(site.x, site.floor, site.z), false, site.key()));
    }

    static void title(ServerPlayer p, Component title, Component line) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        p.connection.send(new ClientboundSetSubtitleTextPacket(line));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }
}
