package com.myhunterxh.nen.system;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.AbstractNenNpc;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.entity.ai.NenCombatGoal;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenTier;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.RivalSheet;
import com.myhunterxh.nen.RivalSheet.Verdict;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.RivalSheetsPacket;
import com.myhunterxh.phone.Bestiary;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Hexágono y veredicto de un rival, sacados de <b>los mismos números con los que pelea</b>: sus atributos de
 * Minecraft, su nivel de Nen y la fórmula de los mentores. No hay valores escritos a mano por enemigo.
 *
 * <p>El veredicto compara cuánto tardarías en matarlo con cuánto tardaría él, los dos con Ten, contando tu arma y
 * tu armadura. No cuenta tus Hatsus ni las curas: es una estimación, y peca de prudente.</p>
 */
public final class RivalSheets {

    private RivalSheets() {}

    /** Ticks entre dos ataques de un jefe, contando aviso y abertura. */
    private static final int BOSS_CAST = 70;
    /** Lo mismo, de una bestia alfa. */
    private static final int ALPHA_MOVE = 48;

    /** Bloques a los que Gyo lee a un rival, y lo centrado que hay que tenerlo en la mira. */
    private static final double READ_RANGE = 24.0;
    private static final double READ_AIM = 0.96;

    /**
     * @param level     nivel de Nen con el que pelea (0 = sin Nen)
     * @param aura      true si va cubierto con Ten
     * @param hatsu     daño de su Hatsu (solo mentores)
     * @param castTicks ticks entre técnicas (0 = no usa)
     * @param senses    parte de Percepción que no depende de la distancia, 0-100
     */
    private record Stats(double health, double maxHealth, double attack, double speed, double follow,
                         int level, boolean aura, double maxAura, double hatsu, int castTicks, int senses) {

        /** Como antes de que nadie le tocara. */
        Stats fresh() { return new Stats(maxHealth, maxHealth, attack, speed, follow, level, aura, maxAura, hatsu, castTicks, senses); }
    }

    // ── De dónde salen los números ────────────────────────────────────────────

    private static Stats ofEntity(LivingEntity e) {
        double attack = attr(e, Attributes.ATTACK_DAMAGE);
        double speed = attr(e, Attributes.MOVEMENT_SPEED);
        double follow = attr(e, Attributes.FOLLOW_RANGE);
        if (e instanceof NenMentor m && m.isBoss()) {
            // En su combate pelea con aura: nivel, Ten y golpes como los de un jugador.
            INenCapability cap = NenCapabilityProvider.get(e);
            NenConfig cfg = NenConfig.COMMON;
            double strike = attack * cfg.tenOffenseMultiplier.get() * cfg.combatDamageTen.get()
                    * NenProgression.nenDamageScale(cap.getHunterLevel());
            return new Stats(e.getHealth() * m.toughness(), e.getMaxHealth() * m.toughness(), attack, speed, follow,
                    cap.getHunterLevel(), true, cap.getMaxAura(), strike, BOSS_CAST, rankSenses(m.getMentorRank()));
        }
        if (e instanceof NenMentor m) {
            return new Stats(e.getHealth(), e.getMaxHealth(), attack, speed, follow, 0, false, 0,
                    attack * NenConfig.COMMON.mentorHatsuDamageFactor.get(), m.hatsuIntervalTicks(),
                    rankSenses(m.getMentorRank()));
        }
        INenCapability cap = NenCapabilityProvider.getOrNull(e);
        boolean nen = cap != null && cap.isNenUnlocked();
        int cast = e instanceof com.myhunterxh.hunt.alpha.AlphaEntity ? ALPHA_MOVE : nen && e instanceof WorldNpcEntity ? NenCombatGoal.AVERAGE_INTERVAL : 0;
        return new Stats(e.getHealth(), e.getMaxHealth(), attack, speed, follow, nen ? cap.getHunterLevel() : 0,
                nen && cap.isNenActivated(), nen ? cap.getMaxAura() : 0, 0, cast, nen ? cap.getHunterLevel() : 0);
    }

    /** Su nivel de Nen, o 0 si no lo usa. */
    public static int levelOf(LivingEntity e) { return ofEntity(e).level; }

    /** Un rival del Bestiario que no está delante, como sería hoy para quien lo mira. Los mentores, ya enfadados. */
    @SuppressWarnings("unchecked")
    private static Stats ofEntry(INenCapability me, Bestiary.Entry entry) {
        ModEntities.MentorDef mentor = ModEntities.mentorDef(entry.id());
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(MyHunterXH.id(entry.id()));
        AttributeSupplier base = DefaultAttributes.hasSupplier(type)
                ? DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type) : null;
        double follow = attr(base, Attributes.FOLLOW_RANGE);
        if (mentor != null) {
            ModEntities.CombatProfile prof = ModEntities.combatProfile(entry.id());
            NenMentor.BaseStats s = NenMentor.baseStats(mentor.rank(), me.getHunterLevel(), prof);
            return new Stats(s.health(), s.health(), s.attack(), s.speed(), follow, 0, false, 0,
                    s.attack() * NenConfig.COMMON.mentorHatsuDamageFactor.get(),
                    (int) (NenConfig.COMMON.mentorHatsuIntervalTicks.get() * prof.hatsuIntervalMult()),
                    rankSenses(mentor.rank()));
        }
        com.myhunterxh.hunt.alpha.AlphaKind alpha = com.myhunterxh.hunt.alpha.AlphaKind.byId(entry.id());
        if (alpha != null) {
            int level = com.myhunterxh.hunt.alpha.AlphaEntity.levelAgainst(alpha, me.getHunterLevel());
            double hp = com.myhunterxh.hunt.alpha.AlphaEntity.healthAt(alpha, level);
            return new Stats(hp, hp, com.myhunterxh.hunt.alpha.AlphaEntity.attackAt(alpha, level), alpha.speed, follow, level, true,
                    NenProgression.maxAuraForLevel(level), 0, ALPHA_MOVE, level);
        }
        ModWorldNpcs.NpcDef def = ModWorldNpcs.npcDef(entry.id());
        FoeGrowth.Grown now = def != null ? FoeGrowth.preview(entry.id(), def, me) : new FoeGrowth.Grown(0, false, 1.0, 1.0);
        boolean nen = now.nen();
        int level = nen ? now.level() : 0;
        double hp = attr(base, Attributes.MAX_HEALTH) * now.health();
        return new Stats(hp, hp, attr(base, Attributes.ATTACK_DAMAGE) * now.attack(), attr(base, Attributes.MOVEMENT_SPEED), follow,
                level, nen, nen ? NenProgression.maxAuraForLevel(level) : 0, 0,
                nen ? NenCombatGoal.AVERAGE_INTERVAL : 0, level);
    }

    /** Los mentores no llevan nivel de Nen: su rango hace de nivel (un tercio de 100 por rango). */
    private static int rankSenses(MentorRank rank) {
        return 100 * (rank.ordinal() + 1) / MentorRank.values().length;
    }

    private static double attr(LivingEntity e, Holder<Attribute> a) {
        return e.getAttributes().hasAttribute(a) ? e.getAttributeValue(a) : 0.0;
    }

    private static double attr(AttributeSupplier s, Holder<Attribute> a) {
        return s != null && s.hasAttribute(a) ? s.getValue(a) : 0.0;
    }

    // ── Hexágono ──────────────────────────────────────────────────────────────

    private static int[] hexagon(Stats s) {
        NenConfig cfg = NenConfig.COMMON;
        double hit = s.attack * (s.level > 0 ? NenProgression.nenDamageScale(s.level) : 1.0);
        double resist = s.aura ? NenTier.fromLevel(s.level).tenResistance() : 0.0;
        double toughness = s.maxHealth / Math.max(0.01, 1.0 - resist);
        double span = Math.max(0.01, cfg.cmpRefSpeedMax.get() - cfg.cmpRefSpeedMin.get());
        double aura = s.hatsu > 0 ? s.hatsu * cfg.cmpAuraPerHatsu.get() : s.maxAura;
        int[] v = new int[HunterAttribute.COUNT];
        v[HunterAttribute.FUERZA.ordinal()] = percent(hit / cfg.cmpRefDamage.get());
        // Raíz: si no, entre 26 y 1500 de vida casi todos quedarían pegados al centro.
        v[HunterAttribute.RESISTENCIA.ordinal()] = percent(Math.sqrt(toughness / cfg.cmpRefHealth.get()));
        v[HunterAttribute.AGILIDAD.ordinal()] = percent((s.speed - cfg.cmpRefSpeedMin.get()) / span);
        v[HunterAttribute.AURA.ordinal()] = percent(aura / cfg.cmpRefAura.get());
        v[HunterAttribute.CONTROL.ordinal()] = s.castTicks > 0 ? percent(cfg.cmpRefCast.get() / s.castTicks) : 0;
        v[HunterAttribute.PERCEPCION.ordinal()] =
                percent(0.6 * Math.min(1.0, s.follow / cfg.cmpRefFollow.get()) + 0.4 * s.senses / 100.0);
        return v;
    }

    private static int percent(double fraction) {
        return (int) Math.round(100.0 * Math.max(0.0, Math.min(1.0, fraction)));
    }

    // ── Veredicto ─────────────────────────────────────────────────────────────

    /** Segundos en matarlo partido por segundos en que te mata. Menos de 1 = ganas tú. */
    private static double ratio(Player me, INenCapability cap, Stats foe, float foeDefense) {
        return toKill(me, cap, foe, foeDefense, true) * Math.max(0.01, danger(me, cap, foe)) / health(me);
    }

    private static double health(Player me) { return me.getMaxHealth() + me.getAbsorptionAmount(); }

    /** Segundos en matarlo. {@code opens}: tienes el Ko listo para abrir. */
    private static double toKill(Player me, INenCapability cap, Stats foe, float foeDefense, boolean opens) {
        NenConfig cfg = NenConfig.COMMON;
        NenTier myTier = NenTier.fromLevel(cap.getHunterLevel());
        double tenOut = cfg.tenOffenseMultiplier.get();

        // Lo que le haces tú: golpes normales y un Ko cada vez que se recarga, el primero para abrir.
        double foeResist = foe.aura ? NenTier.fromLevel(foe.level).tenResistance() * foeDefense : 0.0;
        double myMult = tenOut * HunterAttributes.meleeMult(cap)
                * (foe.aura ? cfg.combatDamageTen.get() : cfg.combatDamageNoNen.get())
                * NenProgression.nenDamageScale(cap.getHunterLevel())
                * RoleAttributes.nenDamageBonus(cap) * (1.0 - foeResist);
        double weapon = me.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double ko = Math.max(weapon, myTier.koMultiplier()
                * NenImbuedItem.channelingFactor(me.getMainHandItem(), me.level().getGameTime())) * myMult;
        double koEvery = Math.max(1.0, cfg.koCooldownTicks.get() / 20.0);
        double myDps = weapon * myMult * cfg.cmpMyHits.get() + ko / koEvery;
        return Math.max(0.5, (foe.health - (opens ? ko : 0)) / Math.max(0.01, myDps));
    }

    /** Lo que te quita por segundo: golpe con tu Ten y tu armadura; el Hatsu de los mentores es magia y la ignora. */
    private static double danger(Player me, INenCapability cap, Stats foe) {
        NenConfig cfg = NenConfig.COMMON;
        double tenOut = cfg.tenOffenseMultiplier.get();
        double myResist = NenTier.fromLevel(cap.getHunterLevel()).tenResistance() * HunterAttributes.auraDefense(me, cap);
        double hit = foe.attack * (foe.aura
                ? tenOut * cfg.combatDamageTen.get() * NenProgression.nenDamageScale(foe.level) : 1.0);
        double foeDps = afterArmor(me, hit * (1.0 - myResist)) * cfg.cmpFoeHits.get();
        if (foe.hatsu > 0 && foe.castTicks > 0) foeDps += foe.hatsu * (1.0 - myResist) * 20.0 / foe.castTicks;
        return foeDps;
    }

    /**
     * El veredicto de un grupo entero, con las mismas cuentas: tardas lo que tardes en vencerlos uno detrás de otro, y mientras te pegan los
     * que sigan en pie, hasta los que caben a la vez. Por muchos que sean, tampoco entran más de dos golpes por segundo.
     */
    public static Verdict group(Player me, java.util.Collection<? extends LivingEntity> foes) { return verdictFor(groupRatio(me, foes, false)); }

    /** Cuántas veces te matarían en lo que tardas en vencerlos a todos, sin esquivar ni curarte. {@code fresh}: como si nadie los hubiera tocado. */
    public static double groupRatio(Player me, java.util.Collection<? extends LivingEntity> foes, boolean fresh) {
        NenConfig cfg = NenConfig.COMMON;
        INenCapability cap = NenCapabilityProvider.get(me);
        List<double[]> each = new ArrayList<>(); // segundos en vencerlo y lo que quita por segundo
        for (LivingEntity e : foes) {
            Stats s = fresh ? ofEntity(e).fresh() : ofEntity(e);
            each.add(new double[] {toKill(me, cap, s, 1.0F, each.isEmpty()), danger(me, cap, s)});
        }
        each.sort(java.util.Comparator.comparingDouble(e -> e[0] / Math.max(0.001, e[1]))); // primero, el que más quita por lo que cuesta
        double lost = 0;
        int most = cfg.squadClose.get() + cfg.squadRanged.get();
        for (int i = 0; i < each.size(); i++) {
            double[] left = each.subList(i, each.size()).stream().mapToDouble(e -> e[1]).sorted().toArray();
            double all = 0, top = left[left.length - 1];
            for (int j = left.length - 1; j >= Math.max(0, left.length - most); j--) all += left[j];
            if (cfg.cmpFoeHits.get() > 0) all = Math.min(all, top * Math.max(1.0, 2.0 / cfg.cmpFoeHits.get()));
            lost += each.get(i)[0] * all;
        }
        return lost / health(me);
    }

    /** Fórmula de armadura de Minecraft. */
    private static double afterArmor(Player me, double damage) {
        double armor = me.getAttributeValue(Attributes.ARMOR);
        double f = 2.0 + me.getAttributeValue(Attributes.ARMOR_TOUGHNESS) / 4.0;
        return damage * (1.0 - Math.max(armor * 0.2, Math.min(20.0, armor - damage / f)) / 25.0);
    }

    public static Verdict verdictFor(double ratio) {
        NenConfig cfg = NenConfig.COMMON;
        if (ratio < cfg.cmpEasy.get()) return Verdict.PAN_COMIDO;
        if (ratio < cfg.cmpGood.get()) return Verdict.FAVORABLE;
        if (ratio < cfg.cmpEven.get()) return Verdict.RENIDO;
        if (ratio < cfg.cmpHard.get()) return Verdict.PELIGROSO;
        return Verdict.HUYE;
    }

    // ── Ficha completa ────────────────────────────────────────────────────────

    private static RivalSheet sheet(Player me, INenCapability cap, String entity, Component name, NenType type,
                                    Stats foe, int[] hexagon, float foeDefense) {
        int[] mine = HunterAttributes.values(cap);
        int[] seen = hide(cap, hexagon);
        int worst = -1;
        int gap = 0;
        for (int i = 0; i < seen.length; i++) {
            if (seen[i] >= 0 && seen[i] - mine[i] > gap) {
                gap = seen[i] - mine[i];
                worst = i;
            }
        }
        boolean readsHealth = HunterAttributes.has(cap, HunterAttribute.PERCEPCION, 1);
        return new RivalSheet(entity, name, type, seen, readsHealth ? (float) foe.health : -1.0F, (float) foe.maxHealth,
                verdictFor(ratio(me, cap, foe, foeDefense)), worst);
    }

    /** Con poca Percepción no se leen los vértices que no se ven a simple vista. */
    private static int[] hide(INenCapability cap, int[] values) {
        int perception = HunterAttributes.value(cap, HunterAttribute.PERCEPCION);
        int[] out = values.clone();
        if (perception >= NenConfig.COMMON.cmpHiddenBelow.get()) return out;
        out[HunterAttribute.CONTROL.ordinal()] = -1;
        out[HunterAttribute.PERCEPCION.ordinal()] = -1;
        if (perception < HunterAttributes.tierValue(1)) out[HunterAttribute.AURA.ordinal()] = -1;
        return out;
    }

    /** Hexágono de un rival que está delante, sin esconder nada. */
    public static int[] values(LivingEntity foe) {
        return hexagon(ofEntity(foe));
    }

    /** Lo que se lee del Primero: no tiene tipo, no cabe en la ficha y no hay nada que comparar. */
    private static RivalSheet beyond(String entity, Component name) {
        int[] all = new int[HunterAttribute.COUNT];
        java.util.Arrays.fill(all, RivalSheet.BEYOND);
        return new RivalSheet(entity, name, null, all, -1.0F, 1.0F, Verdict.HUYE, -1);
    }

    /** Ficha de alguien que está delante. Otro jugador enseña sus atributos de verdad. */
    public static RivalSheet read(Player me, LivingEntity foe) {
        if (foe.getType() == ModWorldNpcs.EL_PRIMERO.get()) return beyond("el_primero", foe.getDisplayName());
        INenCapability cap = NenCapabilityProvider.get(me);
        if (foe instanceof WorldNpcEntity npc) FoeGrowth.meet(npc, me); // se lee como va a pelear
        INenCapability foeCap = NenCapabilityProvider.getOrNull(foe);
        Stats stats = ofEntity(foe);
        boolean player = foe instanceof Player && foeCap != null;
        NenType type = foe instanceof NenMentor m ? m.getMentorType()
                : foeCap != null && foeCap.isNenUnlocked() ? foeCap.getNenType() : null;
        return sheet(me, cap, BuiltInRegistries.ENTITY_TYPE.getKey(foe.getType()).getPath(), foe.getDisplayName(), type, stats,
                player ? HunterAttributes.values(foeCap) : hexagon(stats),
                player ? HunterAttributes.auraDefense(foe, foeCap) : foe instanceof NenMentor m && m.isBoss()
                        ? m.getAuraGuard() / NenTier.fromLevel(stats.level).tenResistance() : 1.0F);
    }

    /** Ficha de un rival del Bestiario. */
    public static RivalSheet read(Player me, Bestiary.Entry entry) {
        if ("el_primero".equals(entry.id())) return beyond(entry.id(), Component.literal(entry.display()));
        INenCapability cap = NenCapabilityProvider.get(me);
        Stats stats = ofEntry(cap, entry);
        return sheet(me, cap, entry.id(), Component.literal(entry.display()), entry.type(), stats, hexagon(stats), 1.0F);
    }

    /** Todos los rivales que conoce, en el orden del Bestiario. */
    public static List<RivalSheet> book(ServerPlayer me) {
        INenCapability cap = NenCapabilityProvider.get(me);
        List<RivalSheet> out = new ArrayList<>();
        for (Bestiary.Entry e : Bestiary.all()) {
            if (cap.getBestiaryDiscovered().contains(e.id())) out.add(read(me, e));
        }
        return out;
    }

    public static void sendBook(ServerPlayer me) {
        PacketDistributor.sendToPlayer(me, new RivalSheetsPacket(RivalSheetsPacket.BOOK, book(me)));
    }

    // ── Gyo ───────────────────────────────────────────────────────────────────

    /** Con Gyo activo: manda al HUD la ficha del rival que tiene en la mira, si hay uno. */
    public static void sendReading(ServerPlayer me, INenCapability cap) {
        Vec3 eye = me.getEyePosition();
        Vec3 look = me.getLookAngle();
        double range = READ_RANGE * HunterAttributes.perceptionMult(cap);
        LivingEntity best = null;
        double bestAim = READ_AIM;
        for (LivingEntity e : me.serverLevel().getEntitiesOfClass(LivingEntity.class,
                me.getBoundingBox().inflate(range), e -> e != me && e.isAlive() && isRival(e))) {
            double aim = e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
            if (aim > bestAim && me.hasLineOfSight(e)) {
                bestAim = aim;
                best = e;
            }
        }
        if (best != null) {
            PacketDistributor.sendToPlayer(me, new RivalSheetsPacket(best.getId(), List.of(read(me, best))));
        }
    }

    private static boolean isRival(LivingEntity e) {
        return e instanceof Enemy || e instanceof AbstractNenNpc || (e instanceof Player p && !p.isSpectator());
    }
}
