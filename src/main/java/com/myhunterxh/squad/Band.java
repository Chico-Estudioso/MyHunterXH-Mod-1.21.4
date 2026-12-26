package com.myhunterxh.squad;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.AbstractNenNpc.Posture;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.RivalSheet.Verdict;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.FoeGrowth;
import com.myhunterxh.nen.system.MobMinds;
import com.myhunterxh.nen.system.RivalSheets;
import com.myhunterxh.nen.technique.ZetsuHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Gente que está junta y se entiende: la de un campamento ({@link Camp}) o la que guarda un sitio grande ({@link Garrison}). Mientras nadie da
 * la voz, cada cual sigue a lo suyo; cuando alguien la da, van todos los de su zona, y pelean por turnos ({@link #waits}).
 */
public abstract class Band {

    /** En los datos de su gente: si vuelve del disco, su grupo ya no existe y no entra. */
    static final String TAG = "SquadOf";
    private static final ResourceLocation LED = MyHunterXH.id("squad_led"), CHIEF = MyHunterXH.id("squad_chief");

    /** Alguien del grupo: qué hace, dónde está su sitio, con quién se da la voz y si sigue en pie. */
    static final class Soldier {
        final String role, zone;
        final BlockPos spot;
        final EntityType<? extends WorldNpcEntity> type;
        final Vec3 look;
        @Nullable WorldNpcEntity npc;
        boolean down, awake, strikes;
        /** Ticks que faltan para que dé la voz, y los que lleva sin ver a su objetivo. */
        int shout, blind;

        Soldier(String role, String zone, BlockPos spot, EntityType<? extends WorldNpcEntity> type, Vec3 look) {
            this.role = role;
            this.zone = zone;
            this.spot = spot;
            this.type = type;
            this.look = look;
        }

        boolean leads() { return role.equals("lead"); }
        boolean watches() { return role.equals("watch"); }
        /** No se mueve de su sitio mientras no pase nada. */
        boolean isStill() { return !role.equals("walk"); }
        boolean stands() { return !down && npc != null && npc.isAlive(); }
    }

    final ServerLevel level;
    final List<Soldier> soldiers = new ArrayList<>();
    private final List<WorldNpcEntity> leaving = new ArrayList<>();
    /** Las zonas donde ya saben que hay alguien, y los segundos que lleva cada una sin ver a nadie. */
    private final Set<String> alarm = new HashSet<>();
    private final Map<String, Integer> quiet = new HashMap<>();

    Band(ServerLevel level) { this.level = level; }

    // ── Lo que es distinto en cada sitio ──────────────────────────────────────

    /** El centro. */
    public abstract BlockPos at();

    /** ¿Sigue tan cerca como para ir a por él? */
    abstract boolean isInReach(Soldier s, Entity e);

    /** ¿Van contra él? */
    boolean isFoe(Player p) { return true; }

    /** Le ha pegado a uno de ellos. ¿Van a por él? */
    boolean struck(ServerPlayer p) { return true; }

    /** Ha caído, o se ha rendido. */
    void lost(Soldier s) { }

    // ── Preguntar ─────────────────────────────────────────────────────────────

    public boolean isAlarmed() { return !alarm.isEmpty(); }
    double farFrom(Entity e) { return Math.hypot(e.getX() - at().getX() - 0.5, e.getZ() - at().getZ() - 0.5); }

    /** Los que siguen en pie. */
    public List<WorldNpcEntity> standing() { return soldiers.stream().filter(Soldier::stands).map(s -> s.npc).toList(); }

    @Nullable Soldier of(Entity e) {
        for (Soldier s : soldiers) if (s.npc == e) return s;
        return null;
    }

    /** ¿Le toca esperar? Solo unos pocos atacan a la vez; el resto rodea. */
    public boolean waits(WorldNpcEntity npc) {
        Soldier s = of(npc);
        return s != null && !s.strikes && !s.watches() && npc.getTarget() != null && !MobMinds.isHeld(npc);
    }

    /** Lo que mira quien está quieto en su sitio, o null si ahora no le toca estarse quieto. */
    public @Nullable Vec3 restsLookingAt(WorldNpcEntity npc) {
        Soldier s = of(npc);
        return s == null || !s.isStill() || s.awake || npc.getTarget() != null || npc.position().distanceToSqr(Vec3.atBottomCenterOf(s.spot)) > 2.25 ? null : s.look;
    }

    /** ¿Sigue en pie quien manda? */
    public boolean isLed() {
        for (Soldier s : soldiers) if (s.leads()) return !s.down;
        return false;
    }

    /** Lo difícil que es ahora mismo este grupo para él. */
    public Verdict verdict(Player p) { return RivalSheets.group(p, standing()); }

    /** Lo que vale el botín según lo difícil que era. */
    public static double worth(Verdict v) {
        double low = NenConfig.COMMON.squadWorthLow.get(), high = NenConfig.COMMON.squadWorthHigh.get();
        return low + (high - low) * v.ordinal() / (Verdict.values().length - 1);
    }

    /** Lo que era al llegar ({@code met}) o lo que sería ahora, lo que valga menos: quitarse la armadura un momento no hace el botín mejor. */
    double worthFor(Player p, double met) {
        List<WorldNpcEntity> all = soldiers.stream().map(s -> s.npc).filter(Objects::nonNull).toList();
        return all.size() < soldiers.size() ? met : Math.min(met, worth(RivalSheets.verdictFor(RivalSheets.groupRatio(p, all, true))));
    }

    // ── Ponerlos ──────────────────────────────────────────────────────────────

    /** {@code mark}: de dónde es, para sus datos. */
    void spawn(Soldier s, ServerPlayer near, String mark) {
        WorldNpcEntity e = s.type.create(level);
        if (e == null) return;
        Vec3 at = Vec3.atBottomCenterOf(s.spot);
        float yaw = (float) Math.toDegrees(Math.atan2(-(s.look.x - at.x), s.look.z - at.z));
        e.moveTo(at.x, at.y, at.z, yaw, 0);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(s.spot), MobSpawnType.EVENT, null);
        e.setYHeadRot(yaw);
        e.setYBodyRot(yaw);
        e.setPersistenceRequired();
        e.getPersistentData().putString(TAG, mark);
        // A quién van lo decide el grupo, no cada uno por su cuenta.
        e.targetSelector.removeAllGoals(g -> true);
        if (s.watches()) { // desde arriba, todos disparan
            e.goalSelector.removeAllGoals(g -> g instanceof MeleeAttackGoal || g instanceof RangedAttackGoal);
            e.goalSelector.addGoal(3, new RangedAttackGoal(e, 0.0, 40, 24.0F));
        }
        FoeGrowth.meet(e, near);
        NenConfig c = NenConfig.COMMON;
        if (s.leads()) {
            more(e, CHIEF, c.squadChiefHealth.get(), c.squadChiefDamage.get());
            e.setCustomName(tr("chief", e.getType().getDescription()));
            e.setCustomNameVisible(true);
        } else if (isLed()) more(e, LED, 1.0, c.squadLedDamage.get());
        e.setHealth(e.getMaxHealth());
        s.npc = e;
        s.awake = s.strikes = false;
        s.shout = s.blind = 0;
        rest(s);
        e.setSquad(this);
        level.addFreshEntity(e);
    }

    private static void more(LivingEntity e, ResourceLocation id, double health, double damage) {
        AttributeInstance h = e.getAttribute(Attributes.MAX_HEALTH), d = e.getAttribute(Attributes.ATTACK_DAMAGE);
        if (h != null) h.addOrReplacePermanentModifier(new AttributeModifier(id, health - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        if (d != null) d.addOrReplacePermanentModifier(new AttributeModifier(id, damage - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Se van todos, sin dejar nada. */
    void dismiss() {
        for (Soldier s : soldiers) if (s.npc != null) {
            poof(s.npc);
            s.npc = null;
        }
        leaving.forEach(this::poof);
        leaving.clear();
        calm();
    }

    void calm() {
        alarm.clear();
        quiet.clear();
    }

    // ── Un tick ───────────────────────────────────────────────────────────────

    void fight(long time) {
        for (Soldier s : soldiers) {
            if (!s.down && s.npc != null && !s.npc.isAlive()) fell(s);
            if (s.shout > 0 && s.stands() && --s.shout == 0) raise(s);
        }
        if (time % 5 == 0) senses();
        if (time % 10 == 0) turns();
        if (time % 20 == 0) second();
    }

    // ── Verte ─────────────────────────────────────────────────────────────────

    /** ¿Lo nota? Sin la voz dada, solo si lo tiene delante; con ella, lo buscan. En Zetsu hay que estar casi encima. */
    boolean notices(Soldier s, Player p) {
        WorldNpcEntity e = s.npc;
        if (e == null || !p.canBeSeenAsEnemy() || p.isCreative()) return false;
        NenConfig c = NenConfig.COMMON;
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        boolean alarm = this.alarm.contains(s.zone);
        boolean zetsu = cap != null && ZetsuHandler.isSuppressed(cap);
        double sight = (zetsu ? c.squadSightZetsu.get() : c.squadSight.get()) * (alarm ? 2.0 : p.isCrouching() ? 0.6 : 1.0) * (p.isInvisible() ? 0.3 : 1.0);
        double far = e.distanceTo(p);
        if (far > sight) return false;
        if (alarm && !zetsu) return true;
        Vec3 to = p.getEyePosition().subtract(e.getEyePosition()).normalize();
        return (alarm || far < 2 || to.dot(Vec3.directionFromRotation(0, e.getYHeadRot())) > 0.25) && e.hasLineOfSight(p);
    }

    private void senses() {
        for (Soldier s : soldiers) {
            if (!s.stands() || MobMinds.isHeld(s.npc)) continue;
            LivingEntity now = s.npc.getTarget();
            if (now != null) {
                boolean seen = !(now instanceof Player p) || notices(s, p) || p.canBeSeenAsEnemy() && s.npc.distanceTo(p) < 16 && s.npc.hasLineOfSight(p);
                s.blind = seen ? 0 : s.blind + 5;
                if (now.isAlive() && s.blind < 160 && isInReach(s, now)) continue;
                s.npc.setTarget(null);
                s.blind = 0;
            }
            ServerPlayer best = null;
            for (ServerPlayer p : level.players()) if (isInReach(s, p) && isFoe(p) && notices(s, p) && (best == null || s.npc.distanceToSqr(p) < s.npc.distanceToSqr(best))) best = p;
            if (best != null) wake(s, best);
        }
    }

    /** Se ha dado cuenta. Tarda un poco en avisar: si cae antes, los demás no se enteran. */
    void wake(Soldier s, @Nullable LivingEntity who) {
        WorldNpcEntity e = s.npc;
        if (e == null) return;
        if (!s.awake) {
            s.awake = true;
            e.setPosture(Posture.NONE);
            e.clearRestriction();
            if (!alarm.contains(s.zone)) {
                s.shout = NenConfig.COMMON.squadShout.get();
                level.sendParticles(ParticleTypes.ANGRY_VILLAGER, e.getX(), e.getY() + e.getBbHeight() + 0.3, e.getZ(), 1, 0, 0, 0, 0);
                level.playSound(null, e.blockPosition(), ModSounds.vanilla("entity.vindicator.ambient"), SoundSource.HOSTILE, 0.8F, 1.2F);
                if (s.shout <= 0) raise(s);
            }
        }
        if (who != null && !MobMinds.isHeld(e)) e.setTarget(who);
    }

    /** La voz: desde ahora van todos los de su zona. */
    private void raise(Soldier by) {
        if (!alarm.add(by.zone)) return;
        quiet.put(by.zone, 0);
        level.playSound(null, by.npc == null ? by.spot : by.npc.blockPosition(), ModSounds.vanilla("item.goat_horn.sound.2"), SoundSource.HOSTILE, 1.2F, 1.1F);
        for (Soldier s : soldiers) if (s.stands() && s.zone.equals(by.zone)) {
            wake(s, null);
            s.shout = 0;
        }
        for (ServerPlayer p : level.players()) if (isInReach(by, p) && isFoe(p)) p.displayClientMessage(tr("alarm"), true);
        senses();
    }

    /** Le han dado: ya sabe que hay alguien, lo vea o no. */
    void hurt(WorldNpcEntity npc, @Nullable LivingEntity by) {
        Soldier s = of(npc);
        if (s == null || s.down || by == npc) return;
        if (by instanceof ServerPlayer p && !struck(p)) return;
        wake(s, by != null && of(by) == null && !(by instanceof Player p && !p.canBeSeenAsEnemy()) ? by : null);
        yields();
    }

    private void fell(Soldier s) {
        s.down = true;
        lost(s);
        WorldNpcEntity e = s.npc;
        if (e == null) return;
        // Quien lo ve caer se entera.
        for (Soldier o : soldiers) if (o.stands() && !o.awake && o.npc.distanceTo(e) < 10 && o.npc.hasLineOfSight(e)) wake(o, e.getLastHurtByMob());
        if (s.leads()) for (Soldier o : soldiers) if (o.stands()) for (var a : List.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE)) {
            AttributeInstance it = o.npc.getAttribute(a);
            if (it != null) it.removeModifier(LED);
        }
        yields();
    }

    /** Sin nadie que los mande, quien va por debajo de media vida suelta las armas. */
    private void yields() {
        if (isLed() || soldiers.stream().noneMatch(Soldier::leads)) return;
        boolean any = false;
        for (Soldier s : soldiers) {
            if (!s.stands() || s.npc.getHealth() > s.npc.getMaxHealth() * NenConfig.COMMON.squadYield.get()) continue;
            WorldNpcEntity e = s.npc;
            s.down = any = true;
            lost(s);
            e.setSquad(null);
            e.setTarget(null);
            e.setPosture(Posture.NONE);
            e.goalSelector.removeAllGoals(g -> true);
            level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY(0.8), e.getZ(), 6, 0.2, 0.2, 0.2, 0.02);
            Vec3 out = e.position().subtract(Vec3.atCenterOf(at())).multiply(1, 0, 1).normalize().scale(24).add(e.position());
            e.getNavigation().moveTo(out.x, out.y, out.z, 1.4);
            e.getPersistentData().putInt("SquadLeft", 100);
            leaving.add(e);
        }
        if (any) for (ServerPlayer p : level.players()) if (farFrom(p) < 48) p.displayClientMessage(tr("yield"), true);
    }

    void leave() {
        leaving.removeIf(e -> {
            int t = e.getPersistentData().getInt("SquadLeft") - 1;
            e.getPersistentData().putInt("SquadLeft", t);
            if (t > 0 && !e.isRemoved()) return false;
            poof(e);
            return true;
        });
    }

    void poof(Entity e) {
        if (e.isRemoved()) return;
        if (e.isAlive()) level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY(0.5), e.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
        e.discard();
    }

    // ── Pelear por turnos ─────────────────────────────────────────────────────

    /** Quién ataca ahora: los más cercanos, y quien ya estaba en ello tiene preferencia. Quien manda espera a que haya caído la mitad. */
    private void turns() {
        Set<LivingEntity> targets = new LinkedHashSet<>();
        for (Soldier s : soldiers) if (s.stands() && s.npc.getTarget() != null) targets.add(s.npc.getTarget());
        long up = soldiers.stream().filter(Soldier::stands).count();
        for (LivingEntity target : targets) {
            int close = NenConfig.COMMON.squadClose.get(), ranged = NenConfig.COMMON.squadRanged.get();
            List<Soldier> on = new ArrayList<>(soldiers.stream().filter(s -> s.stands() && !s.watches() && s.npc.getTarget() == target).toList());
            on.sort(Comparator.comparingDouble(s -> s.npc.distanceTo(target) - (s.strikes ? 3 : 0)
                    + (s.leads() && up * 2 > soldiers.size() && s.npc.getHealth() >= s.npc.getMaxHealth() ? 1000 : 0)));
            for (Soldier s : on) s.strikes = s.npc.shoots() ? ranged-- > 0 : close-- > 0;
        }
    }

    // ── Volver a lo suyo ──────────────────────────────────────────────────────

    private void rest(Soldier s) {
        WorldNpcEntity e = s.npc;
        if (e == null) return;
        sit(s);
        e.restrictTo(s.spot, s.isStill() ? 1 : 7);
    }

    /** Al fuego se sientan cuando ya han llegado, no por el camino. */
    private static void sit(Soldier s) {
        if (s.npc != null) s.npc.setPosture(s.role.equals("fire") && s.npc.position().distanceToSqr(Vec3.atBottomCenterOf(s.spot)) < 2.25 ? Posture.SIT : Posture.NONE);
    }

    private void second() {
        Set<String> zones = new LinkedHashSet<>(), busy = new HashSet<>();
        for (Soldier s : soldiers) {
            zones.add(s.zone);
            if (s.stands() && (s.npc.getTarget() != null || s.shout > 0)) busy.add(s.zone);
        }
        for (String zone : zones) {
            int still = busy.contains(zone) ? 0 : quiet.getOrDefault(zone, 0) + 1;
            quiet.put(zone, still);
            if (still != 15) continue; // nadie a la vista: se dan por vencidos y vuelven
            alarm.remove(zone);
            for (Soldier s : soldiers) if (s.stands() && s.zone.equals(zone)) {
                s.awake = s.strikes = false;
                s.npc.setHealth(s.npc.getMaxHealth());
                rest(s);
            }
        }
        for (Soldier s : soldiers) {
            if (busy.contains(s.zone) || !s.stands() || s.awake || s.watches() || s.npc.getNavigation().isInProgress()) continue;
            Vec3 home = Vec3.atBottomCenterOf(s.spot);
            double off = s.npc.position().distanceTo(home);
            sit(s);
            if (off > (s.isStill() ? 1.4 : 9)) s.npc.getNavigation().moveTo(home.x, home.y, home.z, 0.8);
        }
    }

    static Component tr(String key, Object... args) { return Component.translatable("squad.myhunterxh." + key, args); }
}
