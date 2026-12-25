package com.myhunterxh.expedition;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * La Llamada: las puertas de la Segunda Muralla no se fuerzan, se contesta a quien está al otro lado. La piedra dice una serie de técnicas y
 * hay que devolverla. Si se falla, otra; no cuesta nada más que volver a escuchar.
 */
public final class WallCall {

    /** Técnicas que pide la primera puerta. Cada una de las siguientes, una más. */
    private static final int FIRST = 3;
    /** Ticks que se ve cada técnica, y lo que se espera antes de empezar otra serie. */
    private static final int SHOW = 24, REST = 30;
    /** Más lejos que esto, se deja de llamar. */
    private static final double LEAVE = 30;

    private static final class Call {
        private final Realm realm;
        private final ContinentSite door;
        private Chant chant;
        /** Tick en el que empezó lo de ahora: enseñar o contestar. */
        private int since;
        private int shown;
        private boolean answering;

        private Call(Realm realm) {
            this.realm = realm;
            this.door = Districts.door(realm);
        }
    }

    private static final Map<UUID, Call> CALLS = new HashMap<>();

    private WallCall() {}

    static void forget(ServerPlayer p) { CALLS.remove(p.getUUID()); }

    static void forgetAll() { CALLS.clear(); }

    public static boolean isCalling(ServerPlayer p) { return CALLS.containsKey(p.getUUID()); }

    /** La técnica que está esperando la puerta, o null. Para quien lo mire desde fuera. */
    public static Districts.Answer waitingFor(ServerPlayer p) {
        Call call = CALLS.get(p.getUUID());
        return call == null || !call.answering ? null : call.chant.next();
    }

    /** Pone la mano en la puerta. */
    public static void touch(ServerPlayer p, ContinentSite door) {
        Realm realm = Districts.behind(door);
        if (realm == null || isCalling(p) || StoryDialogue.isPlaying(p) || StoryEncounters.isFighting(p) || BossArena.isInFight(p.getUUID())) return;
        INenCapability cap = NenCapabilityProvider.get(p);
        if (cap.expedition().hasDoor(realm) || cap.expedition().isGuest()) return;
        if (!Districts.canCall(cap, realm)) {
            p.displayClientMessage(Component.translatable(Districts.isActFour(cap) ? "expedition.myhunterxh.door.other" : "expedition.myhunterxh.door.silent"), true);
            return;
        }
        if (!Chant.isKnown(cap)) {
            p.displayClientMessage(Component.translatable("expedition.myhunterxh.door.learn", SkillTree.KEN.getRequiredLevel()), true);
            return;
        }
        ActFour.knock(p, cap, realm, WallCall::begin);
    }

    private static void begin(ServerPlayer p, Realm realm) {
        if (!Districts.canCall(NenCapabilityProvider.get(p), realm) || Districts.door(realm).distance(p.getX(), p.getZ()) > LEAVE) return;
        Call call = new Call(realm);
        CALLS.put(p.getUUID(), call);
        teach(p, call, p.server.getTickCount());
    }

    private static void teach(ServerPlayer p, Call call, int from) {
        call.chant = Chant.of(FIRST + call.realm.order() - Realm.outer()[0].order(), p.getRandom());
        call.since = from;
        call.shown = 0;
        call.answering = false;
        p.displayClientMessage(Component.translatable("expedition.myhunterxh.call.listen"), true);
    }

    static void tick(MinecraftServer server) {
        if (CALLS.isEmpty()) return;
        for (UUID id : List.copyOf(CALLS.keySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null || !p.isAlive() || !Porpora.isInside(p) || CALLS.get(id).door.distance(p.getX(), p.getZ()) > LEAVE) CALLS.remove(id);
            else tick(p, CALLS.get(id), server.getTickCount());
        }
    }

    private static void tick(ServerPlayer p, Call call, int now) {
        INenCapability cap = NenCapabilityProvider.get(p);
        Chant.ease(cap);
        int t = now - call.since;
        if (!call.answering) {
            if (t < 0 || t % SHOW != 0) return;
            if (call.shown < call.chant.size()) {
                call.chant.show(p, call.shown++);
                glow(p, call.door, call.shown);
                return;
            }
            call.answering = true;
            call.since = now;
            call.chant.begin(cap);
            Expedition.flash(p, Component.translatable("expedition.myhunterxh.call.you").withColor(0xFFFFFF), Component.translatable("expedition.myhunterxh.call.same"));
            return;
        }
        Chant.Reply reply = t > NenConfig.COMMON.callSeconds.get() * 20 ? Chant.Reply.WRONG : call.chant.hear(cap);
        switch (reply) {
            case RIGHT -> {
                call.chant.echo(p);
                call.since = now;
                p.displayClientMessage(Component.translatable("expedition.myhunterxh.call.right", call.chant.given(), call.chant.size()), true);
                glow(p, call.door, call.chant.given());
            }
            case WRONG -> {
                p.playNotifySound(ModSounds.vanilla("block.end_portal_frame.fill"), SoundSource.PLAYERS, 1.0F, 0.5F);
                Expedition.flash(p, Component.translatable("expedition.myhunterxh.call.wrong").withColor(0xFF8A7A), Component.translatable("expedition.myhunterxh.call.again"));
                teach(p, call, now + REST);
            }
            case DONE -> {
                call.chant.echo(p);
                forget(p);
                cap.expedition().openDoor(call.realm);
                ActFour.onDoor(p, cap, call.realm);
            }
            default -> { }
        }
    }

    private static void glow(ServerPlayer p, ContinentSite door, int strength) {
        p.serverLevel().sendParticles(p, ParticleTypes.GLOW, true, true, door.x + 0.5, door.floor + 6, door.z + 0.5, 30 * strength, 5, 5, 5, 0.05);
    }
}
