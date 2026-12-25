package com.myhunterxh.nen.system;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Atributos del Cazador: cuánto vale cada uno, cómo se entrenan y qué dan. Único sitio con estas reglas.
 *
 * <p>Valor (0-100) = entrenado (hasta 60, sale del esfuerzo acumulado) + puntos repartidos (hasta 40). Los puntos
 * ganados no se guardan sumando: se <b>calculan</b> de nivel, entrenamiento, logros y jefes, así no hay forma de
 * cobrarlos dos veces. Los enemigos no tienen atributos: todos los efectos con valor 0 son neutros.</p>
 */
public final class HunterAttributes {

    private HunterAttributes() {}

    private static final ResourceLocation HEALTH_ID = MyHunterXH.id("attr_health");
    private static final ResourceLocation FRAGILE_ID = MyHunterXH.id("oath_fragile");
    private static final ResourceLocation BURN_ID = MyHunterXH.id("eyes_burn");
    private static final ResourceLocation SPEED_ID = MyHunterXH.id("attr_speed");
    private static final ResourceLocation ATTACK_SPEED_ID = MyHunterXH.id("attr_attack_speed");
    private static final ResourceLocation STEADY_ID = MyHunterXH.id("attr_knockback");
    private static final ResourceLocation FALL_ID = MyHunterXH.id("attr_safe_fall");

    private static NenConfig cfg() { return NenConfig.COMMON; }

    // ── Valores ───────────────────────────────────────────────────────────────

    /** Lo entrenado con {@code effort}: el punto n cuesta n veces el coste base. */
    public static int trainedFor(int effort) {
        if (effort <= 0) return 0;
        double units = effort / (double) cfg().attrEffortCost.get();
        int n = (int) Math.floor((Math.sqrt(1.0 + 8.0 * units) - 1.0) / 2.0 + 1.0E-9);
        return Math.min(cfg().attrTrainedMax.get(), n);
    }

    /** Esfuerzo total necesario para llegar a {@code trained}. Inversa de {@link #trainedFor}. */
    public static int effortFor(int trained) {
        return cfg().attrEffortCost.get() * trained * (trained + 1) / 2;
    }

    public static int trained(INenCapability cap, HunterAttribute a) {
        return trainedFor(cap.getAttributeEffort(a));
    }

    public static int points(INenCapability cap, HunterAttribute a) {
        return Math.min(cfg().attrPointsMax.get(), cap.getAttributePoints(a));
    }

    public static int value(INenCapability cap, HunterAttribute a) {
        return Math.min(100, trained(cap, a) + points(cap, a));
    }

    public static int[] values(INenCapability cap) {
        int[] out = new int[HunterAttribute.COUNT];
        for (HunterAttribute a : HunterAttribute.values()) out[a.ordinal()] = value(cap, a);
        return out;
    }

    /** Suma de los seis: el "Poder" de la Tarjeta. */
    public static int power(INenCapability cap) {
        int sum = 0;
        for (int v : values(cap)) sum += v;
        return sum;
    }

    private static float frac(INenCapability cap, HunterAttribute a) {
        return value(cap, a) / 100.0F;
    }

    /** Valor que abre el tramo 1, 2 o 3. */
    public static int tierValue(int tier) {
        return switch (tier) {
            case 1 -> cfg().attrTier1.get();
            case 2 -> cfg().attrTier2.get();
            default -> cfg().attrTier3.get();
        };
    }

    /** True si tiene la mini bonificación de ese tramo. */
    public static boolean has(INenCapability cap, HunterAttribute a, int tier) {
        return cap != null && value(cap, a) >= tierValue(tier);
    }

    // ── Puntos para repartir ──────────────────────────────────────────────────

    /** Puntos ganados hasta ahora: nivel, entrenamiento, logros de Nen, jefes de Greed Island y estudios de caza. */
    public static int pointsEarnedNow(INenCapability cap) {
        int total = cap.getHunterLevel() / cfg().attrLevelsPerPoint.get();
        for (HunterAttribute a : HunterAttribute.values()) {
            total += trained(cap, a) / cfg().attrTrainedPerPoint.get();
        }
        total += cap.getCompletedAchievements().size();
        for (var boss : Bosses.ordered()) {
            if (cap.hasDefeatedBoss(boss.id())) total++;
        }
        return total + cap.hunt().rewards(cfg().huntStudiesPerReward.get());
    }

    public static int pointsFree(INenCapability cap) {
        int spent = 0;
        for (HunterAttribute a : HunterAttribute.values()) spent += cap.getAttributePoints(a);
        return Math.max(0, cap.getAttributePointsEarned() - spent);
    }

    /** Pone un punto en {@code a}. False si no quedan o el atributo ya está lleno. */
    public static boolean spend(ServerPlayer player, INenCapability cap, HunterAttribute a) {
        if (!cap.isNenUnlocked() || pointsFree(cap) <= 0 || cap.getAttributePoints(a) >= cfg().attrPointsMax.get()) {
            return false;
        }
        int before = value(cap, a);
        cap.setAttributePoints(a, cap.getAttributePoints(a) + 1);
        announceTiers(player, cap, a, before);
        NenProgression.recalculate(cap);
        apply(player, cap);
        return true;
    }

    /** Actualiza los puntos ganados y avisa si hay nuevos. True si cambió. */
    public static boolean refreshPoints(ServerPlayer player, INenCapability cap) {
        int now = pointsEarnedNow(cap);
        int gained = now - cap.getAttributePointsEarned();
        if (gained == 0) return false;
        cap.setAttributePointsEarned(now);
        if (gained > 0) {
            player.displayClientMessage(Component.translatable("attribute.myhunterxh.points_gained", gained), false);
        }
        return true;
    }

    // ── Entrenar ──────────────────────────────────────────────────────────────

    /** Suma esfuerzo a un atributo, dentro del tope diario y del máximo entrenable. */
    public static void train(ServerPlayer player, INenCapability cap, HunterAttribute a, int effort) {
        if (effort <= 0 || !cap.isNenUnlocked()) return;
        long day = player.serverLevel().getDayTime() / 24000L;
        if (cap.getAttributeDay() != day) {
            cap.setAttributeDay(day);
            for (HunterAttribute each : HunterAttribute.values()) cap.setAttributeEffortToday(each, 0);
        }
        int before = trained(cap, a);
        int valueBefore = value(cap, a);
        if (addEffort(cap, a, com.myhunterxh.quimera.Preps.effort(cap, effort)) <= 0) return;
        if (trained(cap, a) > before) {
            player.displayClientMessage(Component.translatable("attribute.myhunterxh.up",
                    Component.translatable(a.key()), value(cap, a)), true);
            announceTiers(player, cap, a, valueBefore);
            refreshPoints(player, cap);
            NenProgression.recalculate(cap);
            apply(player, cap);
        }
    }

    /** La parte sin jugador de {@link #train}: aplica los topes y devuelve lo que entró de verdad. */
    public static int addEffort(INenCapability cap, HunterAttribute a, int effort) {
        int leftToday = cfg().attrEffortDailyCap.get() - cap.getAttributeEffortToday(a);
        int leftTotal = effortFor(cfg().attrTrainedMax.get()) - cap.getAttributeEffort(a);
        int gain = Math.min(effort, Math.min(leftToday, leftTotal));
        if (gain <= 0) return 0;
        cap.setAttributeEffort(a, cap.getAttributeEffort(a) + gain);
        cap.setAttributeEffortToday(a, cap.getAttributeEffortToday(a) + gain);
        return gain;
    }

    /** Esfuerzo que se gana de una vez (entrenamientos de la isla). No cuenta para el tope diario. */
    public static void award(ServerPlayer player, INenCapability cap, HunterAttribute a, int effort) {
        int before = value(cap, a);
        cap.setAttributeEffort(a, Math.max(cap.getAttributeEffort(a),
                Math.min(effortFor(cfg().attrTrainedMax.get()), cap.getAttributeEffort(a) + effort)));
        announceTiers(player, cap, a, before);
        refreshPoints(player, cap);
        NenProgression.recalculate(cap);
        apply(player, cap);
    }

    private static void announceTiers(ServerPlayer player, INenCapability cap, HunterAttribute a, int before) {
        int now = value(cap, a);
        for (int tier = 1; tier <= 3; tier++) {
            int need = tierValue(tier);
            if (before >= need || now < need) continue;
            player.displayClientMessage(Component.translatable("attribute.myhunterxh.bonus_unlocked",
                    Component.translatable(a.key()), need, Component.translatable(a.bonusKey(tier))), false);
            player.level().playSound(null, player.blockPosition(),
                    ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.7F, 1.2F);
        }
    }

    /** Un Hatsu lanzado del todo (no el primer toque de los de dos): entrena Control, y Aura según lo gastado. */
    public static void onHatsuCast(ServerPlayer player, INenCapability cap, float auraSpent) {
        train(player, cap, HunterAttribute.CONTROL, cfg().attrEffortHatsu.get());
        train(player, cap, HunterAttribute.AURA,
                Math.round(auraSpent * cfg().attrEffortAuraSpent.get().floatValue()));
    }

    // ── Efectos ───────────────────────────────────────────────────────────────

    /** Fuerza: multiplicador de daño cuerpo a cuerpo y Ko. */
    public static float meleeMult(INenCapability cap) {
        return 1.0F + cfg().attrStrengthDamage.get().floatValue() * frac(cap, HunterAttribute.FUERZA);
    }

    /**
     * Resistencia: parte de la defensa de Ten/Ken que aprovecha el jugador (0,55 sin entrenar, 1 al máximo). Los
     * enemigos la aprovechan entera: su aguante ya sale de su nivel.
     */
    public static float auraDefense(LivingEntity target, INenCapability cap) {
        return auraDefense(target, cap, 0.0F);
    }

    /** {@code guard}: 0 en Ten, 1 en Ken, que aprovecha mucho más incluso sin entrenar. */
    public static float auraDefense(LivingEntity target, INenCapability cap, float guard) {
        if (!(target instanceof Player)) return 1.0F;
        float ten = cfg().attrEnduranceFloor.get().floatValue(), ken = cfg().attrEnduranceFloorKen.get().floatValue();
        float floor = ten + (ken - ten) * guard;
        return floor + (1.0F - floor) * frac(cap, HunterAttribute.RESISTENCIA);
    }

    /** Aura: multiplicador del aura máxima. */
    public static float maxAuraMult(INenCapability cap) {
        return 1.0F + cfg().attrAuraMax.get().floatValue() * frac(cap, HunterAttribute.AURA);
    }

    /** Multiplicador del coste de cualquier técnica: Control y, con los nodos abiertos, el Ojo de Aura. */
    public static float costMult(INenCapability cap) {
        return (1.0F - cfg().attrControlCost.get().floatValue() * frac(cap, HunterAttribute.CONTROL))
                * AuraEye.costMult(cap);
    }

    /** Control para un Hatsu: además, con el segundo tramo, uno de cada cinco sale a mitad de precio. */
    public static float hatsuCostMult(INenCapability cap) {
        return isNextTechniqueCheap(cap) ? costMult(cap) * cfg().attrCheapFactor.get().floatValue() : costMult(cap);
    }

    /** True si al siguiente Hatsu le toca la rebaja. Se cuenta con los usos ya guardados. */
    public static boolean isNextTechniqueCheap(INenCapability cap) {
        if (!has(cap, HunterAttribute.CONTROL, 2)) return false;
        int every = cfg().attrCheapEvery.get();
        int uses = 0;
        for (int n : cap.getAbilityUsage().values()) uses += n;
        return uses % every == every - 1;
    }

    /** Control: multiplicador de la regeneración de aura. */
    public static float regenMult(INenCapability cap) {
        return 1.0F + cfg().attrControlRegen.get().floatValue() * frac(cap, HunterAttribute.CONTROL);
    }

    /** Percepción: multiplicador del radio de En y de la duración de Gyo. */
    public static float perceptionMult(INenCapability cap) {
        return 1.0F + cfg().attrPerceptionRange.get().floatValue() * frac(cap, HunterAttribute.PERCEPCION);
    }

    /** Pone los modificadores de atributo de Minecraft. Barato si nada cambió: se llama a menudo. */
    public static void apply(LivingEntity e, INenCapability cap) {
        boolean on = cap != null && cap.isNenUnlocked();
        double end = on ? frac(cap, HunterAttribute.RESISTENCIA) : 0;
        double agi = on ? frac(cap, HunterAttribute.AGILIDAD) : 0;
        set(e, Attributes.MAX_HEALTH, HEALTH_ID, cfg().attrEnduranceHealth.get() * end,
                AttributeModifier.Operation.ADD_VALUE);
        set(e, Attributes.MAX_HEALTH, FRAGILE_ID,
                on && cap.innate().has(com.myhunterxh.nen.innate.InnateOath.FRAGIL) ? -cfg().oathFragile.get() : 0.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(e, Attributes.MAX_HEALTH, BURN_ID, on ? -cap.innate().burn() / 100.0 : 0.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(e, Attributes.MOVEMENT_SPEED, SPEED_ID, cfg().attrAgilitySpeed.get() * agi,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(e, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID, cfg().attrAgilityAttackSpeed.get() * agi,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(e, Attributes.KNOCKBACK_RESISTANCE, STEADY_ID,
                on && has(cap, HunterAttribute.RESISTENCIA, 1) ? cfg().attrSteady.get() : 0.0,
                AttributeModifier.Operation.ADD_VALUE);
        set(e, Attributes.SAFE_FALL_DISTANCE, FALL_ID,
                on && has(cap, HunterAttribute.AGILIDAD, 1) ? cfg().attrSafeFall.get() : 0.0,
                AttributeModifier.Operation.ADD_VALUE);
    }

    private static void set(LivingEntity e, Holder<Attribute> attr, ResourceLocation id, double amount,
                            AttributeModifier.Operation op) {
        AttributeInstance inst = e.getAttribute(attr);
        if (inst == null) return;
        AttributeModifier old = inst.getModifier(id);
        if (old == null ? amount == 0.0 : Math.abs(old.amount() - amount) < 1.0E-6) return;
        if (old != null) inst.removeModifier(id);
        if (amount != 0.0) inst.addPermanentModifier(new AttributeModifier(id, amount, op));
    }

    // ── Red ───────────────────────────────────────────────────────────────────

    /** Esfuerzo, puntos y esfuerzo de hoy de cada atributo, y al final los puntos ganados. */
    public static List<Integer> pack(INenCapability cap) {
        List<Integer> out = new ArrayList<>(HunterAttribute.COUNT * 3 + 1);
        for (HunterAttribute a : HunterAttribute.values()) {
            out.add(cap.getAttributeEffort(a));
            out.add(cap.getAttributePoints(a));
            out.add(cap.getAttributeEffortToday(a));
        }
        out.add(cap.getAttributePointsEarned());
        return out;
    }

    public static void unpack(INenCapability cap, List<Integer> data) {
        if (data.size() != HunterAttribute.COUNT * 3 + 1) return;
        int i = 0;
        for (HunterAttribute a : HunterAttribute.values()) {
            cap.setAttributeEffort(a, data.get(i++));
            cap.setAttributePoints(a, data.get(i++));
            cap.setAttributeEffortToday(a, data.get(i++));
        }
        cap.setAttributePointsEarned(data.get(i));
    }
}
