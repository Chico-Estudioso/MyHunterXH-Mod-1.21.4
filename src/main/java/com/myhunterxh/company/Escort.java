package com.myhunterxh.company;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.coliseum.ColiseumTravel;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.entity.AbstractNenNpc;
import com.myhunterxh.entity.ClanMemberEntity;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.exam.HunterExam;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.Dust;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.hatsu.element.Element;
import com.myhunterxh.hatsu.element.Elements;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.Sparring;
import com.myhunterxh.party.Duels;
import com.myhunterxh.phone.Visits;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Quien va contigo: una persona del clan, con licencia, a la que se lo has pedido. Aquí está lo que hace en el mundo; quién es y lo que
 * aprende va en {@link Member}, y lo que lleva encima, en {@link Clans#pack}. Ayuda y nada más: pega una parte de lo que pegas tú y no
 * remata nunca, así que ni quita el mérito ni se puede dejar cazando sola.
 */
public final class Escort {

    /** Lo que hay que alejarse para que eche a andar, para que corra y para que aparezca a tu lado. */
    private static final double NEAR = 4, HURRY = 10, LOST = 26;
    /** Hasta dónde espera si se lo has pedido. */
    private static final double GONE = 64;
    /** Cada cuántos ticks pega, y cada cuántos hace lo suyo. */
    private static final int STRIKE = 20;
    /** Lo que dura el enfado con alguien al que ni tú ni él habéis vuelto a tocar. */
    private static final int GRUDGE = 200;
    /** Dónde pelea quien lo hace de lejos. */
    private static final double FAR = 9;

    private static final Map<UUID, Escort> NOW = new HashMap<>();

    private final UUID owner;
    private final Clan clan;
    private final Member who;
    private @Nullable ClanMemberEntity body;
    private @Nullable LivingEntity foe;
    private int angryUntil, strike, knack, taunting, stuck;
    /** Golpes que le quedan, y los que tiene entera. */
    private double left;
    /** Lo que has pegado tú desde su último golpe, ya en la parte que le toca. */
    private double owed;
    private int time;

    private Escort(Clan clan, Member who) {
        this.owner = clan.owner;
        this.clan = clan;
        this.who = who;
        left = most();
        knack = NenConfig.COMMON.escortKnack.get() / 2;
    }

    // ── Preguntar ─────────────────────────────────────────────────────────────

    public static @Nullable Escort of(ServerPlayer p) { return NOW.get(p.getUUID()); }
    public ClanMemberEntity body() { return body; }
    public Member who() { return who; }
    public boolean isOf(ServerPlayer p) { return owner.equals(p.getUUID()); }
    public double left() { return left; }
    /** Para las pruebas: que lo suyo toque ya. */
    public void hurry() { knack = 0; }

    /** Golpes que aguanta entera. */
    public double most() {
        NenConfig c = NenConfig.COMMON;
        return c.escortBlowsLeast.get() + (c.escortBlowsMost.get() - c.escortBlowsLeast.get()) * who.power() / 100.0;
    }

    /** La parte de lo que pegas tú que pega. */
    public static double share(Member m) {
        NenConfig c = NenConfig.COMMON;
        return c.escortShareLeast.get() + (c.escortShareMost.get() - c.escortShareLeast.get()) * m.power() / 100.0;
    }

    /** Por qué no puede ir contigo, o null. */
    public static @Nullable Component refusal(Clan clan, Member m) {
        if (!m.knowsType()) return Clan.tr("escort.no_licence");
        if (m.hurt > 0) return Clan.tr("escort.hurt", m.name);
        return m.ready() ? null : Clan.tr("mission.not_ready");
    }

    /** Aquí no puede estar: sin cobertura, o en algo que es cosa tuya. */
    private static boolean stepsAside(ServerPlayer p) {
        return !p.isAlive() || p.isSpectator() || !Visits.hasSignal(p.level()) || BossArena.isInFight(p.getUUID()) || StoryEncounters.isFighting(p)
                || ColiseumTravel.isInside(p) || Duels.isDueling(p)
                || Sparring.isSparring(p) || HunterExam.get().isInExam(p.getUUID());
    }

    // ── Pedírselo ─────────────────────────────────────────────────────────────

    /** Desde la pantalla del clan. Dice lo que hay que contestar. */
    static @Nullable Component ask(ServerPlayer p, Clan clan, Member m) {
        Component no = refusal(clan, m);
        if (no != null) return no;
        Member old = clan.escort();
        if (old != null) clan.comeBack(old);
        m.away = Member.ESCORT;
        Staff.place(clan);
        Escort e = new Escort(clan, m);
        dismiss(NOW.put(p.getUUID(), e));
        // Si estaba por aquí, sale andando de donde esté.
        ClanMemberEntity seen = Townsfolk.release(m);
        if (seen != null && seen.level() == p.level() && seen.distanceTo(p) < LOST) e.take(seen);
        else if (seen != null) seen.discard();
        return Clan.tr("escort.comes", m.name);
    }

    static @Nullable Component stay(ServerPlayer p) {
        Escort e = of(p);
        if (e == null || e.body == null) return null;
        e.who.waits = !e.who.waits;
        e.body.getNavigation().stop();
        return Clan.tr(e.who.waits ? "escort.waits" : "escort.follows", e.who.name);
    }

    static @Nullable Component home(ServerPlayer p, Clan clan) {
        Member m = clan.escort();
        if (m == null) return null;
        clan.comeBack(m);
        dismiss(NOW.remove(p.getUUID()));
        return Clan.tr("escort.leaves", m.name);
    }

    public static void openPack(ServerPlayer p) {
        Clans clans = Clans.of(p.server);
        if (clans.owned(p) == null) return;
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> ChestMenu.threeRows(id, inv, clans.pack(p.getUUID())), Clan.tr("escort.pack")));
    }

    private static void dismiss(@Nullable Escort e) {
        if (e != null) e.vanish();
    }

    private void vanish() {
        foe = null;
        if (body == null) return;
        if (!body.isRemoved() && body.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.POOF, body.getX(), body.getY() + 1, body.getZ(), 12, 0.2, 0.5, 0.2, 0.02);
            body.discard();
        }
        body = null;
    }

    static void forget(UUID owner) { dismiss(NOW.remove(owner)); }
    static void forgetAll() { NOW.clear(); }

    // ── Cada segundo: que esté donde tiene que estar ──────────────────────────

    static void second(ServerPlayer p, Clan clan) {
        Member m = clan.escort();
        Escort e = NOW.get(p.getUUID());
        if (m == null) {
            forget(p.getUUID());
            return;
        }
        if (e == null || e.who != m) { // al volver a entrar en el mundo
            forget(p.getUUID());
            NOW.put(p.getUUID(), e = new Escort(clan, m));
        }
        if (stepsAside(p)) {
            if (e.body != null) e.vanish();
            m.waits = false;
            return;
        }
        if (e.time > e.angryUntil) e.left = Math.min(e.most(), e.left + 1.0 / NenConfig.COMMON.escortRest.get());
        if (e.body != null && !e.body.isRemoved() && e.body.level() == p.level() && e.body.distanceTo(p) > GONE) e.vanish(); // te has ido muy lejos
        if (e.body == null || e.body.isRemoved() || e.body.level() != p.level()) e.appear(p);
        else e.body.wear(clan.uniform);
        e.sign();
    }

    private void appear(ServerPlayer p) {
        Vec3 at = beside(p, true);
        ClanMemberEntity e = at == null ? null : ModEntities.CLAN_MEMBER.get().create(p.serverLevel());
        if (e == null) return;
        e.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
        take(e);
        p.serverLevel().addFreshEntity(e);
    }

    private void take(ClanMemberEntity e) {
        body = e;
        who.waits = false;
        e.dress(who);
        e.wear(clan.uniform);
        e.setPosture(AbstractNenNpc.Posture.NONE);
        e.escort(this);
        sign();
    }

    /** El nombre lleva debajo lo que aguanta. */
    private void sign() {
        if (body == null) return;
        int full = (int) Math.ceil(5 * left / most());
        body.setCustomName(Component.literal(who.name + " ").append(Component.literal("▮".repeat(Math.max(0, full))).withStyle(full > 2 ? ChatFormatting.GREEN : ChatFormatting.RED))
                .append(Component.literal("▮".repeat(Math.max(0, 5 - full))).withStyle(ChatFormatting.DARK_GRAY)));
    }

    /** Un sitio firme a tu lado; con {@code behind}, por donde no miras si se puede. */
    private static @Nullable Vec3 beside(ServerPlayer p, boolean behind) {
        ServerLevel level = p.serverLevel();
        Vec3 look = Vec3.directionFromRotation(0, p.getYRot());
        for (int i = 0; i < 24; i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = 2 + p.getRandom().nextDouble() * 3;
            Vec3 off = new Vec3(Math.cos(a) * r, 0, Math.sin(a) * r);
            if (behind && i < 12 && off.dot(look) > 0) continue;
            for (int dy = 1; dy >= -3; dy--) {
                BlockPos at = BlockPos.containing(p.position().add(off).add(0, dy, 0));
                if (!level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP) || !level.getFluidState(at).isEmpty()) continue;
                Vec3 to = Vec3.atBottomCenterOf(at);
                if (level.noCollision(ModEntities.CLAN_MEMBER.get().getDimensions().makeBoundingBox(to))) return to;
            }
        }
        return null;
    }

    // ── Cada tick: seguir y pelear ────────────────────────────────────────────

    /** Lo llama su figura. False si ya no pinta nada aquí. */
    public boolean tick(ClanMemberEntity e) {
        if (e != body || NOW.get(owner) != this || !(e.level() instanceof ServerLevel level)) return false;
        time++;
        if (!(level.getPlayerByUUID(owner) instanceof ServerPlayer p)) return true;
        if (strike > 0) strike--;
        if (knack > 0) knack--;
        if (taunting > 0 && --taunting % 10 == 0) draw(p);
        INenCapability cap = NenCapabilityProvider.get(p);
        if (foe != null && (time > angryUntil || !isFair(p, foe) || foe.distanceTo(p) > LOST || cap.getActiveTechnique() == NenTechnique.ZETSU)) {
            foe = null;
            owed = 0;
        }
        if (foe != null) fight(p, cap, foe);
        else if (who.waits) e.getLookControl().setLookAt(p, 20, 20);
        else follow(p);
        return true;
    }

    private void follow(ServerPlayer p) {
        double far = body.distanceTo(p);
        body.getLookControl().setLookAt(p, 20, 20);
        if (far <= NEAR) {
            body.getNavigation().stop();
            stuck = 0;
            return;
        }
        if (time % 10 == 0 || body.getNavigation().isDone()) body.getNavigation().moveTo(p, far > HURRY ? 1.45 : 1.05);
        // Dos segundos sin camino, o demasiado lejos: aparece a tu lado, como una mascota.
        stuck = body.getNavigation().isDone() ? stuck + 1 : Math.max(0, stuck - 1);
        if (far < LOST && stuck < 40) return;
        Vec3 at = p.onGround() ? beside(p, true) : null;
        if (at == null) return;
        body.teleportTo(at.x, at.y, at.z);
        body.getNavigation().stop();
        stuck = 0;
    }

    /** Se puede pelear con esto: ni con alguien, ni con los tuyos, ni con un jefe. */
    private static boolean isFair(ServerPlayer p, LivingEntity e) {
        return e.isAlive() && e.level() == p.level() && !(e instanceof Player) && !(e instanceof NenMentor) && !(e instanceof AbstractVillager) && !Aim.friend(p, e);
    }

    /** Has pegado a alguien, o alguien te ha pegado. {@code dealt}: lo que le has quitado tú. */
    static void provoke(ServerPlayer p, LivingEntity e, float dealt) {
        Escort s = of(p);
        if (s == null || s.body == null || !isFair(p, e)) return;
        if (s.foe == null || dealt > 0) s.foe = e;
        s.angryUntil = s.time + GRUDGE;
        s.owed += dealt * share(s.who);
    }

    private void fight(ServerPlayer p, INenCapability cap, LivingEntity e) {
        boolean ranged = who.type == NenType.EMITTER, sees = body.hasLineOfSight(e);
        double far = body.distanceTo(e), reach = ranged ? FAR + 4 : 2.2 + e.getBbWidth() / 2;
        body.getLookControl().setLookAt(e, 30, 30);
        if (who.waits) body.getNavigation().stop();
        else if (ranged ? far > FAR || !sees : far > reach - 0.6) {
            if (time % 10 == 0 || body.getNavigation().isDone()) body.getNavigation().moveTo(e, 1.2);
        } else body.getNavigation().stop();
        if (far > reach || !sees) return;
        if (strike == 0) {
            strike = STRIKE;
            strike(p, e, ranged);
        }
        if (knack == 0) {
            knack = NenConfig.COMMON.escortKnack.get();
            knack(p, cap, e);
        }
    }

    /** Un golpe: la parte que le toca de lo que has pegado tú, y nunca el último. */
    private void strike(ServerPlayer p, LivingEntity e, boolean ranged) {
        // Si no has pegado desde el último, lo que pegarías a mano: nunca más de su parte.
        float amount = (float) Math.max(owed, share(who) * p.getAttributeValue(Attributes.ATTACK_DAMAGE));
        owed = 0;
        body.triggerAnim(ranged ? "cast" : "attack");
        if (ranged) line(e);
        if (e.getHealth() <= 1) return;
        // Que su golpe no tape el tuyo, ni lo aleje de ti.
        int safe = e.invulnerableTime;
        Vec3 still = e.getDeltaMovement();
        e.invulnerableTime = 0;
        e.hurt(body.damageSources().mobAttack(body), amount);
        e.invulnerableTime = safe;
        e.setDeltaMovement(still);
    }

    private void line(LivingEntity e) {
        ServerLevel level = (ServerLevel) body.level();
        Vec3 from = body.getEyePosition(), to = e.getBoundingBox().getCenter();
        int steps = Math.max(2, (int) (from.distanceTo(to) * 3));
        for (int i = 1; i <= steps; i++) {
            Vec3 at = from.lerp(to, (double) i / steps);
            level.sendParticles(Dust.of(who.type.getColor(), 1.0F), at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
        }
        level.playSound(null, body.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.NEUTRAL, 0.35F, 1.6F);
    }

    /** Lo suyo, según su tipo. */
    private void knack(ServerPlayer p, INenCapability cap, LivingEntity e) {
        ServerLevel level = p.serverLevel();
        switch (who.type) {
            case ENHANCER -> {
                taunting = 80;
                draw(p);
            }
            case TRANSMUTER -> Elements.touch(p, e, Element.AGUA);
            case EMITTER -> e.knockback(0.9, body.getX() - e.getX(), body.getZ() - e.getZ());
            case CONJURER -> NenControl.bind(e, 20);
            case MANIPULATOR -> e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
            case SPECIALIST -> {
                cap.setCurrentAura(Math.min(cap.getMaxAura(), cap.getCurrentAura() + cap.getMaxAura() * NenConfig.COMMON.escortAura.get().floatValue()));
                NenCapabilityProvider.sync(p);
                level.sendParticles(Dust.of(who.type.getColor(), 1.2F), p.getX(), p.getY() + 1, p.getZ(), 14, 0.4, 0.6, 0.4, 0);
            }
            default -> { }
        }
        body.triggerAnim("cast");
        level.sendParticles(Dust.of(who.type.getColor(), 1.4F), body.getX(), body.getY() + 1.1, body.getZ(), 18, 0.35, 0.6, 0.35, 0);
        level.playSound(null, body.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.NEUTRAL, 0.5F, 1.3F);
    }

    /** Se planta delante: quien iba a por ti va a por él. */
    private void draw(ServerPlayer p) {
        for (LivingEntity e : Aim.near(p.serverLevel(), body.position(), 10, p)) {
            if (e instanceof Mob mob && isFair(p, mob) && mob.getTarget() == p) mob.setTarget(body);
        }
    }

    // ── Que le den ────────────────────────────────────────────────────────────

    /** Le dan un golpe. Se cuenta en golpes, no en vida: da igual lo fuerte que sea quien se lo da. */
    public boolean takes(ClanMemberEntity e, LivingEntity from) {
        if (!(e.level() instanceof ServerLevel level) || !(level.getPlayerByUUID(owner) instanceof ServerPlayer p) || Aim.friend(p, from) || from instanceof Player || e.invulnerableTime > 0) return false;
        e.invulnerableTime = 10;
        left--;
        angryUntil = time + GRUDGE;
        if (foe == null && isFair(p, from)) foe = from;
        level.broadcastDamageEvent(e, e.damageSources().mobAttack(from));
        level.playSound(null, e.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.NEUTRAL, 0.7F, 1.0F);
        if (left > 0) {
            sign();
            return true;
        }
        clan.comeBack(who);
        who.hurt = (int) (Clan.DAY * NenConfig.COMMON.escortHurtDays.get());
        clan.report(-1, "escort_down", who.name);
        forget(owner);
        return true;
    }

    // ── Aprender ──────────────────────────────────────────────────────────────

    /** Ha caído alguien a su lado, aunque haya sido de un solo golpe. */
    static void beaten(ServerPlayer p, LivingEntity dead) {
        Escort s = of(p);
        if (s == null || s.body == null || !Aim.hostile(dead) || dead.distanceTo(s.body) > LOST) return;
        Member m = s.who;
        long day = s.clan.day();
        if (m.learnDay != day) {
            m.learnDay = day;
            m.learnt = 0;
        }
        if (m.learnt >= NenConfig.COMMON.escortLearnDaily.get() || ++m.beaten < NenConfig.COMMON.escortLearnFoes.get()) return;
        m.beaten = 0;
        m.learnt++;
        // Uno de cada tres, en lo que se le da bien.
        int a = p.getRandom().nextInt(3) == 0 ? m.nature.gift : p.getRandom().nextInt(HunterAttribute.COUNT);
        m.grow(a, 1);
        s.clan.report(1, "escort_learns", m.name, "@" + HunterAttribute.values()[a].key());
    }
}
