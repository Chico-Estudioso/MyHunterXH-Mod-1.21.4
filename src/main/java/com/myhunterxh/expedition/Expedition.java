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
import com.myhunterxh.network.ExpeditionSyncPacket;
import com.myhunterxh.network.GpsTargetPacket;
import com.myhunterxh.network.OpenContinentMapPacket;
import com.myhunterxh.network.PressurePacket;
import com.myhunterxh.story.Speech;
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
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Estar en el Continente: descubrir el mapa, encender faros y sellos, encontrar recuerdos y moverse de un faro a otro. Qué está abierto lo
 * dice {@link Districts}; lo que aprieta, {@link Pressure}; y las guaridas son de {@link BreathEncounter}.
 */
public final class Expedition {

    /** Cada cuántos ticks se mira a cada jugador. */
    public static final int STEP = 10;
    /** A esta distancia de un faro encendido, o del campamento, no hay presión. */
    private static final double CALM = 40;
    /** A qué distancia se enciende un faro y se sostiene un sello. */
    private static final double BEACON_REACH = 12, SEAL_REACH = 5.5;
    /** A qué distancia de un recuerdo se dice que se toque. */
    private static final double TOUCH = 7;
    /** Viajar también se puede desde el puerto y el santuario de la isla, y hacia el puerto. */
    public static final String HARBOUR = "puerto";
    /** Desde donde se viaja con la cuerda de nudos de Beyra. */
    private static final String CORD = "cuerda";

    /** Lo que solo importa mientras se está allí. */
    private static final class Trip {
        private Realm realm;
        private final Pressure pressure = new Pressure();
        private ContinentSite seal;
        private float charge;
    }

    private static final Map<UUID, Trip> TRIPS = new HashMap<>();

    private Expedition() {}

    static void forget(ServerPlayer p) { TRIPS.remove(p.getUUID()); }

    static void forgetAll() { TRIPS.clear(); }

    /** Cuánta lleva encima, de 0 a 1. */
    public static float pressure(ServerPlayer p) {
        Trip trip = TRIPS.get(p.getUUID());
        return trip == null ? 0 : trip.pressure.amount();
    }

    /** La presión se va de golpe. */
    public static void calm(ServerPlayer p) {
        Trip trip = TRIPS.get(p.getUUID());
        if (trip != null) trip.pressure.clear();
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
        if (site != null && isBeacon(site) && !state.hasBeacon(site) && Math.abs(p.getY() - site.floor) < 20
                && site.distance(x, z) <= (site.kind == ContinentSite.Kind.CAMP ? site.kind.reach : BEACON_REACH)) lightBeacon(p, state, site);
        if (site != null) ActFour.visit(p, cap, site);
        Districts.Answer answer = Districts.answer(realm);
        if (answer == null) {
            trip.pressure.clear();
            trip.seal = null;
            return;
        }
        boolean calm = isCalm(state, realm, x, z) || StoryEncounters.isFighting(p), held = trip.pressure.tick(p, cap, realm.order(), answer, calm);
        float seal = Districts.isOuter(realm) ? memory(p, state, realm) : seal(p, cap, trip, site, realm, held);
        PacketDistributor.sendToPlayer(p, new PressurePacket(realm.ordinal(), trip.pressure.amount(), seal, held, calm));
    }

    private static void arrive(ServerPlayer p, INenCapability cap, Realm realm) {
        ExpeditionState state = cap.expedition();
        Districts.Answer answer = Districts.answer(realm);
        Component line = answer == null ? Component.translatable(realm.key() + ".tag")
                : Districts.isFree(state, realm) ? Component.translatable("expedition.myhunterxh.arrive_free").withColor(0x8FE6A0)
                : Component.translatable("expedition.myhunterxh.arrive", answer.label(cap));
        title(p, Component.translatable(realm.key()).withColor(realm.color | 0x303030), line);
        p.playNotifySound(ModSounds.vanilla("ambient.cave"), SoundSource.AMBIENT, 0.8F, 0.7F);
        if (Districts.isOuter(realm) && !state.hasBeacon(Districts.beacon(realm))) Speech.tell(p, Component.translatable("expedition.myhunterxh.how." + realm.id));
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
        Districts.Answer answer = Districts.answer(realm);
        trip.charge = charge(trip.charge, step, answer, cap);
        ServerLevel level = p.serverLevel();
        if (!held) {
            p.displayClientMessage(Component.translatable("expedition.myhunterxh.seal." + (answer.rests(cap) ? "wait" : "hold"), answer.label(cap)), true);
            return trip.charge;
        }
        level.sendParticles(ParticleTypes.GLOW, site.x + 0.5, site.floor + 2.5, site.z + 0.5, 4 + (int) (14 * trip.charge), 0.5, 0.9, 0.5, 0.04);
        level.playSound(null, site.x, site.floor + 2, site.z, ModSounds.vanilla("block.amethyst_block.chime"), SoundSource.BLOCKS, 0.7F, 0.6F + trip.charge);
        if (trip.charge < 1) return trip.charge;
        trip.seal = null;
        lightSeal(p, cap, site);
        return 1;
    }

    /**
     * Cómo queda un sello después de {@code step}: sube con su técnica y baja igual de deprisa sin ella. Mientras el Gyo se recarga se
     * queda como está: dura menos de lo que pide el sello, y si bajara no se encendería nunca.
     */
    public static float charge(float now, float step, Districts.Answer answer, INenCapability cap) {
        return Math.max(0, now + (answer.isHeld(cap) ? step : answer.rests(cap) ? 0 : -step));
    }

    // ── Recuerdos ─────────────────────────────────────────────────────────────

    /** Lo cerca que está del recuerdo más cercano que le falta, de 0 a 1, o -1 si no hay ninguno. Suena más deprisa cuanto más cerca. */
    private static float memory(ServerPlayer p, ExpeditionState state, Realm realm) {
        if (StoryEncounters.isFighting(p)) return -1;
        int reach = NenConfig.COMMON.memoryReach.get();
        ContinentSite near = null;
        double best = reach;
        for (ContinentSite s : Districts.seals(realm)) {
            double d = s.distance(p.getX(), p.getZ());
            if (state.hasSeal(s) || d >= best) continue;
            near = s;
            best = d;
        }
        if (near == null) return -1;
        float close = (float) (1 - best / reach);
        int every = STEP * (1 + Math.round(6 * (1 - close)));
        if (p.server.getTickCount() % every < STEP) p.playNotifySound(ModSounds.vanilla("block.amethyst_block.chime"), SoundSource.AMBIENT, 0.5F + close, 0.6F + close);
        if (best < TOUCH && Math.abs(p.getY() - near.floor) < 6) p.displayClientMessage(Component.translatable("expedition.myhunterxh.memory.touch"), true);
        return close;
    }

    /** Ha tocado un recuerdo. */
    public static void remember(ServerPlayer p, ContinentSite site) {
        INenCapability cap = NenCapabilityProvider.get(p);
        ExpeditionState state = cap.expedition();
        Component who = Component.translatable(site.key()).withColor(0xFFC36B), what = Component.translatable("memory.myhunterxh." + site.id).withColor(0xE8DDC0);
        if (state.hasSeal(site) || !Districts.isReached(state, site.realm)) {
            if (state.hasSeal(site)) p.sendSystemMessage(Component.translatable("expedition.myhunterxh.memory", who, what));
            return;
        }
        state.light(site);
        int have = Districts.sealsLit(state, site.realm), all = Districts.seals(site.realm).size();
        ServerLevel level = p.serverLevel();
        level.playSound(null, site.x, site.floor + 1, site.z, ModSounds.vanilla("block.respawn_anchor.set_spawn"), SoundSource.BLOCKS, 1.4F, 1.4F);
        level.sendParticles(ParticleTypes.WHITE_ASH, site.x + 0.5, site.floor + 2, site.z + 0.5, 120, 1.2, 1.0, 1.2, 0.1);
        level.sendParticles(ParticleTypes.END_ROD, site.x + 0.5, site.floor + 2, site.z + 0.5, 30, 0.3, 1.6, 0.3, 0.03);
        title(p, who, Component.translatable("expedition.myhunterxh.memory.count", have, all));
        p.sendSystemMessage(Component.translatable("expedition.myhunterxh.memory", who, what));
        ActFour.onMemory(p, cap, site.realm, have);
        if (have == Districts.MEMORIES) openLair(p, site.realm);
        if (have == all) {
            int jenny = NenConfig.COMMON.memoryJenny.get();
            cap.addJenny(jenny);
            NenCapabilityProvider.sync(p);
            p.sendSystemMessage(Component.translatable("expedition.myhunterxh.memory.all", Component.translatable(site.realm.key()), jenny));
        }
        ExpeditionSyncPacket.send(p);
    }

    /** La guarida de un distrito acaba de abrirse. */
    private static void openLair(ServerPlayer p, Realm realm) {
        title(p, Component.translatable("site.myhunterxh.guarida_" + realm.id).withColor(0xFFB35C), Component.translatable("expedition.myhunterxh.lair_open"));
        p.sendSystemMessage(Component.translatable(Districts.isOuter(realm) ? "expedition.myhunterxh.lair_open.outer" : "expedition.myhunterxh.lair_open.long", Component.translatable("calamity.myhunterxh." + realm.calamity)));
        guideTo(p, ContinentSite.of(realm, ContinentSite.Kind.LAIR));
    }

    // ── Sellos encendidos y distritos liberados ───────────────────────────────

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
            openLair(p, realm);
        }
        ExpeditionSyncPacket.send(p);
    }

    /** Un distrito liberado: paga, se abre el siguiente y ya valen las cartas. */
    static void freed(ServerPlayer p, INenCapability cap, Realm realm) {
        int xp = cap.addHunterXP(NenConfig.COMMON.districtXp.get() * realm.order()), jenny = NenConfig.COMMON.districtJenny.get() * realm.order();
        cap.addJenny(jenny);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(p);
        ExpeditionSyncPacket.send(p);
        title(p, Component.translatable(realm.key()).withColor(0x8FE6A0), Component.translatable("expedition.myhunterxh.freed"));
        p.playNotifySound(ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 1.0F, 0.9F);
        p.sendSystemMessage(Component.translatable("expedition.myhunterxh.freed.long", Component.translatable(realm.key()), xp, jenny));
        Realm next = Districts.now(cap);
        if (next == null) return;
        MutableComponent name = Component.translatable(next.key());
        if (Districts.isOuter(next)) {
            Speech.tell(p, Component.translatable("expedition.myhunterxh.next_door", name));
            guideTo(p, Districts.door(next));
            return;
        }
        Speech.tell(p, Component.translatable("expedition.myhunterxh.next", name, Districts.answer(next).label(cap)));
        guideTo(p, Districts.beacon(next));
    }

    // ── Faros y cuadernos ─────────────────────────────────────────────────────

    private static boolean isBeacon(ContinentSite site) {
        return site.kind == ContinentSite.Kind.BEACON || site.kind == ContinentSite.Kind.CAMP || site.kind == ContinentSite.Kind.BONFIRE;
    }

    private static void lightBeacon(ServerPlayer p, ExpeditionState state, ContinentSite site) {
        state.light(site);
        ServerLevel level = p.serverLevel();
        level.playSound(null, site.x, site.floor + 3, site.z, ModSounds.vanilla("item.firecharge.use"), SoundSource.BLOCKS, 2.0F, 0.6F);
        level.sendParticles(ParticleTypes.FLAME, site.x + 0.5, site.floor + 4, site.z + 0.5, 60, 0.8, 1.5, 0.8, 0.05);
        title(p, Component.translatable(site.key()).withColor(0xFFC36B), Component.translatable("expedition.myhunterxh.beacon"));
        read(p, site);
        if (site.kind == ContinentSite.Kind.BONFIRE) {
            Speech.tell(p, Component.translatable("expedition.myhunterxh.memory.look", Districts.MEMORIES));
            guideTo(p, Districts.seals(site.realm).stream().filter(s -> !state.hasSeal(s)).findFirst().orElse(null));
        }
        ExpeditionSyncPacket.send(p);
    }

    /** La hoja del cuaderno que hay en un lugar. False si ahí no hay ninguna. */
    static boolean read(ServerPlayer p, ContinentSite site) {
        if (!hasLog(site)) return false;
        if (StoryDialogue.isPlaying(p)) return true;
        p.playNotifySound(ModSounds.vanilla("item.book.page_turn"), SoundSource.PLAYERS, 1.0F, 0.9F);
        Speech.tell(p, Component.translatable(site.kind == ContinentSite.Kind.BONFIRE ? "expedition.myhunterxh.log.beyra" : "expedition.myhunterxh.log", Component.translatable("log.myhunterxh." + site.id).withColor(0xE8DDC0)));
        return true;
    }

    /** Hay una hoja en cada faro, en el campamento, en las hogueras de Beyra y en la guarida de Zobae. */
    public static boolean hasLog(ContinentSite site) {
        return site != null && (isBeacon(site)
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
        if (site != null && state.hasBeacon(site)) return site.id;
        return ActFour.carriesCord(p) && ContinentShape.inWorld(x, z) && ContinentShape.realmAt(x, z).isContinent() ? CORD : "";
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

    /** Pone la brújula hacia un lugar. De un recuerdo sin encontrar solo se sabe la zona, y no de quién es. */
    static void guideTo(ServerPlayer p, ContinentSite site) {
        if (site == null) return;
        boolean lost = site.kind == ContinentSite.Kind.MEMORY && !NenCapabilityProvider.get(p).expedition().hasSeal(site);
        PacketDistributor.sendToPlayer(p, new GpsTargetPacket(new BlockPos(lost ? site.zoneX() : site.x, site.floor, lost ? site.zoneZ() : site.z), false,
                lost ? "expedition.myhunterxh.memory.lost" : site.key()));
    }

    /** Un cartel corto: el siguiente no tarda. */
    static void flash(ServerPlayer p, Component title, Component line) { title(p, title, line, 2, 18, 4); }

    static void title(ServerPlayer p, Component title, Component line) { title(p, title, line, 10, 60, 20); }

    private static void title(ServerPlayer p, Component title, Component line, int in, int stay, int out) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(in, stay, out));
        p.connection.send(new ClientboundSetSubtitleTextPacket(line));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }
}
