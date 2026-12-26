package com.myhunterxh.boss.fight;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.in.Prick;
import com.myhunterxh.nen.technique.GyoHandler;
import com.myhunterxh.network.BossCuePacket;
import com.myhunterxh.particle.GlowParticleOptions;
import com.myhunterxh.particle.SparkParticleOptions;
import com.myhunterxh.particle.WaveParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * La cabeza de un jefe durante su combate. Decide a qué distancia ponerse y qué ataque hacer, y lleva el ritmo de cada uno:
 * aviso, golpe, abertura. No usa las metas de Minecraft, que solo saben perseguir y pegar.
 */
public final class BossBrain {

    public enum State { INTRO, IDLE, WINDUP, ACTIVE, RECOVER, STAGGER, SHIFT }

    /** Marca de lo que crea un jefe: marionetas y copias. Ni dan premio ni se quedan al acabar. */
    public static final String MINION = "myhunterxh_boss_minion";

    /** Los golpes fuertes no se paran con un escudo. */
    public static final ResourceKey<DamageType> HEAVY =
            ResourceKey.create(Registries.DAMAGE_TYPE, MyHunterXH.id("boss_heavy"));

    /** Colores de los avisos: golpe, zona que se queda, cura del jefe, zona falsa. */
    public static final int DANGER = 0xFF4A2A, POISON = 0xC05CFF, HEAL = 0x4CE07A, FAKE = 0x9AA0AA;

    private static final int INTRO = 45, SHIFT = 40, NEVER = -100_000;
    /** Ticks de más que se da a lo pendiente después de un choque. */
    private static final int RESUME = 14;

    private record Later(int at, Runnable action) {}

    /** Zona que se queda haciendo daño a quien la pisa. */
    private record Hazard(CueArea area, int until, double mult, boolean veiled) {}

    /** Un aviso que el jugador tiene pintado en el suelo. */
    private record Shown(CueArea area, int until, int color, boolean steady) {}

    /** Zona marcada que un jugador ve como peligrosa, desde que aparece hasta que cae. */
    public record Threat(CueArea area, int since, int until) {}

    public final ServerLevel level;
    public final NenMentor boss;
    public final BossKit kit;
    public final BossMode mode;
    public final ArenaPlan arena;
    private final String id;
    private ServerPlayer player;

    private State state = State.INTRO;
    private int time;
    private int age;
    private int phase = 1;
    private Move move;
    private Move last;
    private int staggerFor;
    private int repath;
    private int strafe = 1;
    private float aim;
    private double rage = 1.0;
    private double haste = 1.0;
    /** Lo deprisa que va en este combate, aparte de lo que diga su kit. */
    private double tempo = 1.0;
    /** Trabado en un choque, y ticks que le quedan sin sostener bien su aura. */
    private boolean locked;
    private int hushed;
    private double damageTaken;
    private int landed;

    private final Map<Move, Integer> readyAt = new HashMap<>();
    private final List<CueArea> marks = new ArrayList<>();
    private final List<Later> later = new ArrayList<>();
    private final List<Hazard> hazards = new ArrayList<>();
    private int veiledHits;
    /** Al soltar lo que iba a esconder, el jugador ya no tenía con qué mirar: esta vez va a la vista. */
    private boolean bare;
    private final List<Entity> spawned = new ArrayList<>();
    private final List<Shown> shown = new ArrayList<>();
    private final List<Threat> threats = new ArrayList<>();
    /** Las que ha escondido con In y el jugador aún no ha visto. */
    private final List<Threat> veiled = new ArrayList<>();

    public BossBrain(String id, NenMentor boss, ServerPlayer player, BossKit kit, BossMode mode, ArenaPlan arena) {
        this.id = id;
        this.level = (ServerLevel) boss.level();
        this.boss = boss;
        this.player = player;
        this.kit = kit;
        this.mode = mode;
        this.arena = arena;
        guard(false);
        say("start");
    }

    // ── El turno ──────────────────────────────────────────────────────────────

    public void tick(ServerPlayer player) {
        this.player = player;
        if (com.myhunterxh.fusion.Stillness.holds(boss)) return; // para él no pasa el tiempo
        if (locked) {
            face(yawToPlayer());
            return;
        }
        if (hushed > 0 && --hushed == 0) guard(state == State.STAGGER);
        age++;
        runLater();
        tickHazards();
        spawned.removeIf(Entity::isRemoved);
        threats.removeIf(t -> t.until < age);
        shown.removeIf(s -> s.until <= age);
        unveil();
        if (!arena.contains(player.position())) {
            // Un teletransporte lo ha sacado: dentro otra vez, que fuera solo hay vacío.
            Vec3 in = free(player.position());
            player.teleportTo(in.x, in.y, in.z);
            player.resetFallDistance();
        }
        if (!arena.contains(boss.position())) boss.teleportTo(arena.center().x, arena.floor(), arena.center().z);
        checkPhase();
        kit.tick(this);
        time++;
        switch (state) {
            case INTRO -> {
                face(yawToPlayer());
                if (time >= INTRO) enter(State.IDLE);
            }
            case IDLE -> {
                roam();
                if (time >= thinkTicks()) {
                    Move next = choose();
                    if (next != null) begin(next);
                }
            }
            case WINDUP -> {
                face(aim);
                move.during.accept(this);
                if (state == State.WINDUP && time >= ticks(move.windup)) strike();
            }
            case ACTIVE -> {
                if (!move.active.run(this, time) && state == State.ACTIVE) recover();
            }
            case RECOVER -> {
                if (time >= recoverTicks(move)) enter(State.IDLE);
            }
            case STAGGER -> {
                if (time % 8 == 0) level.sendParticles(new SparkParticleOptions(0xFFFFFF, 0.4F),
                        boss.getX(), boss.getY() + boss.getBbHeight() + 0.2, boss.getZ(), 4, 0.3, 0.1, 0.3, 0.02);
                if (time >= staggerFor) {
                    boss.triggerAnim("neutral");
                    enter(State.IDLE);
                }
            }
            case SHIFT -> {
                if (time >= SHIFT) enter(State.IDLE);
            }
        }
    }

    private void enter(State next) {
        state = next;
        time = 0;
        if (next != State.IDLE) boss.getNavigation().stop();
        guard(next == State.STAGGER);
    }

    /** Cuánto para su aura: al terminar un ataque se abre, y aturdido se queda casi sin ella. */
    private void guard(boolean broken) {
        NenConfig cfg = NenConfig.COMMON;
        double guard = broken ? cfg.bossStaggerGuard.get()
                : state == State.RECOVER || hushed > 0 ? cfg.bossOpenGuard.get()
                : state == State.SHIFT || state == State.INTRO ? 0.95 : cfg.bossGuard.get();
        boss.setAuraGuard((float) guard);
    }

    private void begin(Move next) {
        move = next;
        marks.clear();
        if (distance() < next.back) stepBack(next.back);
        aim = yawToPlayer();
        face(aim);
        enter(State.WINDUP);
        boss.triggerAnim(next.pose.wind);
        next.cue.accept(this);
        level.playSound(null, boss.blockPosition(), ModSounds.vanilla("entity.evoker.prepare_attack"),
                SoundSource.HOSTILE, 0.7F, 1.5F);
    }

    /** Se aparta de un salto para tener sitio. Con un muro detrás, sale por un lado. */
    private void stepBack(double blocks) {
        Vec3 away = flat(boss.position().subtract(player.position()));
        away = away.length() < 0.1 ? forward(boss.getYRot() + 180) : away.normalize();
        Vec3 best = boss.position();
        double far = distance() + 1.0;
        for (int turn : new int[] {0, 45, -45, 90, -90, 135, -135}) {
            Vec3 to = free(feet().add(away.yRot((float) Math.toRadians(turn)).scale(blocks)));
            double d = to.distanceTo(feet());
            if (d > far) {
                far = d;
                best = to;
            }
            if (d > blocks - 1.0) break;
        }
        if (best == boss.position()) return;
        burst(boss.getBoundingBox().getCenter(), 14, 0.35);
        boss.setPos(best);
        sound("entity.goat.long_jump", 0.9F, 1.3F);
    }

    private void strike() {
        readyAt.put(move, age + move.cooldown);
        last = move;
        boss.triggerAnim(move.pose.hit);
        move.strike.accept(this);
        if (state != State.WINDUP) return;
        if (move.active == null) recover();
        else enter(State.ACTIVE);
    }

    private void recover() {
        enter(State.RECOVER);
    }

    private int thinkTicks() {
        int base = NenConfig.COMMON.bossThinkTicks.get();
        return (int) Math.max(4, base * haste * tempo * (mode == BossMode.EMPOWERED ? 0.7 : 1.0) * (phase > 1 ? 0.75 : 1.0));
    }

    /** Ticks de un aviso según el modo, la fase y la configuración. Nunca menos de 7: por debajo no se reacciona. */
    public int ticks(int base) {
        return (int) Math.max(7, Math.round(base * haste * tempo * NenConfig.COMMON.bossWindup.get()
                * (mode == BossMode.EMPOWERED ? 0.85 : 1.0)));
    }

    private int recoverTicks(Move m) {
        return Math.max(6, (int) Math.round(m.recover * (mode == BossMode.EMPOWERED ? 0.8 : 1.0)));
    }

    /** El siguiente ataque: entre los que tocan por fase y distancia, sin repetir el último si hay otro. */
    private Move choose() {
        double d = distance();
        List<Move> can = usable(m -> d >= m.min && d <= m.max);
        if (can.isEmpty() && time > 60) can = usable(m -> true);
        if (can.size() > 1) can.remove(last);
        if (can.isEmpty()) return null;
        int total = 0;
        for (Move m : can) total += m.weight;
        int pick = random().nextInt(total);
        for (Move m : can) {
            pick -= m.weight;
            if (pick < 0) return m;
        }
        return can.getLast();
    }

    private List<Move> usable(java.util.function.Predicate<Move> also) {
        List<Move> out = new ArrayList<>();
        for (Move m : kit.moves()) {
            if (phase >= m.phase && age >= readyAt.getOrDefault(m, NEVER) && also.test(m) && m.when.test(this)) out.add(m);
        }
        return out;
    }

    /** Entre ataques guarda su distancia y da vueltas, en vez de correr siempre de frente. */
    private void roam() {
        boss.getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (repath-- > 0) return;
        repath = 8;
        Vec3 away = flat(boss.position().subtract(player.position()));
        double d = away.length();
        Vec3 dir = d < 0.1 ? forward(boss.getYRot()) : away.scale(1.0 / d);
        Vec3 goal;
        if (d > kit.far) {
            goal = player.position();
        } else if (d < kit.near) {
            goal = boss.position().add(dir.scale(5.0));
        } else {
            if (random().nextInt(5) == 0) strafe = -strafe;
            goal = player.position().add(dir.yRot(strafe * 0.7F).scale(d));
        }
        goal = arena.clamp(goal, 2.0);
        boss.getNavigation().moveTo(goal.x, arena.floor(), goal.z, 1.0);
    }

    private void checkPhase() {
        float[] at = kit.phases();
        if (phase > at.length || boss.getHealth() / boss.getMaxHealth() > at[phase - 1]) return;
        phase++;
        cancelMove();
        enter(State.SHIFT);
        boss.triggerAnim(Move.Pose.GATHER.hit);
        wave(boss.position(), 6.0F);
        burst(boss.getBoundingBox().getCenter(), 40, 0.8);
        sound("entity.warden.roar", 0.8F, 1.3F);
        if (distance() < 5.0) push(1.3, 0.35);
        say("phase" + phase);
        kit.onPhase(this, phase);
    }

    // ── Lo que le hace quien va fundido ───────────────────────────────────────

    /** Está en mitad de una ráfaga de golpes: es lo que choca con otra. */
    public boolean isFlurrying() { return state == State.ACTIVE && move != null && move.flurry; }

    /** Trabado en un choque: ni sigue ni acaba lo que estaba haciendo. Al soltarlo, queda abierto. */
    public void lock(boolean on) {
        if (locked == on) return;
        locked = on;
        if (on) {
            boss.setDeltaMovement(Vec3.ZERO);
            PacketDistributor.sendToPlayer(player, BossCuePacket.CLEAR); // para lo demás no pasa el tiempo, y en su pantalla sí
            return;
        }
        if (state == State.WINDUP) {
            shown.removeIf(s -> marks.contains(s.area));
            threats.removeIf(t -> marks.contains(t.area));
        }
        if (state != State.STAGGER) recover();
        // Lo que estaba a punto de caer vuelve a avisar, con tiempo para verlo.
        age -= RESUME;
        for (Shown s : shown) {
            int color = s.color == Prick.VEIL && threats.stream().anyMatch(t -> t.area.equals(s.area)) ? Prick.SEEN : s.color;
            PacketDistributor.sendToPlayer(player, new BossCuePacket(s.area, s.until - age, color, s.steady));
        }
    }

    // ── El choque con un Hatsu ────────────────────────────────────────────────

    /** ¿Está soltando algo que se puede chocar? Al final del aviso, o mientras dura si es de los que siguen. */
    public boolean canMeet() {
        if (locked || move == null || move.clash <= 0 || com.myhunterxh.fusion.Stillness.holds(boss)) return false;
        return state == State.WINDUP ? ticks(move.windup) - time <= NenConfig.COMMON.clashWindow.get() : state == State.ACTIVE && move.clashesOn;
    }

    /** Se traba: este ataque ya no sale. Devuelve lo que pegaba. */
    public double meet() {
        readyAt.put(move, age + move.cooldown);
        last = move;
        lock(true);
        return move.clash;
    }

    /** Para probar: dentro de {@code ticks}, uno de los que chocan. */
    public void clashSoon(int ticks) {
        List<String> ids = kit.clashes();
        if (!ids.isEmpty()) later(ticks, () -> force(ids.get(random().nextInt(ids.size()))));
    }

    /** Ha ganado el choque: suelta el gesto del ataque. */
    public void letGo() { boss.triggerAnim(move.pose.hit); }

    /** Ya va en serio, y ya va con todo. */
    public boolean isPressing() { return phase > 1 || mode == BossMode.EMPOWERED; }
    public boolean isRelentless() { return phase > 2 || mode == BossMode.EMPOWERED; }

    public int color() { return kit.color; }

    /** Sin sonido no sostiene bien su aura: durante esos ticks se queda como después de fallar. */
    public void hush(int ticks) {
        hushed = Math.max(hushed, ticks);
        guard(state == State.STAGGER);
    }

    // ── Lo que usan los ataques ───────────────────────────────────────────────

    public ServerPlayer player() { return player; }
    public INenCapability playerNen() { return NenCapabilityProvider.get(player); }
    public RandomSource random() { return boss.getRandom(); }
    public State state() { return state; }
    public Move current() { return move; }
    public int phase() { return phase; }
    public int age() { return age; }
    public float aim() { return aim; }
    public int landed() { return landed; }
    public List<Entity> spawned() { return spawned; }
    /** Lo que el jugador ve marcado ahora mismo. */
    public List<Threat> threats() { return threats; }
    public float health() { return boss.getHealth() / boss.getMaxHealth(); }

    public double distance() {
        return flat(player.position().subtract(boss.position())).length();
    }

    /** Los pies del jugador, a la altura del suelo. */
    public Vec3 feet() {
        return ground(player.position());
    }

    /** Los pies del jefe, a la altura del suelo. */
    public Vec3 self() {
        return ground(boss.position());
    }

    public Vec3 ground(Vec3 p) {
        return new Vec3(p.x, arena.floor(), p.z);
    }

    /** Un punto del suelo a como mucho {@code spread} bloques del jugador. */
    public Vec3 around(double spread) {
        double a = random().nextDouble() * Math.PI * 2, r = Math.sqrt(random().nextDouble()) * spread;
        return arena.clamp(feet().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.0);
    }

    public static Vec3 forward(float yaw) {
        return Vec3.directionFromRotation(0.0F, yaw);
    }

    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }

    public float yawToPlayer() {
        return yaw(player.position().subtract(boss.position()));
    }

    public static float yaw(Vec3 dir) {
        return (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    public void face(float yaw) {
        boss.setYRot(yaw);
        boss.setYBodyRot(yaw);
        boss.setYHeadRot(yaw);
    }

    /** Vuelve a apuntar al jugador, girando como mucho {@code limit} grados. */
    public void turn(float limit) {
        aim = aim + Mth.clamp(Mth.wrapDegrees(yawToPlayer() - aim), -limit, limit);
        face(aim);
    }

    /** ¿Lo ve? Un pilar en medio corta rayos y cuerdas. */
    public boolean sees() {
        return boss.hasLineOfSight(player);
    }

    /** ¿Lleva el jugador En o Gyo? Descubre engaños y escondites. */
    public boolean revealed() {
        INenCapability cap = playerNen();
        return cap.isEnActive() || GyoHandler.isActive(cap);
    }

    // ── Lo que esconde con In ─────────────────────────────────────────────────

    /** ¿Tendría el jugador cómo destaparlo? Si no, no se le esconde nada. */
    public boolean canVeil() { return Prick.canAnswer(player); }

    /** Le esconde algo: el jugador nota la punzada. Devuelve en cuántos ticks cae, que no los cambia ni el modo ni la fase. */
    public int prick() {
        bare = !Prick.canAnswer(player);
        if (!bare) Prick.warn(player, boss);
        return Prick.delay(player);
    }

    /** Una zona que solo se ve con Gyo o con En, y que cae dentro de {@code delay} ticks. */
    public void veil(CueArea area, int delay, double mult, boolean heavy, Runnable then) {
        cue(area, delay, Prick.VEIL, false);
        later(delay, () -> {
            if (!area.contains(player.position()) || !hit(mult, heavy)) return;
            if (!bare) veiledHits++;
            if (then != null) then.run();
        });
    }

    /** Cuántas veces le ha dado con algo escondido. */
    public int veiledHits() { return veiledHits; }

    /** Lo escondido pasa a verse en cuanto mira, y desde ahí se le puede pedir que lo esquive. */
    private void unveil() {
        veiled.removeIf(t -> t.until < age);
        if (veiled.isEmpty() || !revealed()) return;
        for (Threat t : veiled) threats.add(new Threat(t.area, seenSince(t.area), t.until));
        veiled.clear();
    }

    /** Marca una zona que caerá al acabar el aviso del ataque actual. */
    public void mark(CueArea area) {
        marks.add(area);
        cue(area, ticks(move.windup), DANGER, false);
    }

    /** Marca una zona que caerá dentro de {@code delay} ticks, y entonces hace {@code then} si te pilla dentro. */
    public void blast(CueArea area, int delay, double mult, boolean heavy, Runnable then) {
        int wait = ticks(delay);
        cue(area, wait, DANGER, false);
        later(wait, () -> {
            if (area.contains(player.position()) && hit(mult, heavy) && then != null) then.run();
        });
    }

    /** Desde cuándo se ve una zona. Un charco sigue donde ya estaba marcado: a la vista es la misma, no una nueva. */
    private int seenSince(CueArea area) {
        for (Threat t : threats) if (t.area.equals(area)) return t.since;
        return age;
    }

    /**
     * Avisa de una zona. Lo escondido que ya ha visto lo sigue viendo, aunque se le apague el Gyo: si no, la nube que deja el polen caía
     * encima de quien acababa de mirar, sin avisar.
     */
    public void cue(CueArea area, int ticks, int color, boolean steady) {
        if (color == Prick.VEIL) {
            if (bare) color = steady ? POISON : DANGER;
            else if (revealed() || threats.stream().anyMatch(t -> t.area.equals(area))) color = Prick.SEEN;
        }
        if (color == DANGER || color == POISON || color == Prick.SEEN) threats.add(new Threat(area, seenSince(area), age + ticks));
        else if (color == Prick.VEIL) veiled.add(new Threat(area, age, age + ticks));
        shown.add(new Shown(area, age + ticks, color, steady));
        PacketDistributor.sendToPlayer(player, new BossCuePacket(area, ticks, color, steady));
    }

    public boolean inMarks() {
        for (CueArea a : marks) if (a.contains(player.position())) return true;
        return false;
    }

    public List<CueArea> marks() { return marks; }

    /** Golpea si el jugador está en una zona marcada. */
    public boolean hitMarks(double mult, boolean heavy) {
        return inMarks() && hit(mult, heavy);
    }

    public boolean hit(double mult, boolean heavy) {
        DamageSource source = heavy
                ? new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(HEAVY), boss)
                : boss.damageSources().mobAttack(boss);
        boolean ok = player.hurt(source, damage(mult));
        if (ok) landed++;
        return ok;
    }

    /** Daño base de un golpe suyo, antes de posturas y defensas. */
    public float damage(double mult) {
        return (float) (boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * mult * rage);
    }

    /** Aparta al jugador del jefe. */
    public void push(double strength, double up) {
        Vec3 d = flat(player.position().subtract(boss.position()));
        shove(d.lengthSqr() < 1.0E-4 ? forward(boss.getYRot()) : d.normalize(), strength, up);
    }

    public void shove(Vec3 dir, double strength, double up) {
        player.setDeltaMovement(dir.x * strength, up, dir.z * strength);
        player.hurtMarked = true;
    }

    public void later(int ticks, Runnable action) {
        later.add(new Later(age + ticks, action));
    }

    private void runLater() {
        if (later.isEmpty()) return;
        for (Later l : List.copyOf(later)) {
            if (l.at <= age && later.remove(l)) l.action.run();
        }
    }

    /** Deja una zona que hace daño cada medio segundo a quien la pisa. */
    public void hazard(CueArea area, int ticks, double mult) { hazard(area, ticks, mult, POISON); }

    public void hazard(CueArea area, int ticks, double mult, int color) {
        hazards.add(new Hazard(area, age + ticks, mult, color == Prick.VEIL && !bare));
        cue(area, ticks, color, true);
    }

    private void tickHazards() {
        hazards.removeIf(h -> age >= h.until);
        if (hazards.isEmpty() || age % 10 != 0) return;
        for (Hazard h : hazards) {
            if (h.area.contains(player.position())) {
                if (hit(h.mult, false) && h.veiled) veiledHits++;
                return;
            }
        }
    }

    /** Lo deja abierto: su aura se rompe y todo le entra más. */
    public void stagger(int ticks) {
        cancelMove();
        staggerFor = ticks;
        enter(State.STAGGER);
        boss.triggerAnim("stagger");
        sound("block.anvil.land", 0.7F, 0.7F);
        burst(boss.getBoundingBox().getCenter(), 24, 0.5);
        player.displayClientMessage(Component.translatable("boss.myhunterxh.stagger", boss.getDisplayName()), true);
    }

    private void cancelMove() {
        later.clear();
        hazards.clear();
        marks.clear();
        shown.clear();
        threats.clear();
        veiled.clear();
        boss.setNoGravity(false);
        PacketDistributor.sendToPlayer(player, BossCuePacket.CLEAR);
    }

    /** Mueve al jefe hacia {@code to}, parando si choca. False si no ha podido avanzar. */
    public boolean dash(Vec3 dir, double blocks) {
        Vec3 next = boss.position().add(flat(dir).normalize().scale(blocks));
        AABB box = boss.getDimensions(boss.getPose()).makeBoundingBox(next).deflate(0.05);
        if (!arena.contains(next) || !level.noCollision(boss, box)) return false;
        boss.setPos(next);
        return true;
    }

    /** Salto con arco: en el tick {@code t} de {@code total} va por esa parte del camino. */
    public void leap(Vec3 from, Vec3 to, int t, int total, double height) {
        double f = Math.min(1.0, (double) t / total);
        Vec3 p = from.lerp(to, f);
        boss.setPos(p.x, p.y + Math.sin(f * Math.PI) * height, p.z);
        boss.fallDistance = 0.0F;
    }

    /** El sitio libre más cercano a {@code want} donde cabe el jefe. */
    public Vec3 free(Vec3 want) {
        Vec3 base = ground(arena.clamp(want, 1.5));
        for (double r = 0; r <= 4; r += 1) {
            for (int i = 0; i < (r == 0 ? 1 : 8); i++) {
                double a = Math.PI / 4 * i;
                Vec3 p = arena.clamp(base.add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.5);
                if (level.noCollision(boss, boss.getDimensions(boss.getPose()).makeBoundingBox(p).deflate(0.05))) return p;
            }
        }
        return self();
    }

    /** Un proyectil suyo, desde el pecho y hacia {@code yaw}. No deja huella en el suelo. */
    public NenProjectile shoot(float yaw, double speed, double mult, String shape, float scale) {
        Vec3 dir = forward(yaw);
        Vec3 from = boss.position().add(0, boss.getBbHeight() * 0.62, 0).add(dir.scale(0.7));
        double drop = player.getBoundingBox().getCenter().y - from.y;
        Vec3 aimed = new Vec3(dir.x, drop / Math.max(3.0, distance()), dir.z).normalize();
        NenProjectile shot = NenProjectile.bossShot(boss, from, aimed.scale(speed), damage(mult), kit.color)
                .setShape(shape).setRenderScale(scale);
        spawned.add(shot);
        return shot;
    }

    /** Añade al combate algo creado por el jefe: desaparece con él. */
    public void own(Entity e) {
        e.getPersistentData().putBoolean(MINION, true);
        spawned.add(e);
    }

    public void rage(double damage, double speed) {
        rage = damage;
        haste = speed;
    }

    // ── Efectos y texto ───────────────────────────────────────────────────────

    public void burst(Vec3 at, int count, double spread) {
        level.sendParticles(new GlowParticleOptions(kit.color, 0.5F), at.x, at.y, at.z, count, spread, spread, spread, 0.05);
    }

    public void sparks(Vec3 at, int count, double spread) {
        level.sendParticles(new SparkParticleOptions(kit.color, 0.45F), at.x, at.y, at.z, count, spread, spread, spread, 0.15);
    }

    public void wave(Vec3 at, float size) {
        level.sendParticles(new WaveParticleOptions(kit.color, size, true), at.x, at.y + 0.1, at.z, 1, 0, 0, 0, 0);
    }

    public void sound(String id, float volume, float pitch) {
        level.playSound(null, boss.blockPosition(), ModSounds.vanilla(id), SoundSource.HOSTILE, volume, pitch);
    }

    public void say(String line) {
        player.sendSystemMessage(Component.translatable("boss.myhunterxh.says", boss.getDisplayName(),
                Component.translatable("boss.myhunterxh.line." + id + "." + line)));
    }

    /** Lo que pone la barra: su nombre y, mientras avisa o ataca, el nombre del ataque. */
    public Component title() {
        boolean busy = move != null && (state == State.WINDUP || state == State.ACTIVE);
        boolean meets = busy && move.clash > 0 && (state == State.WINDUP || move.clashesOn);
        return busy ? Component.translatable(meets ? "boss.myhunterxh.title_clash" : "boss.myhunterxh.title", boss.getDisplayName(),
                Component.translatable("boss.myhunterxh.move." + move.id)) : boss.getDisplayName();
    }

    // ── Golpes que recibe ─────────────────────────────────────────────────────

    /** Va más deprisa (por debajo de 1) o más despacio en todo el combate. */
    public void hurry(double tempo) { this.tempo = tempo; }

    /** Lo que enseña su barra. Hay quien disimula las heridas. */
    public float shownHealth() { return kit.shownHealth(this); }

    /** Lo que le entra de un golpe, con su aguante y sus trucos. */
    public float filterDamage(float amount) {
        return kit.onHurt(this, amount) / boss.toughness();
    }

    /** Vida que ha perdido ya de verdad. */
    public void damaged(float amount) {
        damageTaken += amount;
    }

    /** Parte de su vida que ha perdido desde que empezó el combate. */
    public double damageTaken() {
        return damageTaken / boss.getMaxHealth();
    }

    /** Postura del jugador que el jefe ya se sabe, o NONE. */
    public com.myhunterxh.nen.NenTechnique knows() {
        return kit.knows(this);
    }

    public void decoyHit(Entity decoy) {
        kit.onDecoyHit(this, decoy);
    }

    // ── Acabar y probar ───────────────────────────────────────────────────────

    /** Recoge todo lo que haya creado. */
    public void close() {
        cancelMove();
        for (Entity e : List.copyOf(spawned)) e.discard();
        spawned.clear();
    }

    /** Lanza ya un ataque concreto (pruebas). False si no existe. */
    public boolean force(String moveId) {
        for (Move m : kit.moves()) {
            if (!m.id.equals(moveId)) continue;
            cancelMove();
            phase = Math.max(phase, m.phase);
            begin(m);
            return true;
        }
        return false;
    }
}
