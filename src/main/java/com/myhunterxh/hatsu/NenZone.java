package com.myhunterxh.hatsu;

import com.myhunterxh.hatsu.Dust;
import com.myhunterxh.hatsu.element.Element;
import com.myhunterxh.hatsu.element.Elements;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.mau.MauEffects;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * <b>Zona de aura persistente</b>: un área que permanece en el suelo unos segundos y aplica un
 * efecto temático cada cierto intervalo, con partículas ambientales del color del tipo de Nen.
 * Reutiliza el bucle de efectos temporizados del servidor ({@link MauEffects.Active}). Adapta los
 * arquetipos de "área que queda" de Iron's Spells (muro de fuego, ventisca, nube, agujero negro);
 * reimplementación propia, sin copiar código ni recursos.
 */
public final class NenZone implements MauEffects.Active {

    public enum Kind {
        FIRE(Element.FUEGO), FROST(Element.HIELO), POISON(Element.VENENO), VOID(null);

        private final Element element;

        Kind(Element element) { this.element = element; }

        /** De qué está hecha, o null. */
        public Element element() { return element; }
    }

    private final ServerLevel level;
    private final Vec3 center;
    private final double radius;
    private final int interval;
    private final int color;
    private final UUID ownerId;
    private final Kind kind;
    private final float damage;
    private int ticksLeft;
    private int age = 0;

    private final String technique = HatsuTechnique.casting(); // de qué Hatsu salió

    private NenZone(ServerLevel level, Vec3 center, double radius, int durationTicks, int interval,
                    int color, UUID ownerId, Kind kind, float damage) {
        this.level = level;
        this.center = center;
        this.radius = radius;
        this.ticksLeft = durationTicks;
        this.interval = Math.max(1, interval);
        this.color = color;
        this.ownerId = ownerId;
        this.kind = kind;
        this.damage = damage;
    }

    /** Crea y registra una zona persistente en el bucle de efectos del servidor. */
    public static void spawn(ServerLevel level, Vec3 center, double radius, int durationTicks,
                             int interval, NenType type, ServerPlayer owner, Kind kind, float damage) {
        MauEffects.add(new NenZone(level, center, radius, durationTicks, interval, type.getColor(),
                owner != null ? owner.getUUID() : null, kind, damage));
    }

    @Override
    public boolean tick() {
        age++;
        ticksLeft--;
        ambient();
        if (age % interval == 0) applyEffect();
        return ticksLeft > 0;
    }

    private void ambient() {
        level.sendParticles(Dust.of(color, 1.3F),
                center.x, center.y + 0.3, center.z, 12, radius * 0.6, 0.2, radius * 0.6, 0.01);
        ParticleOptions accent = switch (kind) {
            case FIRE -> ParticleTypes.FLAME;
            case FROST -> ParticleTypes.SNOWFLAKE;
            case POISON -> ParticleTypes.WITCH;
            case VOID -> ParticleTypes.PORTAL;
        };
        level.sendParticles(accent, center.x, center.y + 0.4, center.z, 10, radius * 0.6, 0.3, radius * 0.6, 0.02);
    }

    private void applyEffect() {
        Player ownerP = ownerId != null ? level.getPlayerByUUID(ownerId) : null;
        DamageSource src = ownerP != null
                ? ownerP.damageSources().playerAttack(ownerP) : level.damageSources().magic();
        HatsuTechnique.asHatsu(technique, () -> Aim.near(level, center, radius, ownerP).forEach(t -> {
            touch(t, src);
            if (Elements.of(technique, null) == null && ownerP instanceof ServerPlayer p) Elements.touch(p, t, kind.element); // las del Creador
        }));
    }

    private void touch(LivingEntity t, DamageSource src) {
        t.invulnerableTime = 0; // su pulso cuenta aunque acabe de recibir otro golpe
        switch (kind) {
            case FIRE -> {
                t.hurt(src, damage);
                t.setRemainingFireTicks(60);
            }
            case FROST -> {
                t.hurt(src, damage * 0.5F);
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, interval + 20, 3));
                t.setTicksFrozen(t.getTicksFrozen() + 80);
            }
            case POISON -> {
                t.hurt(src, damage * 0.5F);
                t.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
            }
            case VOID -> {
                Vec3 dir = center.subtract(t.position());
                double d = dir.length();
                if (d > 0.4) {
                    Vec3 v = dir.scale(0.5 / d);
                    t.push(v.x, 0.05, v.z);
                    t.hurtMarked = true;
                }
                t.hurt(src, damage);
            }
        }
    }
}
