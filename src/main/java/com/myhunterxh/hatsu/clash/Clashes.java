package com.myhunterxh.hatsu.clash;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.fusion.Fusions;
import com.myhunterxh.hatsu.CastAnim;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.in.InHandler;
import com.myhunterxh.network.ChargedHatsuPacket;
import com.myhunterxh.network.ClashPacket;
import com.myhunterxh.party.Parties;
import com.myhunterxh.story.Tutorial;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * El choque de Hatsus: quien suelta uno cargado delante de alguien que está soltando el suyo se traba con él, y se decide a ritmo. Aquí se
 * sabe cuándo se puede, quién está trabado y qué no se puede hacer mientras. Lo que pasa dentro es de {@link Clash}.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Clashes {

    /** Coseno del ángulo con el que ya se mira a alguien. */
    private static final double AHEAD = 0.75;

    /** Quién está trabado, y en qué choque. */
    private static final Map<UUID, Clash> BY = new HashMap<>();
    /** Tick del servidor hasta el que cada cual descansa. */
    private static final Map<UUID, Integer> REST = new HashMap<>();
    /** A quién se le ha dicho que puede soltar. */
    private static final Set<UUID> READY = new HashSet<>();

    /** Mientras se le pide a otra persona que suelte lo suyo: quién es y con qué contesta. */
    private static ServerPlayer called;
    private static Side.Human answer;

    private Clashes() {}

    /** ¿Está trabado? Ni lanza, ni pega, ni le pegan. */
    public static boolean holds(@Nullable Entity e) { return e != null && !BY.isEmpty() && BY.containsKey(e.getUUID()); }

    // ── Empezar ───────────────────────────────────────────────────────────────

    /**
     * Suelta un Hatsu ya pagado. Si se cruza con otro, se quedan trabados y {@code land} espera a ver si gana. False si no hay con quién: que
     * salga como siempre.
     */
    public static boolean begin(ServerPlayer p, HatsuTechnique tech, float charge, BooleanSupplier land) {
        Side.Human mine = new Side.Human(p, tech, charge, land);
        if (p == called) {
            answer = mine;
            return true;
        }
        LivingEntity foe = opponent(p, tech, charge);
        Side theirs = foe == null ? null : join(foe);
        if (theirs == null) return false;
        Clash clash = new Clash(mine, theirs);
        BY.put(p.getUUID(), clash);
        BY.put(foe.getUUID(), clash);
        READY.remove(p.getUUID());
        READY.remove(foe.getUUID());
        clash.begin();
        return true;
    }

    /** El otro bando. A otra persona se le hace soltar lo que estaba cargando, que paga como si lo hubiera soltado ella. */
    @Nullable
    private static Side join(LivingEntity foe) {
        if (foe instanceof ServerPlayer o) {
            called = o;
            answer = null;
            try {
                ChargedHatsuPacket.release(o);
                return answer;
            } finally {
                called = null;
                answer = null;
            }
        }
        BossBrain boss = BossArena.brainOf(foe);
        return boss != null ? new Side.Boss(boss) : new Side.Rival((NenMentor) foe);
    }

    /** Con quién chocaría si lo soltara ahora, o null. */
    @Nullable
    private static LivingEntity opponent(ServerPlayer p, HatsuTechnique tech, float charge) {
        double reach = Clashing.reach(tech);
        if (reach <= 0 || charge < NenConfig.COMMON.clashCharge.get() || !isFree(p)) return null;
        BossBrain boss = BossArena.brainOf(p.getUUID());
        if (boss != null) return boss.canMeet() && faces(p, boss.boss, reach) ? boss.boss : null;
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach), e -> e != p && answers(e, p) && faces(p, e, reach))
                .stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
    }

    /** ¿Está él soltando algo contra {@code p}? */
    private static boolean answers(LivingEntity e, ServerPlayer p) {
        if (e instanceof NenMentor m) return m.isCharging() && m.getTarget() == p && !holds(m);
        if (!(e instanceof ServerPlayer o) || !NenConfig.COMMON.clashPlayers.get() || !isFree(o) || !Parties.canFight(p, o) || !p.canHarmPlayer(o) || !o.canHarmPlayer(p)
                || o.isSpectator() || o.getAbilities().invulnerable || p.getAbilities().invulnerable) return false;
        HatsuTechnique his = charging(o);
        return his != null && chargeOf(o, his) >= NenConfig.COMMON.clashCharge.get() && faces(o, p, Clashing.reach(his));
    }

    /** Puede chocar: ni descansa, ni está ya trabado, ni va fundido, ni piensa esconder lo que lance. */
    private static boolean isFree(ServerPlayer p) {
        return !holds(p) && rest(p) <= 0 && Fusions.of(p) == null && !InHandler.isReady(NenCapabilityProvider.get(p));
    }

    private static boolean faces(ServerPlayer p, LivingEntity foe, double reach) {
        Vec3 eye = p.getEyePosition();
        AABB box = foe.getBoundingBox();
        if (box.distanceToSqr(eye) > reach * reach || !p.hasLineOfSight(foe)) return false;
        Vec3 way = box.getCenter().subtract(eye);
        return way.lengthSqr() < 1 || way.normalize().dot(p.getLookAngle()) >= AHEAD;
    }

    /** El Hatsu que está cargando, si es de los que chocan. */
    @Nullable
    private static HatsuTechnique charging(ServerPlayer p) {
        String id = CastAnim.charging(p);
        HatsuTechnique tech = id.isEmpty() ? null : HatsuLookup.resolve(NenCapabilityProvider.get(p), id);
        return tech != null && tech.isChargeable() && Clashing.reach(tech) > 0 ? tech : null;
    }

    private static float chargeOf(ServerPlayer p, HatsuTechnique tech) { return Math.min(1, CastAnim.chargedFor(p) / (float) tech.maxChargeTicks()); }

    /** Ticks que le quedan para poder chocar otra vez. */
    private static int rest(ServerPlayer p) { return REST.getOrDefault(p.getUUID(), 0) - p.server.getTickCount(); }

    private static int restTicks() { return (int) (NenConfig.COMMON.clashRest.get() * 20); }

    /** Para probar: puede chocar ya, o acaba de hacerlo. */
    public static void rested(ServerPlayer p) { REST.remove(p.getUUID()); }
    public static void tire(ServerPlayer p) { REST.put(p.getUUID(), p.server.getTickCount() + restTicks()); }

    // ── Mientras dura ─────────────────────────────────────────────────────────

    /** Ha pulsado, en el tick {@code at} de su reloj. */
    public static void press(ServerPlayer p, int at) {
        Clash clash = BY.get(p.getUUID());
        if (clash != null) clash.press((Side.Human) (clash.a.body == p ? clash.a : clash.b), at);
    }

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        for (Clash clash : Set.copyOf(BY.values())) {
            // Se sueltan antes de decidir: lo que venga después ya les tiene que dar.
            if (clash.isOver()) free(clash, event.getServer().getTickCount() + restTicks());
            clash.tick();
        }
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) hint(p);
    }

    private static void free(Clash clash, int until) {
        for (Side s : List.of(clash.a, clash.b)) {
            BY.remove(s.body.getUUID());
            if (!(s instanceof Side.Human h)) continue;
            REST.put(h.p.getUUID(), until);
            explain(h.p);
        }
    }

    /** El aro de «¡suelta!» sale justo cuando soltar haría chocar, y se quita cuando ya no. */
    private static void hint(ServerPlayer p) {
        HatsuTechnique tech = charging(p);
        LivingEntity foe = tech == null ? null : opponent(p, tech, chargeOf(p, tech));
        if (foe != null == READY.contains(p.getUUID())) return;
        if (foe != null) {
            READY.add(p.getUUID());
        } else {
            READY.remove(p.getUUID());
            explain(p);
        }
        PacketDistributor.sendToPlayer(p, ClashPacket.hint(foe));
    }

    /** Se cuenta cuando ya ha pasado: en mitad del momento, leerlo no deja verlo. */
    private static void explain(ServerPlayer p) { Tutorial.once(p, "clash", "tutorial.myhunterxh.clash"); }

    // ── Lo que no se puede hacer ──────────────────────────────────────────────

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncoming(final LivingIncomingDamageEvent event) {
        if (holds(event.getEntity()) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttack(final AttackEntityEvent event) { if (holds(event.getEntity())) event.setCanceled(true); }

    // ── Salir ─────────────────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Clash clash = BY.get(p.getUUID());
        if (clash != null) {
            free(clash, p.server.getTickCount());
            clash.cancel();
        }
        READY.remove(p.getUUID());
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) {
        for (Clash clash : Set.copyOf(BY.values())) clash.close();
        BY.clear();
        REST.clear();
        READY.clear();
    }
}
