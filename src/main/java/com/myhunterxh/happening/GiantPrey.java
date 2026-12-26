package com.myhunterxh.happening;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.ai.TemperGoal;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Un animal corriente al que se le ha despertado el aura: enorme, con genio y a la altura de quien lo encuentra. */
final class GiantPrey extends Happening {

    /** En sus datos: el nivel con el que pelea, que es el que cuenta para la nota de sus piezas. */
    private static final String LEVEL = "HappeningLevel";

    record Beast(EntityType<? extends PathfinderMob> type, double scale) {}

    /** Todos se despiezan: están en {@code PreyBook}. */
    static final List<Beast> BEASTS = List.of(new Beast(EntityType.PIG, 2.4), new Beast(EntityType.COW, 2.0), new Beast(EntityType.WOLF, 2.6),
            new Beast(EntityType.SPIDER, 2.0), new Beast(EntityType.POLAR_BEAR, 1.7), new Beast(EntityType.RAVAGER, 1.4));

    private @Nullable Mob beast;
    private final Beast which;

    GiantPrey(ServerLevel level, BlockPos at, boolean exact, Collection<UUID> takers) {
        super(HappeningKind.PREY, level, at, exact, takers);
        which = BEASTS.get(level.random.nextInt(BEASTS.size()));
    }

    @Override
    protected void appear(ServerPlayer near) {
        PathfinderMob m = place(which.type, Vec3.atBottomCenterOf(at));
        beast = m;
        if (m == null) return;
        tune(m, which.scale, Math.clamp(NenCapabilityProvider.get(near).getHunterLevel(), 1, 100));
        level.playSound(null, at, ModSounds.vanilla("entity.ravager.roar"), SoundSource.HOSTILE, 2.0F, 0.7F);
    }

    /** Lo hace enorme, le da su fuerza y le cambia la cabeza: ya no huye ni pasta. */
    static void tune(PathfinderMob m, double scale, int level) { tune(m, scale, level, 1.0); }

    /** {@code part}: qué parte de la vida y del golpe de una de verdad tiene. */
    static void tune(PathfinderMob m, double scale, int level, double part) {
        NenConfig c = NenConfig.COMMON;
        base(m, Attributes.SCALE, scale);
        base(m, Attributes.MAX_HEALTH, (c.alphaHealth.get() + c.alphaHealthPerLevel.get() * level) * c.happenPreyHealth.get() * part);
        base(m, Attributes.MOVEMENT_SPEED, 0.3);
        base(m, Attributes.KNOCKBACK_RESISTANCE, 0.85);
        base(m, Attributes.STEP_HEIGHT, 1.1);
        base(m, Attributes.FOLLOW_RANGE, 24);
        m.setHealth(m.getMaxHealth());
        m.getPersistentData().putInt(LEVEL, level);
        if (part >= 1) m.setCustomName(HappeningKind.tr("prey.name", m.getType().getDescription()));
        m.setCustomNameVisible(part >= 1);

        INenCapability cap = NenCapabilityProvider.get(m);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.ENHANCER);
        cap.setHunterXP(NenProgression.xpForLevel(level));
        NenProgression.recalculate(cap);
        cap.setNenActivated(true);
        cap.setActiveTechnique(NenTechnique.TEN);
        cap.setCurrentAura(cap.getMaxAura());

        m.goalSelector.removeAllGoals(g -> true);
        m.targetSelector.removeAllGoals(g -> true);
        m.goalSelector.addGoal(0, new FloatGoal(m));
        m.goalSelector.addGoal(1, new TemperGoal(m, (float) (damage(level) * part)));
        m.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(m, 0.6));
        m.goalSelector.addGoal(7, new LookAtPlayerGoal(m, Player.class, 12.0F));
        m.goalSelector.addGoal(8, new RandomLookAroundGoal(m));
        m.targetSelector.addGoal(1, new HurtByTargetGoal(m));
        m.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(m, Player.class, true));
    }

    static float damage(int level) {
        NenConfig c = NenConfig.COMMON;
        return (float) ((c.alphaDamage.get() + c.alphaDamagePerLevel.get() * level) * c.happenPreyDamage.get());
    }

    private static void base(LivingEntity e, Holder<Attribute> attribute, double value) {
        AttributeInstance at = e.getAttribute(attribute);
        if (at != null) at.setBaseValue(value);
    }

    /** Nivel con el que pelea una presa enorme, o 0 si no lo es. */
    static int levelOf(Entity e) { return e.getPersistentData().getInt(LEVEL); }

    @Override
    protected @Nullable Boolean check() { return beast == null ? Boolean.FALSE : beast.isAlive() ? null : Boolean.TRUE; }
}
