package com.myhunterxh.hatsu;

import com.myhunterxh.hatsu.Dust;
import com.myhunterxh.hatsu.element.Element;
import com.myhunterxh.hatsu.element.Elements;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Efectos de impacto <b>por tipo de Nen</b> (rework de Hatsus 3/4). Cada tipo deja una firma de
 * impacto propia: partículas del color del tipo + un efecto de área temático sobre los seres
 * cercanos + alteración del entorno. Adapta la idea de "impact particles/effects por escuela" de
 * Iron's Spells &amp; Spellbooks (semántica y clase propias). Pensado para llamarse desde el
 * proyectil de aura ({@link com.myhunterxh.entity.NenProjectile}) y desde las Hatsus.
 *
 * <ul>
 *   <li><b>Potenciador</b>: golpe físico contundente — empuje + cráter + chispa de explosión.</li>
 *   <li><b>Emisor</b>: estallido explosivo — fuego, prende a los cercanos.</li>
 *   <li><b>Transmutador</b>: elemental según su afinidad ({@link ElementAffinity}) + ralentiza.</li>
 *   <li><b>Conjurador</b>: cadenas — inmoviliza y debilita.</li>
 *   <li><b>Manipulador</b>: manipulación — confusión y desorientación.</li>
 *   <li><b>Especialista</b>: marchitamiento + revelado (glowing).</li>
 * </ul>
 */
public final class NenImpact {

    private NenImpact() {}

    /**
     * Aplica el impacto del tipo {@code type} en {@code pos}. {@code source} es el lanzador (puede
     * ser null; se usa para no golpearse a sí mismo y para leer la afinidad del Transmutador).
     * {@code power} escala radio/intensidad (típicamente el daño del golpe).
     */
    public static void apply(ServerLevel level, Vec3 pos, NenType type, ServerPlayer source, float power) {
        int color = type.getColor();
        double radius = Math.min(6.0, 2.0 + power * 0.2);

        // Estallido común del color del tipo.
        level.sendParticles(Dust.of(color, 1.6F), pos.x, pos.y, pos.z,
                Math.min(60, 20 + (int) (power * 3)), 0.4, 0.4, 0.4, 0.02);
        // Resplandor del impacto: un orbe grande central + una corona de orbes pequeños del color.
        float glowScale = 0.9F + Math.min(1.0F, power * 0.05F);
        level.sendParticles(new com.myhunterxh.particle.GlowParticleOptions(color, glowScale),
                pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(new com.myhunterxh.particle.GlowParticleOptions(color, 0.45F),
                pos.x, pos.y, pos.z, Math.min(12, 4 + (int) power), 0.45, 0.45, 0.45, 0.02);
        // Destellos que saltan del impacto: rematan el golpe con "brillitos" del color del tipo.
        level.sendParticles(new com.myhunterxh.particle.SparkParticleOptions(color, 0.5F),
                pos.x, pos.y, pos.z, Math.min(20, 8 + (int) (power * 1.5)), 0.2, 0.2, 0.2, 0.25);
        // Onda de choque: un anillo expansivo del color del tipo, con radio según la potencia.
        level.sendParticles(new com.myhunterxh.particle.WaveParticleOptions(color, (float) (2.0 + radius)),
                pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);

        List<LivingEntity> targets = Aim.near(level, pos, radius, source);
        if (source != null) {
            INenCapability cap = NenCapabilityProvider.get(source);
            Element own = Elements.of(HatsuTechnique.casting(), cap), element = own != null ? own : Elements.of(type, cap);
            for (LivingEntity t : targets) Elements.touch(source, t, element);
        }

        switch (type) {
            case ENHANCER -> {
                for (LivingEntity t : targets) push(t, pos, 1.3 + power * 0.05);
                HatsuImpact.crater(level, BlockPos.containing(pos));
                level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
                // Firma: onda de impacto en el suelo del color del tipo (golpe físico).
                groundRing(level, pos, Dust.of(color, 1.8F), Math.min(4.0, 1.5 + power * 0.1), 24);
                // Anillo expansivo tumbado en el suelo: refuerza el "slam" físico del Potenciador.
                level.sendParticles(new com.myhunterxh.particle.WaveParticleOptions(color, (float) (2.5 + power * 0.1), true),
                        pos.x, pos.y + 0.1, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
            case EMITTER -> {
                HatsuImpact.blast(level, pos);
                level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 30, 0.5, 0.5, 0.5, 0.05);
                // Firma: humo y brasas del estallido explosivo.
                level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y + 0.2, pos.z, 12, 0.4, 0.4, 0.4, 0.03);
                level.sendParticles(ParticleTypes.LAVA, pos.x, pos.y, pos.z, 6, 0.3, 0.3, 0.3, 0.0);
                for (LivingEntity t : targets) t.setRemainingFireTicks(60);
            }
            case TRANSMUTER -> {
                ElementAffinity aff = source != null
                        ? NenCapabilityProvider.get(source).getElementAffinity() : ElementAffinity.NONE;
                HatsuImpact.elementalGround(level, pos, aff != null ? aff : ElementAffinity.NONE);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 24, 0.5, 0.5, 0.5, 0.1);
                for (LivingEntity t : targets) {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                }
            }
            case CONJURER -> {
                level.sendParticles(Dust.of(color, 1.2F), pos.x, pos.y, pos.z,
                        20, 0.6, 0.6, 0.6, 0.02);
                // Firma: círculo de conjuro (anillo del color) + destellos, como cadenas ancladas.
                groundRing(level, pos, Dust.of(color, 1.3F), 2.0, 28);
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, pos.x, pos.y + 0.5, pos.z, 10, 0.5, 0.5, 0.5, 0.0);
                for (LivingEntity t : targets) {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 5));
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
                }
            }
            case MANIPULATOR -> {
                level.sendParticles(ParticleTypes.WITCH, pos.x, pos.y, pos.z, 24, 0.6, 0.6, 0.6, 0.05);
                // Firma: almas/voluntad arrebatada (control mental).
                level.sendParticles(ParticleTypes.SOUL, pos.x, pos.y + 0.5, pos.z, 8, 0.4, 0.5, 0.4, 0.02);
                for (LivingEntity t : targets) {
                    t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                }
            }
            case SPECIALIST -> {
                level.sendParticles(Dust.of(color, 1.4F), pos.x, pos.y, pos.z,
                        28, 0.6, 0.6, 0.6, 0.05);
                // Firma: marchitamiento etéreo — fuego de alma y partículas de marchitez.
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y + 0.4, pos.z, 10, 0.5, 0.5, 0.5, 0.02);
                for (LivingEntity t : targets) {
                    t.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
                    t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
                }
            }
            default -> HatsuImpact.shockwave(level, pos); // UNKNOWN u otros: onda neutra
        }
    }

    private static void push(LivingEntity t, Vec3 from, double strength) {
        Vec3 dir = t.position().subtract(from).normalize();
        t.push(dir.x * strength, 0.4, dir.z * strength);
        t.hurtMarked = true;
    }

    /** Anillo horizontal de partículas a ras de suelo: firma de impacto en el terreno. */
    private static void groundRing(ServerLevel level, Vec3 center, net.minecraft.core.particles.ParticleOptions particle,
                                   double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = (Math.PI * 2.0 * i) / points;
            double x = center.x + Math.cos(a) * radius;
            double z = center.z + Math.sin(a) * radius;
            level.sendParticles(particle, x, center.y + 0.1, z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }
}
