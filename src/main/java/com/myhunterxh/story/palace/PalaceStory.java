package com.myhunterxh.story.palace;

import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.dimension.Landing;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.PalacePlan;
import com.myhunterxh.entity.AbstractNenNpc.Posture;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.expedition.ActFour;
import com.myhunterxh.expedition.ActThree;
import com.myhunterxh.island.IslandFolk;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.InnateBuild;
import com.myhunterxh.nen.innate.InnateState;
import com.myhunterxh.nen.innate.Rebirth;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.prestige.Offering;
import com.myhunterxh.prestige.PrestigeState;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.RivalSheets;
import com.myhunterxh.network.GpsTargetPacket;
import com.myhunterxh.network.RebornPacket;
import com.myhunterxh.network.RivalSheetsPacket;
import com.myhunterxh.phone.Bestiary;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** El arco 4: el latido, los que esperan, la puerta, el Primero y el despertar. */
public final class PalaceStory {

    /** A cuántos bloques se arrodilla un Guardián. */
    public static final double KNEEL = 11.0;
    /** Dentro de la sala, a cuántos bloques del centro empieza la conversación. */
    private static final int THRONE_REACH = 6;

    /** El Primero cuando espera una ofrenda. */
    private static final String HOST = "primero";

    private PalaceStory() {}

    static String scene(String line) { return "§8§o(" + line + ")"; }

    static String first(String line) { return "§f[El Primero] " + line; }

    // ── Escena 1: el latido ───────────────────────────────────────────────────

    /** Al caer Meruem. Después de la quinta vez ya no queda nada que buscar en el Palacio. */
    public static void pulse(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (ActThree.isAwaited(cap)) {
            StoryDialogue.play(p, ActThree.pulse(cap), PalaceStory::guide);
            return;
        }
        if (cap.innate().isReborn()) {
            if (!Offering.isWaiting(cap)) return;
            StoryDialogue.play(p, List.of(
                    scene("El latido otra vez. Ahora sabes de quién es."),
                    "§8[Objetivo] §f" + ActFour.host(cap) + " espera en el §bPalacio§f. Quiere algo que no haya visto: una pieza §e"
                            + PrestigeState.asked(cap.innate()).name() + "§f de una especie nueva para él."), PalaceStory::guide);
            return;
        }
        cap.innate().see(InnateState.SEEN_PULSE);
        NenCapabilityProvider.sync(p);
        StoryDialogue.play(p, List.of(
                scene("El talismán late. No al ritmo de tu corazón: a otro."),
                scene("Tira de ti hacia el centro de la isla. Por primera vez, no te obedece."),
                "§8[Objetivo] §fEl centro de la isla está abierto. Sigue el latido hasta el §bPalacio§f."), PalaceStory::guide);
    }

    private static void guide(ServerPlayer p) {
        IslandSite site = IslandSite.PALACIO;
        PacketDistributor.sendToPlayer(p, new GpsTargetPacket(new BlockPos(site.x, site.floor, site.z), false, site.key()));
        p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5F, 0.7F);
    }

    // ── Escenas 2 a 4: de la avenida al trono ─────────────────────────────────

    /** Dos veces por segundo. */
    public static void tick(ServerLevel island) {
        IslandSite site = IslandSite.PALACIO;
        host(island);
        for (ServerPlayer p : List.copyOf(island.players())) {
            double x = p.getX() - site.x, z = p.getZ() - site.z;
            if (Math.abs(x) > 62 || Math.abs(z) > 62 || !p.isAlive() || p.isSpectator()) continue;
            INenCapability cap = NenCapabilityProvider.get(p);
            boolean guards = kneel(island, p);
            if (!cap.isNenUnlocked() || StoryDialogue.isPlaying(p) || StoryEncounters.isFighting(p)) continue;
            InnateState state = cap.innate();
            boolean inHall = Math.abs(x) <= PalacePlan.HALL_HALF && z <= PalacePlan.HALL_SOUTH && z >= PalacePlan.HALL_NORTH
                    && p.getY() >= site.floor + PalacePlan.HALL_FLOOR - 1;
            if (state.isReborn()) {
                if (!inHall || ActThree.hall(p, cap)) continue;
                if (Offering.isWaiting(cap)) once(p, cap, InnateState.SEEN_RETURN, List.of(
                        scene("Está sentado en el mismo escalón. Esta vez levanta la vista antes de que llegues."),
                        "§f[" + ActFour.host(cap) + "] Dijiste que me traerías algo que no hubiera visto. Enséñamelo."));
                else if (!cap.innate().mustChoose()) once(p, cap, InnateState.SEEN_EMPTY, List.of(
                        scene("La sala está vacía. El escalón todavía está tibio.")));
                continue;
            }
            if (guards) once(p, cap, InnateState.SEEN_GUARDIANS, List.of(
                    scene("Los Guardianes no te atacan. Se apartan y se arrodillan, uno tras otro."),
                    scene("No es por ti. Miran lo que llevas.")));
            if (inHall) once(p, cap, InnateState.SEEN_DOOR, List.of(
                    scene("Usas Gyo por costumbre. No ves un color. No ves nada: solo blanco.")));
            if (inHall && z <= PalacePlan.ARENA_Z + THRONE_REACH && !StoryDialogue.isPlaying(p)
                    && !StoryEncounters.recentlyLost(p)) {
                StoryEncounters.start(p, new PrimeroEncounter(p,
                        new BlockPos(site.x, site.floor + PalacePlan.HALL_FLOOR, site.z + PalacePlan.ARENA_Z)));
            }
        }
    }

    /** Se sienta en su escalón mientras haya alguien a quien espera, y se va cuando no. */
    private static void host(ServerLevel island) {
        List<ServerPlayer> near = island.players().stream().filter(p -> isNear(p, 62) && !p.isSpectator()).toList();
        if (near.isEmpty()) return;
        boolean wanted = near.stream().noneMatch(StoryEncounters::isFighting)
                && near.stream().anyMatch(p -> isAwaited(NenCapabilityProvider.get(p)));
        Vec3 seat = seat();
        List<WorldNpcEntity> here = island.getEntitiesOfClass(WorldNpcEntity.class, AABB.ofSize(seat, 12, 12, 12), n -> IslandFolk.isRole(n, HOST));
        if (!wanted) {
            here.forEach(Entity::discard);
            return;
        }
        if (!here.isEmpty()) return;
        WorldNpcEntity first = ModWorldNpcs.EL_PRIMERO.get().create(island);
        if (first == null) return;
        first.moveTo(seat.x, seat.y, seat.z, 0.0F, 0.0F);
        boolean known = near.stream().map(NenCapabilityProvider::get).filter(PalaceStory::isAwaited).allMatch(cap -> ActFour.host(cap).equals("Iven"));
        IslandFolk.settle(first, HOST, known ? "§fIven" : "§fEl Primero", 0);
        first.setPosture(Posture.SIT);
        island.addFreshEntity(first);
    }

    /** Espera una ofrenda o, en el tercer acto, lo que se traiga de fuera. */
    private static boolean isAwaited(INenCapability cap) { return Offering.isWaiting(cap) || ActThree.isAwaited(cap); }

    /** Donde se sienta: el segundo escalón, no el trono. */
    private static Vec3 seat() {
        IslandSite site = IslandSite.PALACIO;
        return new Vec3(site.x + 0.5, site.floor + PalacePlan.SEAT_Y, site.z + PalacePlan.SEAT_Z + 0.9);
    }

    private static boolean isNear(ServerPlayer p, double reach) {
        return Math.abs(p.getX() - IslandSite.PALACIO.x) <= reach && Math.abs(p.getZ() - IslandSite.PALACIO.z) <= reach;
    }

    /** Está en la isla, delante de él, y no hay ningún combate por medio. */
    public static boolean isBeforeFirst(ServerPlayer p) {
        return Porpora.isInside(p) && !StoryEncounters.isFighting(p)
                && p.serverLevel().getEntitiesOfClass(WorldNpcEntity.class, p.getBoundingBox().inflate(8), n -> IslandFolk.isRole(n, HOST)).size() > 0;
    }

    private static void once(ServerPlayer p, INenCapability cap, int scene, List<String> lines) {
        if (cap.innate().hasSeen(scene)) return;
        cap.innate().see(scene);
        NenCapabilityProvider.sync(p);
        StoryDialogue.play(p, lines);
    }

    /** Los Guardianes se arrodillan ante quien trae el talismán, y se levantan cuando pasa. True si hay alguno cerca. */
    private static boolean kneel(ServerLevel island, ServerPlayer p) {
        boolean any = false;
        for (WorldNpcEntity guard : island.getEntitiesOfClass(WorldNpcEntity.class, p.getBoundingBox().inflate(KNEEL + 6),
                g -> IslandFolk.isRole(g, "guardian"))) {
            boolean down = island.players().stream().anyMatch(q -> !q.isSpectator() && q.distanceTo(guard) < KNEEL
                    && !NenCapabilityProvider.get(q).innate().isReborn());
            guard.setPosture(down ? Posture.KNEEL : Posture.NONE);
            any |= down;
        }
        return any;
    }

    /** La lectura de Gyo, sin que tenga que usarlo: es la primera vez que el hexágono de alguien no cabe. */
    static void read(ServerPlayer p, WorldNpcEntity first) {
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setGyoActiveTicks(Math.max(cap.getGyoActiveTicks(), 200));
        Bestiary.discover(p, first);
        NenCapabilityProvider.sync(p);
        PacketDistributor.sendToPlayer(p, new RivalSheetsPacket(first.getId(), List.of(RivalSheets.read(p, first))));
        p.playNotifySound(SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.5F);
    }

    // ── Escenas 6 y 7: cero ───────────────────────────────────────────────────

    /** El tercer golpe, o la ofrenda. Se guarda todo antes de enseñar nada. */
    public static void fall(ServerPlayer p, String ownHatsu) {
        INenCapability cap = NenCapabilityProvider.get(p);
        int[] hexagon = HunterAttributes.values(cap);
        int level = cap.getHunterLevel(), hatsus = cap.getLearnedHatsu().size(), jenny = cap.getJenny();
        Rebirth.run(p, ownHatsu);
        String kept = cap.innate().dormantHatsu().isEmpty() ? ""
                : cap.getCustomHatsu(cap.innate().dormantHatsu()).name();
        PacketDistributor.sendToPlayer(p, new RebornPacket(hexagon, level, hatsus, jenny, kept, cap.innate().rebirths()));
    }

    // ── El despertar ──────────────────────────────────────────────────────────

    /** El jugador ha elegido su habilidad nata, o ha cerrado la pantalla ({@code build} nulo) para elegir más tarde. */
    public static void chosen(ServerPlayer p, InnateBuild build) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!cap.innate().mustChoose()) return;
        boolean picked = build != null && build.isValid(cap.innate().extraPoints());
        if (picked) {
            cap.innate().setBuild(build);
            NenProgression.recalculate(cap);
            HunterAttributes.apply(p, cap);
            p.setHealth(Math.min(p.getHealth(), p.getMaxHealth()));
            NenCapabilityProvider.sync(p);
        }
        wake(p);
        if (!picked) {
            p.sendSystemMessage(Component.translatable("innate.myhunterxh.later"));
            return;
        }
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY(0.5), p.getZ(), 60, 0.4, 0.8, 0.4, 0.08);
        p.playNotifySound(SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
        p.sendSystemMessage(Component.translatable("innate.myhunterxh.awakened",
                Component.translatable(build.ability().key()), Component.keybind("key.myhunterxh.innate")));
        Mineral mineral = Mineral.of(cap.innate().rebirths());
        if (mineral != null) {
            p.sendSystemMessage(Component.translatable("prestige.myhunterxh.recognised",
                    Component.translatable(mineral.item().getDescriptionId()).withColor(mineral.color), Component.translatable(mineral.key() + ".where")));
        }
        if (cap.innate().rebirths() > 1) {
            StoryDialogue.play(p, ActThree.awakening(cap));
            return;
        }
        StoryDialogue.play(p, List.of(
                "§6[Netero] §fHola. No nos conocemos, creo. Pero esa mirada sí la he visto antes.",
                "§6[Netero] §fNadie va a acordarse de ti. Es lo más parecido a la libertad que conozco.",
                "§8[Objetivo] §fVuelve a subir: hasta tu antiguo nivel aprendes más deprisa. Netero puede presentarte otra vez a tu mentor."));
    }

    /** Despierta en su cama (o en el inicio del mundo), si sigue en el Palacio. */
    private static void wake(ServerPlayer p) {
        if (!Porpora.isInside(p)) return;
        DimensionTransition home = p.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING);
        if (home.newLevel().dimension() == Porpora.DIM) Porpora.leave(p);
        else {
            Landing.prepare(p, home.newLevel(), home.pos().x, home.pos().z);
            p.changeDimension(home);
        }
        p.resetFallDistance();
    }
}
