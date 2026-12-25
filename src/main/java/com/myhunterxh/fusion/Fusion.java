package com.myhunterxh.fusion;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.FusionFxPacket;
import com.myhunterxh.particle.GlowParticleOptions;
import com.myhunterxh.particle.SparkParticleOptions;
import com.myhunterxh.particle.WaveParticleOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Una fusión en marcha: lo que le queda, sus recargas y todo lo que se ha soltado y sigue vivo. Existe solo mientras dura. */
public final class Fusion {

    /** Con qué nombre cuentan sus golpes: no son cuerpo a cuerpo, así que ni gastan el Ko ni llevan la fuerza del arma. */
    public static final String SOURCE = "fusion";

    private record Working(Job job, int since) {}

    public final ServerPlayer p;
    public final INenCapability cap;
    public final Pair pair;
    public final int harmony;
    final PairKit kit;
    final Strikes strikes;
    private final int total;
    private int left, leftBefore, age, finishing = -1;
    private final int[] rest = new int[Pair.SLOTS], restOf = new int[Pair.SLOTS];
    private int held = -1, heldFor;
    private final List<Working> jobs = new ArrayList<>();
    private int untouchable;
    private int leapRest;
    @Nullable private LivingEntity last;
    private boolean changed = true;

    Fusion(ServerPlayer p, Pair pair, int harmony) {
        this.p = p;
        this.cap = NenCapabilityProvider.get(p);
        this.pair = pair;
        this.harmony = harmony;
        this.total = this.left = FusionState.length(harmony);
        this.kit = pair.kit(this);
        this.strikes = new Strikes(this);
    }

    public ServerLevel level() { return p.serverLevel(); }
    public RandomSource random() { return p.getRandom(); }
    public int age() { return age; }
    public int left() { return left; }
    public boolean isFinishing() { return finishing >= 0; }

    // ── El turno ──────────────────────────────────────────────────────────────

    /** False: se ha acabado. */
    boolean tick() {
        age++;
        left--;
        for (int i = 0; i < rest.length; i++) if (rest[i] > 0) rest[i]--;
        if (untouchable > 0) untouchable--;
        if (leapRest > 0) leapRest--;
        if (last != null && (!last.isAlive() || last.distanceTo(p) > 48)) last = null;
        p.resetFallDistance();
        for (Working w : List.copyOf(jobs)) {
            if (!jobs.contains(w) || w.job.tick(age - w.since - 1) || !jobs.remove(w)) continue;
            w.job.close();
        }
        if (held >= 0) {
            Skill skill = pair.skill(held);
            if (kit.hold(held, heldFor++) && heldFor < skill.hold()) changed |= heldFor % 4 == 0;
            else letGo(held);
        }
        strikes.tick();
        kit.tick();
        if (age % 6 == 0) show(new GlowParticleOptions(pair.color, 0.35F), p.position().add(0, p.getBbHeight() * 0.6, 0), 2, 0.35, 0);
        return left > 0;
    }

    /** Se recoge todo lo que siga suelto. */
    void close() {
        strikes.close();
        for (Working w : List.copyOf(jobs)) w.job.close();
        jobs.clear();
        kit.end();
    }

    // ── La barra ──────────────────────────────────────────────────────────────

    void press(int slot) {
        if (slot < 0 || slot >= Pair.SLOTS || held >= 0) return;
        if (strikes.isLocked() || finishing >= 0) return;
        if (!FusionState.opens(slot, harmony)) {
            say("harmony", FusionState.needs(slot));
            return;
        }
        if (rest[slot] > 0) return;
        if (slot != Pair.GRAB && slot != Pair.POWER && isMuffled()) {
            say("muffled");
            return;
        }
        changed = true;
        if (slot == Pair.GRAB) {
            strikes.stop();
            if (strikes.grab()) rest(slot);
            return;
        }
        if (slot == Pair.FINISH) {
            int ticks = kit.finish();
            if (ticks <= 0) return;
            strikes.stop();
            finishing = age;
            leftBefore = left;
            left = ticks;
            sound("entity.ender_dragon.growl", 0.5F, 1.6F);
            wave(p.position().add(0, 1, 0), 4.0F);
            return;
        }
        Skill skill = pair.skill(slot);
        strikes.stop();
        if (skill.hold() > 0) {
            held = slot;
            heldFor = 0;
        } else if (kit.press(slot)) {
            rest(slot);
        }
    }

    /** Le han cortado el remate mientras lo cargaba: la fusión sigue por donde iba y puede volver a intentarlo dentro de un rato. */
    public void cutFinish(double seconds) {
        if (finishing < 0) return;
        left = Math.max(1, leftBefore - (age - finishing));
        finishing = -1;
        rest(Pair.FINISH, seconds);
        say("cut");
    }

    void release(int slot) {
        if (held == slot) letGo(slot);
    }

    private void letGo(int slot) {
        int ticks = heldFor;
        held = -1;
        heldFor = 0;
        kit.release(slot, ticks);
        rest(slot);
    }

    /** ¿Tiene una casilla pulsada? */
    public boolean isHolding() { return held >= 0; }

    /** La casilla empieza a recargarse. */
    public void rest(int slot) { rest(slot, pair.skill(slot).seconds()); }

    public void rest(int slot, double seconds) {
        rest[slot] = restOf[slot] = (int) Math.round(seconds * 20 * NenConfig.COMMON.fusionRest.get());
        changed = true;
    }

    /** Han pasado de golpe esos ticks: a todo le falta menos. */
    public void hurry(int ticks) {
        for (int i = 0; i < rest.length; i++) rest[i] = Math.max(0, rest[i] - ticks);
        changed = true;
    }

    public boolean isResting(int slot) { return rest[slot] > 0; }

    /** Vuelve a mandar la barra: ha cambiado un número o una casilla abierta. */
    public void refresh() { changed = true; }

    void leap() {
        if (strikes.isLocked() || finishing >= 0 && left < 10 || strikes.bounce()) return;
        if (leapRest > 0 || p.onGround()) return;
        kit.leap();
    }

    /** El movimiento de la pareja no se repite hasta dentro de esos ticks. */
    public void restLeap(int ticks) { leapRest = ticks; }

    // ── Cosas que siguen ──────────────────────────────────────────────────────

    public void run(Job job) { jobs.add(new Working(job, age)); }

    /** Lo mismo cada tick, esas veces, contando desde 0. */
    public void repeat(int ticks, IntConsumer each) {
        run(t -> {
            each.accept(t);
            return t + 1 < ticks;
        });
    }

    public void after(int ticks, Runnable action) {
        run(t -> {
            if (t < ticks) return true;
            action.run();
            return false;
        });
    }

    public void stop(Job job) {
        for (Working w : List.copyOf(jobs)) {
            if (w.job == job && jobs.remove(w)) w.job.close();
        }
    }

    // ── A quién ───────────────────────────────────────────────────────────────

    /** Un jefe aguanta: lo que lo para, lo mueve o le deja algo encima le dura una parte. */
    public static boolean isBoss(LivingEntity e) { return Ailment.isBoss(e); }

    /** Ticks que le dura a ese enemigo. */
    public static int lasting(LivingEntity e, int ticks) { return Ailment.lasting(e, ticks); }

    /** El último al que ha dado y sigue cerca, o null. */
    @Nullable
    public LivingEntity last() { return last; }

    @Nullable
    public LivingEntity target(double range) { return Aim.target(p, range); }

    /** A quien mira o, si no mira a nadie, al último al que ha dado o al más cercano por delante. */
    @Nullable
    public LivingEntity someone(double range) {
        LivingEntity seen = target(range);
        if (seen != null) return seen;
        if (last != null && last.distanceTo(p) <= range && p.hasLineOfSight(last)) return last;
        LivingEntity best = null;
        for (LivingEntity e : cone(range, 60)) if (Aim.hostile(e) && (best == null || e.distanceToSqr(p) < best.distanceToSqr(p))) best = e;
        return best;
    }

    /** Los que tiene delante, a esa distancia y a esos grados como mucho del centro. */
    public List<LivingEntity> cone(double range, double half) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        double least = Math.cos(Math.toRadians(half));
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : Aim.near(p, range)) {
            AABB box = e.getBoundingBox();
            double d = Math.sqrt(box.distanceToSqr(eye));
            if (d > range || !p.hasLineOfSight(e)) continue;
            if (d < 1.0 || box.getCenter().subtract(eye).normalize().dot(look) >= least) out.add(e);
        }
        return out;
    }

    public List<LivingEntity> near(Vec3 at, double radius) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : Aim.near(level(), at, radius, p)) if (e.getBoundingBox().distanceToSqr(at) <= radius * radius) out.add(e);
        return out;
    }

    /** Lo más lejos que se puede empezar a caer hacia {@code at} desde {@code from} sin una pared o un techo en medio. */
    public Vec3 clear(Vec3 at, Vec3 from) {
        BlockHitResult hit = level().clip(new ClipContext(at, from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? from : at.lerp(hit.getLocation(), 0.95);
    }

    // ── Pegar ─────────────────────────────────────────────────────────────────

    /** Un golpe suyo, en las mismas unidades que los Hatsus: crece con el aura, la postura y el nivel igual que ellos. */
    public void hurt(LivingEntity e, double base) {
        if (!e.isAlive()) return;
        NenConfig cfg = NenConfig.COMMON;
        float amount = (float) (base * cfg.fusionDamage.get() * cfg.hatsuDamageMultiplier.get()) * HatsuTechnique.auraScale(cap.getMaxAura());
        e.invulnerableTime = 0;
        HatsuTechnique.asHatsu(SOURCE, () -> e.hurtServer(level(), p.damageSources().playerAttack(p), amount));
        last = e;
        kit.struck(e);
    }

    public void hurtAll(Vec3 at, double radius, double base) {
        for (LivingEntity e : near(at, radius)) hurt(e, base);
    }

    /** Le quita justo eso: ya se contó al pegar. */
    public void settle(LivingEntity e, float amount) { Blow.exact(p, e, amount); }

    /** Lo empuja con esa velocidad. A un jefe no lo mueve nadie. */
    public void push(LivingEntity e, Vec3 velocity) {
        if (isBoss(e)) return;
        e.setDeltaMovement(velocity);
        e.hurtMarked = true;
    }

    /** Lo aparta de un punto. */
    public void pushFrom(LivingEntity e, Vec3 from, double strength, double up) {
        Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
        d = d.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, p.getYRot()) : d.normalize();
        push(e, new Vec3(d.x * strength, up, d.z * strength));
    }

    /** Quien se funde sale disparado. */
    public void launch(Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hurtMarked = true;
        p.resetFallDistance();
    }

    // ── Lo que le hacen ───────────────────────────────────────────────────────

    /** Durante esos ticks no le toca nada. */
    public void setUntouchable(int ticks) { untouchable = Math.max(untouchable, ticks); }
    public boolean isUntouchable() { return untouchable > 0; }

    /** Está dentro del silencio de alguien: tampoco puede lanzar nada. */
    private boolean isMuffled() { return Hush.covers(p); }

    // ── Lo que se ve ──────────────────────────────────────────────────────────

    public void show(ParticleOptions what, Vec3 at, int count, double spread, double speed) {
        level().sendParticles(what, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    public void sparks(Vec3 at, int count, double spread) { show(new SparkParticleOptions(pair.color, 0.45F), at, count, spread, 0.06); }
    public void glow(Vec3 at, float size) { show(new GlowParticleOptions(pair.color, size), at, 1, 0, 0); }
    public void wave(Vec3 at, float size) { show(new WaveParticleOptions(pair.color, size, true), at, 1, 0, 0); }

    /** Una línea de brillo entre dos puntos. */
    public void line(Vec3 from, Vec3 to, float size) {
        int n = Math.max(2, (int) (from.distanceTo(to) * 2));
        for (int i = 0; i <= n; i++) glow(from.lerp(to, (double) i / n), size);
    }

    /** Un aro en el suelo. */
    public void ring(Vec3 at, double radius, int points, float size) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            glow(at.add(Math.cos(a) * radius, 0.15, Math.sin(a) * radius), size);
        }
    }

    public void sound(String id, float volume, float pitch) { sound(id, p.position(), volume, pitch); }

    public void sound(String id, Vec3 at, float volume, float pitch) {
        level().playSound(null, BlockPos.containing(at), ModSounds.vanilla(id), SoundSource.PLAYERS, volume, pitch);
    }

    /** Lo mismo, con un sonido propio del mod. */
    public void sound(Supplier<SoundEvent> sound, float volume, float pitch) { ModSounds.play(p, sound, volume, pitch); }

    /** Un efecto de pantalla para quien esté cerca. */
    public void screen(FusionFxPacket.Kind kind, int ticks, double range) {
        PacketDistributor.sendToPlayersNear(level(), null, p.getX(), p.getY(), p.getZ(), range, FusionFxPacket.plain(kind, p, ticks));
    }

    public void say(String key, Object... args) {
        p.displayClientMessage(Component.translatable("fusion.myhunterxh.no." + key, args), true);
    }

    // ── Al cliente ────────────────────────────────────────────────────────────

    boolean takeChanged() {
        boolean was = changed || age % 20 == 0;
        changed = false;
        return was;
    }

    /** Lo que necesita la barra. */
    /** El número de una casilla: golpes guardados, plumas… */
    public int count(int slot) { return kit.count(slot); }

    CompoundTag snapshot() {
        CompoundTag tag = new CompoundTag();
        tag.putString("pair", pair.id);
        tag.putInt("harmony", harmony);
        tag.putInt("left", left);
        tag.putInt("total", finishing >= 0 ? Math.max(1, left) : total);
        tag.putBoolean("finishing", finishing >= 0);
        tag.putIntArray("rest", rest);
        tag.putIntArray("rest_of", restOf);
        tag.putInt("held", held);
        tag.putInt("held_for", heldFor);
        int[] open = new int[Pair.SLOTS], count = new int[Pair.SLOTS];
        for (int i = 0; i < Pair.GRAB; i++) {
            open[i] = Math.round(100 * kit.open(i));
            count[i] = kit.count(i);
        }
        open[Pair.GRAB] = strikes.isGrabbing() ? 100 : 0;
        tag.putIntArray("open", open);
        tag.putIntArray("count", count);
        tag.putInt("rush_rest", strikes.rushRest());
        tag.putLong("clash", strikes.clashStart());
        kit.write(tag);
        return tag;
    }

    void error(Exception e) { MyHunterXH.LOGGER.error("La fusión de {} con {} ha fallado", p.getScoreboardName(), pair.id, e); }
}
