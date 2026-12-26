package com.myhunterxh.story;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.party.Parties;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Un combate de historia de <b>un</b> jugador: crea a los enemigos, pinta la barra, se gana o se pierde y lo recoge
 * todo al acabar. Cada capítulo hereda de aquí y solo cuenta qué pasa en él; {@link StoryEncounters} lo mueve.
 *
 * <p>Se pierde al morir, desconectarse, cambiar de dimensión, alejarse demasiado o agotar el tiempo. Perder nunca
 * cierra la historia: se puede repetir.</p>
 *
 * <p>Los de su grupo que estén cerca al empezar entran también, como compañía ({@link #takesCompany}): los enemigos aguantan
 * más y van a por cualquiera, y que caiga la compañía no lo pierde.</p>
 */
public abstract class StoryEncounter {

    /** Marca en todo lo que crea el combate: UUID del jugador al que pertenece. */
    static final String OWNER = "StoryOwner";

    /** Cada cuánto se corrige a quién ataca cada enemigo. */
    private static final int AIM_INTERVAL = 10;
    /** Cuánto dura el enfado con quien le acaba de pegar. */
    private static final int GRUDGE_TICKS = 100;

    protected final ServerLevel level;
    protected final BlockPos center;
    private final UUID playerId;
    private final ServerBossEvent bar;
    private final List<WorldNpcEntity> foes = new ArrayList<>();
    private final List<Mob> allies = new ArrayList<>();
    /** Quienes acompañan, sin contar a quien lo empezó. */
    private final Set<UUID> company = new LinkedHashSet<>();
    private int ticks;
    private int awayTicks;
    private boolean over;

    protected StoryEncounter(ServerPlayer p, BlockPos center, String title, BossEvent.BossBarColor color) {
        this.playerId = p.getUUID();
        this.level = p.serverLevel();
        this.center = center;
        this.bar = new ServerBossEvent(Component.literal(title), color, BossEvent.BossBarOverlay.NOTCHED_10);
    }

    // ── Lo que cuenta cada capítulo ─────────────────────────────────────────────

    /** Coloca a los primeros enemigos. */
    protected abstract void begin(ServerPlayer p);

    /** Cada tick, con el jugador vivo y cerca. Aquí se decide cuándo se gana ({@link #win}). */
    protected abstract void tick(ServerPlayer p);

    /** Se ha ganado. El combate ya está recogido. */
    protected abstract void onWin(ServerPlayer p);

    /** Se ha perdido. El combate ya está recogido. No se llama si el jugador se ha desconectado. */
    protected void onLose(ServerPlayer p) {}

    /** Siempre, se gane o se pierda: deshacer lo que se haya tocado del mundo. */
    protected void cleanup() {}

    /** Ha caído un enemigo. */
    protected void onFoeDown(ServerPlayer p, WorldNpcEntity foe) {}

    /** Daño que recibe un enemigo, ya con todas las demás cuentas hechas. */
    protected float damageToFoe(WorldNpcEntity foe, DamageSource source, float amount) { return amount; }

    /** Daño que un enemigo le hace al jugador. */
    protected float damageToPlayer(ServerPlayer p, WorldNpcEntity foe, float amount) { return amount; }

    /** Daño que recibe un aliado. */
    protected float damageToAlly(Mob ally, DamageSource source, float amount) { return amount; }

    /** ¿El guion salva al jugador de un golpe mortal? Si devuelve true, se queda con un hilo de vida. */
    protected boolean savesPlayer(ServerPlayer p) { return false; }

    /** A quién debe atacar este enemigo. Por defecto, a {@code p}: quien lo empezó, o la compañía que le acabe de pegar. */
    protected LivingEntity targetFor(ServerPlayer p, WorldNpcEntity foe) { return p; }

    /** ¿Entra también su grupo? */
    protected boolean takesCompany() { return true; }

    /** ¿También lo gana quien acompaña? Si no, ayuda y ya está. */
    protected boolean shares(ServerPlayer guest) { return false; }

    /** Progreso de la barra, de 0 a 1. Por defecto, la vida que les queda a los enemigos. */
    protected float progress() {
        float health = 0, max = 0;
        for (WorldNpcEntity foe : foes) {
            max += foe.getMaxHealth();
            if (foe.isAlive()) health += foe.getHealth();
        }
        return max <= 0 ? 1.0F : health / max;
    }

    /** Lo que va delante del aviso al perder. */
    protected String prefix() { return "§8[Historia] §c"; }

    /** Hasta dónde se puede alejar del centro, y cuántos segundos tiene para volver. */
    protected double radius() { return NenConfig.COMMON.storyRadius.get(); }
    protected int fleeSeconds() { return NenConfig.COMMON.storyFleeSeconds.get(); }

    /** Duración máxima en segundos. */
    protected int maxSeconds() { return NenConfig.COMMON.storyMaxSeconds.get(); }

    // ── Herramientas para los capítulos ─────────────────────────────────────────

    /** Dice unas líneas y después sigue, salvo que el combate haya terminado mientras tanto. */
    protected final void scene(ServerPlayer p, List<String> lines, Runnable then) {
        for (ServerPlayer guest : company()) StoryDialogue.play(guest, lines);
        StoryDialogue.play(p, lines, pl -> { if (!over) then.run(); });
    }

    /** Quien lo empezó y quienes le acompañan. */
    protected final List<ServerPlayer> everyone(ServerPlayer p) {
        List<ServerPlayer> out = company();
        out.add(0, p);
        return out;
    }

    private List<ServerPlayer> company() {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : company) {
            ServerPlayer guest = level.getServer().getPlayerList().getPlayer(id);
            if (guest != null) out.add(guest);
        }
        return out;
    }

    /** Quieto e intocable mientras se habla; suelto cuando empieza la pelea. */
    protected static void freeze(Mob mob, boolean frozen) {
        mob.setNoAi(frozen);
        mob.setInvulnerable(frozen);
    }

    /** ¿Le ha pegado {@code by} hace poco? Sirve para que un enemigo se gire hacia quien le molesta. */
    protected static boolean provokedBy(LivingEntity foe, LivingEntity by) {
        return foe.getLastHurtByMob() == by && foe.tickCount - foe.getLastHurtByMobTimestamp() < GRUDGE_TICKS;
    }

    protected final int ticks() { return ticks; }

    protected final boolean isOver() { return over; }

    protected final void title(String title) { bar.setName(Component.literal(title)); }

    /** El nombre de la barra, con textos traducibles. */
    protected final void barName(Component name) { bar.setName(name); }

    protected final void color(BossEvent.BossBarColor color) { bar.setColor(color); }

    /** Enemigos en pie. */
    protected final int foesLeft() {
        int n = 0;
        for (WorldNpcEntity foe : foes) if (foe.isAlive()) n++;
        return n;
    }

    /** Todos los de la oleada actual, también los caídos (la barra los necesita para la cuenta). */
    protected final List<WorldNpcEntity> foes() { return foes; }

    /** Empieza a contar otra oleada: la barra se olvida de los ya caídos. */
    protected final void newWave() { foes.removeIf(foe -> !foe.isAlive()); }

    /** Pone un enemigo cerca de {@code wanted}, donde quepa. {@code name} vacío = sin nombre propio. */
    protected final WorldNpcEntity foe(ServerPlayer p, EntityType<WorldNpcEntity> type, BlockPos wanted, String name) {
        WorldNpcEntity foe = place(type, wanted, p.blockPosition(), name);
        if (foe == null) return null;
        foes.add(foe);
        foe.setTarget(targetFor(p, foe));
        return foe;
    }

    /** Reparte varios enemigos alrededor de un punto. */
    protected final void ring(ServerPlayer p, EntityType<WorldNpcEntity> type, BlockPos around, double distance,
                              double startDegrees, int count) {
        for (int i = 0; i < count; i++) {
            foe(p, type, StoryPlaces.around(around, startDegrees + i * 360.0 / count, distance), "");
        }
    }

    /** Pone un aliado o figurante. */
    protected final <T extends Mob> T ally(ServerPlayer p, EntityType<T> type, BlockPos wanted, String name) {
        T ally = place(type, wanted, p.blockPosition(), name);
        if (ally != null) allies.add(ally);
        return ally;
    }

    private <T extends Mob> T place(EntityType<T> type, BlockPos wanted, BlockPos fallback, String name) {
        T mob = type.spawn(level, StoryPlaces.freeSpot(level, type, wanted, fallback), MobSpawnType.EVENT);
        if (mob == null) return null;
        mob.setPersistenceRequired();
        mob.getPersistentData().putString(OWNER, playerId.toString());
        if (!name.isEmpty()) {
            mob.setCustomName(Component.literal(name));
            mob.setCustomNameVisible(true);
        }
        return mob;
    }

    protected final void win(ServerPlayer p) {
        if (over) return;
        List<ServerPlayer> guests = company();
        StoryEncounters.end(this);
        onWin(p);
        for (ServerPlayer guest : guests) {
            if (shares(guest)) onWin(guest);
            else guest.sendSystemMessage(Parties.tr("story.helped", p.getName()));
        }
    }

    protected final void lose(ServerPlayer p, String why) {
        if (over) return;
        for (ServerPlayer guest : company()) {
            StoryDialogue.clear(guest);
            StoryEncounters.rememberLoss(guest);
            guest.sendSystemMessage(Parties.tr("story.lost"));
        }
        StoryEncounters.end(this);
        StoryEncounters.rememberLoss(p);
        StoryDialogue.clear(p);
        if (!why.isEmpty()) p.sendSystemMessage(Component.literal(prefix() + why));
        onLose(p);
    }

    // ── Lo que mueve StoryEncounters ────────────────────────────────────────────

    final UUID playerId() { return playerId; }

    final void start(ServerPlayer p) {
        bar.addPlayer(p);
        if (takesCompany()) for (ServerPlayer guest : Parties.near(p, NenConfig.COMMON.partyStoryReach.get())) {
            if (!StoryEncounters.follow(guest, this)) continue;
            company.add(guest.getUUID());
            bar.addPlayer(guest);
            guest.sendSystemMessage(Parties.tr("story.joined", p.getName()));
        }
        begin(p);
    }

    /** Quien acompaña se va o cae: la pelea sigue sin esa persona. */
    final void leaves(ServerPlayer guest) {
        company.remove(guest.getUUID());
        bar.removePlayer(guest);
        StoryEncounters.unfollow(guest);
        StoryEncounters.rememberLoss(guest); // que no empiece la suya nada más irse
    }

    /** A por quién va: la compañía que le acabe de pegar, o quien lo empezó. */
    final LivingEntity aim(ServerPlayer p, WorldNpcEntity foe) {
        for (ServerPlayer guest : company()) if (guest.isAlive() && provokedBy(foe, guest)) return targetFor(guest, foe);
        return targetFor(p, foe);
    }

    final void update(ServerPlayer p) {
        ticks++;
        if (p.level() != level) {
            lose(p, "Has abandonado el combate.");
            return;
        }
        if (ticks > maxSeconds() * 20) {
            lose(p, "Se ha hecho tarde y se han ido. Puedes volver a intentarlo.");
            return;
        }
        if (tooFar(p)) return;
        double far = radius() + 8;
        for (ServerPlayer guest : company()) {
            if (guest.level() == level && guest.blockPosition().distSqr(center) <= far * far) continue;
            leaves(guest);
            guest.sendSystemMessage(Parties.tr("story.left"));
        }

        for (WorldNpcEntity foe : List.copyOf(foes)) {
            if (foe.isRemoved() && foe.getHealth() > 0) { // no ha muerto: su zona se ha descargado o lo han quitado
                lose(p, "Se han marchado. Puedes volver a intentarlo.");
                return;
            }
            if (!foe.isAlive() && !foe.getPersistentData().getBoolean("StoryDown")) {
                foe.getPersistentData().putBoolean("StoryDown", true);
                onFoeDown(p, foe);
                if (over) return;
            } else if (foe.isAlive() && ticks % AIM_INTERVAL == 0) {
                LivingEntity wanted = aim(p, foe);
                if (wanted != null && foe.getTarget() != wanted) foe.setTarget(wanted);
            }
        }
        tick(p);
        if (!over) bar.setProgress(Mth.clamp(progress(), 0.0F, 1.0F));
    }

    /** Avisa al alejarse y da unos segundos para volver. True si ya ha perdido. */
    private boolean tooFar(ServerPlayer p) {
        double radius = radius();
        if (p.blockPosition().distSqr(center) <= radius * radius) {
            awayTicks = 0;
            return false;
        }
        if (awayTicks++ == 0) {
            p.displayClientMessage(Component.literal("§c¡Vuelve o perderás el combate!"), true);
        }
        if (awayTicks <= fleeSeconds() * 20) return false;
        lose(p, "Te has alejado demasiado. Puedes volver a intentarlo.");
        return true;
    }

    /** Recoge a todos y quita la barra. No decide si se gana o se pierde. */
    final void tearDown() {
        if (over) return;
        over = true;
        bar.removeAllPlayers();
        for (ServerPlayer guest : company()) StoryEncounters.unfollow(guest);
        for (WorldNpcEntity foe : foes) if (foe.isAlive()) foe.discard();
        for (Mob ally : allies) if (ally.isAlive()) ally.discard();
        cleanup();
    }

    /** Pasa un golpe por las reglas del capítulo. {@code victim} es de este combate o es su jugador. */
    final float filterDamage(LivingEntity victim, DamageSource source, float amount) {
        if (victim instanceof ServerPlayer p) {
            return source.getEntity() instanceof WorldNpcEntity foe && foes.contains(foe)
                    ? damageToPlayer(p, foe, amount) : amount;
        }
        if (victim instanceof WorldNpcEntity foe && foes.contains(foe)) {
            return (float) (damageToFoe(foe, source, amount) / (1 + company.size() * NenConfig.COMMON.partyStoryTough.get()));
        }
        return victim instanceof Mob ally && allies.contains(ally) ? damageToAlly(ally, source, amount) : amount;
    }
}
