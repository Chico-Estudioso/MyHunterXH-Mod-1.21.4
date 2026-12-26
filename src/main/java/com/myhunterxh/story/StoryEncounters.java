package com.myhunterxh.story;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.system.Sparring;
import com.myhunterxh.party.Duels;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Combates de historia en marcha, uno por jugador como mucho. */
public final class StoryEncounters {

    private static final Map<UUID, StoryEncounter> ACTIVE = new HashMap<>();
    /** Quién acompaña a quién: de cada persona, el combate de otra en el que está. */
    private static final Map<UUID, StoryEncounter> FOLLOWS = new HashMap<>();
    /** Momento (hora del mundo) de la última derrota: evita que el combate se repita nada más perder. */
    private static final Map<UUID, Long> LAST_LOSS = new HashMap<>();

    private StoryEncounters() {}

    /** Empieza un combate. False si el jugador ya está en otro. */
    public static boolean start(ServerPlayer p, StoryEncounter encounter) {
        if (isFighting(p) || BossArena.isInFight(p.getUUID())) return false;
        ACTIVE.put(p.getUUID(), encounter);
        encounter.start(p);
        return true;
    }

    public static boolean isFighting(ServerPlayer p) {
        return current(p) != null;
    }

    /** Combate en curso del jugador, suyo o de quien acompaña, o null. */
    public static StoryEncounter current(ServerPlayer p) {
        StoryEncounter own = ACTIVE.get(p.getUUID());
        return own != null ? own : FOLLOWS.get(p.getUUID());
    }

    /** ¿Está acompañando a otra persona? */
    public static boolean isFollowing(ServerPlayer p) { return FOLLOWS.containsKey(p.getUUID()); }

    /** Entra a acompañar. False si está a otra cosa. */
    static boolean follow(ServerPlayer p, StoryEncounter encounter) {
        if (isFighting(p) || BossArena.isInFight(p.getUUID()) || Sparring.isSparring(p) || Duels.isDueling(p)) return false;
        FOLLOWS.put(p.getUUID(), encounter);
        return true;
    }

    static void unfollow(ServerPlayer p) { FOLLOWS.remove(p.getUUID()); }

    /** ¿Ha perdido hace tan poco que aún no toca repetir? */
    public static boolean recentlyLost(ServerPlayer p) {
        Long at = LAST_LOSS.get(p.getUUID());
        return at != null && p.serverLevel().getGameTime() - at < NenConfig.COMMON.storyRetrySeconds.get() * 20L;
    }

    static void rememberLoss(ServerPlayer p) {
        LAST_LOSS.put(p.getUUID(), p.serverLevel().getGameTime());
    }

    static void end(StoryEncounter encounter) {
        ACTIVE.remove(encounter.playerId(), encounter);
        encounter.tearDown();
    }

    static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;
        for (StoryEncounter e : List.copyOf(ACTIVE.values())) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.playerId());
            if (p == null) end(e);
            else if (p.isAlive()) e.update(p);
        }
    }

    /** Se acaba perdiendo, pero quien peleaba no se muere: lo recoge otro sitio. */
    public static void fall(ServerPlayer p) {
        StoryEncounter e = current(p);
        if (e == null) return;
        if (isFollowing(p)) e.leaves(p);
        else e.lose(p, "");
    }

    static void onPlayerDeath(ServerPlayer p) {
        StoryEncounter e = current(p);
        if (e == null) return;
        if (isFollowing(p)) e.leaves(p);
        else e.lose(p, "Has caído. Puedes volver a intentarlo.");
    }

    /** ¿Salva el guion a este jugador de un golpe mortal? */
    static boolean saves(ServerPlayer p) {
        StoryEncounter e = ACTIVE.get(p.getUUID()); // a quien acompaña no lo salva el guion
        return e != null && e.savesPlayer(p);
    }

    /** Daño final según las reglas del combate al que pertenece la víctima. */
    static float filterDamage(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source, float amount) {
        StoryEncounter e = victim instanceof ServerPlayer p ? current(p) : ownerOf(victim);
        return e == null ? amount : e.filterDamage(victim, source, amount);
    }

    private static StoryEncounter ownerOf(Entity entity) {
        String owner = entity.getPersistentData().getString(StoryEncounter.OWNER);
        return owner.isEmpty() || ACTIVE.isEmpty() ? null : ACTIVE.get(UUID.fromString(owner));
    }

    /** ¿Lo ha creado un combate de historia? */
    public static boolean belongsToStory(Entity entity) {
        return entity.getPersistentData().contains(StoryEncounter.OWNER);
    }

    /** Lo termina sin darlo por ganado ni por perdido. */
    public static void forget(ServerPlayer p) {
        StoryEncounter e = current(p);
        if (e != null && isFollowing(p)) e.leaves(p);
        else if (e != null) end(e);
        LAST_LOSS.remove(p.getUUID());
    }

    /** Al cerrar el servidor: que nada de lo colocado se guarde con el mundo. */
    static void endAll() {
        for (StoryEncounter e : List.copyOf(ACTIVE.values())) end(e);
        FOLLOWS.clear();
        LAST_LOSS.clear();
    }
}
