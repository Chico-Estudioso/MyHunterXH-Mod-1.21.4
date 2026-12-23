package com.myhunterxh.hatsu.techniques;

import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Tecnicas Hatsu de los mentores PRINCIPIANTE (fase 4.2). Se registran como subclases
 * anonimas; el sistema las expone automaticamente en entrenamiento y rueda.
 */
public final class PrincipianteHatsu {

    private PrincipianteHatsu() {}

    public static void register() {
        // ── ENHANCER (Gon) ──
        HatsuRegistry.register(new HatsuTechnique("jajanken_rock", NenType.ENHANCER, MentorRank.PRINCIPIANTE, 25F, 60, 50F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            // Jajanken: Roca — cargable. Mantener acumula aura, dano, empuje y cratere.
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                LivingEntity t = targetInFront(p, 5.0 + pct * 2.0);
                if (t == null) return false;
                // Aura del Potenciador concentrándose en el puño antes del golpe.
                com.myhunterxh.hatsu.NenFlavor.handBurst(p,
                        new com.myhunterxh.particle.AuraParticleOptions(type().getColor()), 6 + (int) (pct * 6));
                // Orbe de poder reunido en el puño, más intenso cuanto más se cargó el golpe.
                com.myhunterxh.hatsu.NenFlavor.concentrationOrb(p, type().getColor(), pct);
                float dmg = scaledCharged(4.0F * (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE), pct);
                t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), dmg);
                // Firma de impacto del Potenciador (empuje + cráter + chispa), por NenImpact.
                com.myhunterxh.hatsu.NenImpact.apply(p.serverLevel(), t.position(), type(), p, dmg);
                com.myhunterxh.hatsu.HatsuImpact.crater(p.serverLevel(), t.blockPosition(), 4 + (int) (pct * 6));
                return true;
            }
        });
        // Aura Burst: CAST_TIME — se concentra el aura durante el conjuro y estalla al completarse.
        HatsuRegistry.register(new HatsuTechnique("aura_burst", NenType.ENHANCER, MentorRank.PRINCIPIANTE, 20F, 100, 50F) {
            @Override public HatsuCastMode castMode() { return HatsuCastMode.CAST_TIME; }
            @Override public int castTimeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuCastTimeTicks.get();
            }
            @Override public void onCastTick(ServerPlayer p, INenCapability cap, int elapsed) {
                if (elapsed % 3 == 0) burst(p, p.position(), 0xFFD700, 8); // wind-up: aura concentrandose
            }
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                for (LivingEntity t : nearbyLiving(p, 5.5)) {
                    pushAway(p, t, 2.4);
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(5.0F));
                }
                burst(p, p.position(), 0xFFD700, 120);
                // Anillo de aura en expansión: la onda de choque se "ve" saliendo del Potenciador.
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 2.0,
                        new com.myhunterxh.particle.AuraParticleOptions(0xFFD700), 24);
                com.myhunterxh.hatsu.HatsuImpact.shockwave(p.serverLevel(), p.position());
                com.myhunterxh.hatsu.HatsuImpact.crater(p.serverLevel(), p.blockPosition(), 3);
                return true;
            }
        });

        // ── TRANSMUTER (Killua) ──
        HatsuRegistry.register(new HatsuTechnique("lightning_palm", NenType.TRANSMUTER, MentorRank.PRINCIPIANTE, 15F, 60, 40F) {
            @Override public com.myhunterxh.hatsu.HatsuCastMode castMode() {
                return com.myhunterxh.hatsu.HatsuCastMode.CHANNELED;
            }
            @Override public int maxChannelTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChannelMaxTicks.get();
            }
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Chispas que brotan de la palma + chorro de rayo estrecho con chispas mientras canaliza.
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, 5);
                com.myhunterxh.hatsu.NenBeam.cone(p.serverLevel(), p, type(), 7.0, 16.0, scaled(3.0F),
                        net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK);
                com.myhunterxh.entity.NenProjectile.visualBolt(p, type(), type().getColor(), null); // rayo 3D
                return true;
            }
            @Override public boolean onChannelTick(ServerPlayer p, INenCapability cap, int elapsed) {
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, 3);
                com.myhunterxh.hatsu.NenBeam.cone(p.serverLevel(), p, type(), 7.0, 16.0, scaled(3.0F),
                        net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK);
                if (elapsed % 4 == 0) { // rayo 3D intermitente mientras canaliza
                    com.myhunterxh.entity.NenProjectile.visualBolt(p, type(), type().getColor(), null);
                }
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("speed_burst", NenType.TRANSMUTER, MentorRank.PRINCIPIANTE, 15F, 200, 40F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                int dur = 200 + (int) (pct * 200);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, dur, 3));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, dur, 2));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100 + (int) (pct * 200), pct > 0.6F ? 2 : 1));
                // Descarga eléctrica del Transmutador: chispas en la palma + estela azul al acelerar.
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, 8);
                burst(p, p.position(), 0x1E90FF, 60);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 0.1, 0), 1.5,
                        net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, 16);
                com.myhunterxh.hatsu.HatsuImpact.shockwave(p.serverLevel(), p.position());
                return true;
            }
        });

        // ── EMITTER (Leorio) ──
        HatsuRegistry.register(new HatsuTechnique("nen_punch_ranged", NenType.EMITTER, MentorRank.PRINCIPIANTE, 20F, 60, 45F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                // Puno a distancia: PROYECTIL recto de aura; a plena carga traspasa un objetivo.
                float dmg = scaledCharged(8.0F, pct);
                // Aura del Emisor saliendo de la palma + estela de "puño de aura" en el proyectil.
                com.myhunterxh.hatsu.NenFlavor.handBurst(p,
                        new com.myhunterxh.particle.AuraParticleOptions(type().getColor()), 6);
                com.myhunterxh.entity.NenProjectile pr =
                        com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, 1.8F + pct * 0.6F, false);
                pr.setTrailAccent(new net.minecraft.core.particles.DustParticleOptions(type().getColor(), 1.5F));
                pr.setRenderScale(0.85F + pct * 0.7F); // más grande cuanto más se cargó
                if (pct > 0.5F) pr.setPierce(1);
                return true;
            }
        });
        // Nen Medico: CHANNELED — cura de forma sostenida al aliado cercano (o a ti) mientras se
        // mantenga pulsada, drenando aura por tick. Termina al soltar o al quedarse sin aura.
        HatsuRegistry.register(new HatsuTechnique("medical_nen", NenType.EMITTER, MentorRank.PRINCIPIANTE, 25F, 100, 45F) {
            @Override public HatsuCastMode castMode() { return HatsuCastMode.CHANNELED; }
            @Override public int maxChannelTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChannelMaxTicks.get();
            }
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return healPulse(p, 0); // pulso unico (fallback)
            }
            @Override public boolean onChannelTick(ServerPlayer p, INenCapability cap, int elapsed) {
                return healPulse(p, elapsed);
            }
            private boolean healPulse(ServerPlayer p, int elapsed) {
                Player ally = nearestOtherPlayer(p, 8.0);
                LivingEntity target = ally != null ? ally : p;
                if (target.getHealth() < target.getMaxHealth()) target.heal(0.5F);
                // Sabor curativo: aura verde sale de la mano y corazones/destellos suben por el aliado.
                if (elapsed % 4 == 0) {
                    com.myhunterxh.hatsu.NenFlavor.handBurst(p,
                            new com.myhunterxh.particle.AuraParticleOptions(0x55FF99), 3);
                    burst(p, target.position(), 0x55FF99, 6);
                    p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,
                            target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 1, 0.3, 0.4, 0.3, 0.0);
                    p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                            target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 4, 0.3, 0.5, 0.3, 0.0);
                }
                return true; // sigue canalizando mientras haya aura/tecla
            }
        });

        // ── CONJURER (Kurapika) ──
        HatsuRegistry.register(new HatsuTechnique("nen_chain", NenType.CONJURER, MentorRank.PRINCIPIANTE, 20F, 120, 45F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = targetInFront(p, 6.0);
                if (t == null) return false;
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 9));
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 3));
                t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(2.0F));
                // Cadena conjurada: atadura de partículas de la mano al objetivo, que queda inmovilizado.
                com.myhunterxh.hatsu.NenFlavor.handBurst(p,
                        new com.myhunterxh.particle.AuraParticleOptions(0x32CD32), 5);
                com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, t,
                        new net.minecraft.core.particles.DustParticleOptions(0x32CD32, 1.4F));
                burst(p, t.position(), 0x32CD32, 25);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("dowsing_chain", NenType.CONJURER, MentorRank.PRINCIPIANTE, 10F, 60, 45F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — Varita del Choque: una vara de choque conjurada. El primer impacto ancla al
                // objetivo en el sitio (inmovilizado); volver a golpear a un objetivo ya anclado lo
                // despide por los aires. Estruendo de TNT y destrucción del terreno al golpear.
                boolean anchored = com.myhunterxh.hatsu.TwoStep.isArmed(p, cap, id());
                LivingEntity t = anchored ? com.myhunterxh.hatsu.TwoStep.target(p, cap) : targetInFront(p, 6.0);
                if (t == null) {
                    if (anchored) return true; // murió en este mismo tick: se suelta y recarga
                    p.displayClientMessage(Component.translatable("hatsu.myhunterxh.two_step.no_target"), true);
                    return false;
                }
                if (anchored && p.distanceTo(t) > 8.0F) {
                    // Es un golpe de vara: hay que estar cerca. No gasta el segundo toque.
                    p.displayClientMessage(Component.translatable("hatsu.myhunterxh.two_step.get_closer"), true);
                    return false;
                }
                ServerLevel level = p.serverLevel();
                if (anchored) {
                    // Segundo golpe: lanzamiento. Lo despide hacia arriba y en la dirección de mira.
                    Vec3 dir = p.getLookAngle();
                    t.push(dir.x * 2.4, 1.4, dir.z * 2.4);
                    t.hurtMarked = true;
                    t.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    t.hurtServer(level, p.damageSources().playerAttack(p), scaled(4.0F));
                } else {
                    // Primer golpe: lo clava en el sitio mientras dure la ventana del segundo.
                    int hold = com.myhunterxh.hatsu.TwoStep.windowTicks();
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.min(120, hold), 9));
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Math.min(120, hold), 2));
                    t.hurtServer(level, p.damageSources().playerAttack(p), scaled(2.0F));
                    com.myhunterxh.hatsu.HatsuImpact.crater(level, t.blockPosition(), 5);
                    markPrimed(t);
                }
                level.playSound(null, t.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("entity.tnt.primed"),
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
                com.myhunterxh.hatsu.NenFlavor.handBurst(p,
                        new net.minecraft.core.particles.DustParticleOptions(0xB5651D, 1.4F), 5);
                burst(p, t.position(), 0xB5651D, 24);
                return true;
            }
        });

        // ── MANIPULATOR (Illumi) ──
        HatsuRegistry.register(new HatsuTechnique("needle_curse", NenType.MANIPULATOR, MentorRank.PRINCIPIANTE, 25F, 120, 50F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = targetInFront(p, 6.0);
                if (!(t instanceof Mob mob)) return false;
                Mob other = nearestOtherMob(p, mob, 16.0);
                if (other != null) mob.setTarget(other);
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1));
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
                // Aguja del Manipulador: chispa morada en la palma + estela fina que clava al objetivo.
                com.myhunterxh.hatsu.NenFlavor.handBurst(p,
                        new com.myhunterxh.particle.AuraParticleOptions(0x9B30FF), 4);
                com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, mob,
                        new net.minecraft.core.particles.DustParticleOptions(0x9B30FF, 0.9F));
                com.myhunterxh.entity.NenProjectile.needleDart(p, mob, 0x9B30FF); // dardo 3D teledirigido
                burst(p, mob.position(), 0x9B30FF, 20);
                return true;
            }
        });

        // ── SPECIALIST (Pairo) ──
        HatsuRegistry.register(new HatsuTechnique("nen_vision", NenType.SPECIALIST, MentorRank.PRINCIPIANTE, 10F, 100, 40F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — El Cristal: percepción de minerales. Toggle que resalta menas cercanas.
                boolean active = p.hasEffect(com.myhunterxh.common.registry.ModEffects.MINERAL_SENSE);
                if (active) {
                    p.removeEffect(com.myhunterxh.common.registry.ModEffects.MINERAL_SENSE);
                    p.displayClientMessage(Component.literal("§7Percepción de minerales desactivada"), true);
                } else {
                    p.addEffect(new MobEffectInstance(
                            com.myhunterxh.common.registry.ModEffects.MINERAL_SENSE, 6000, 0, false, false));
                    p.displayClientMessage(Component.literal("§6Percepción de minerales activada"), true);
                    // (Interruptor persistente: NO usa el sistema de "en espera" temporizado; su
                    // cooldown normal regula el encendido/apagado. Ver PlayerNenEvents / markPrimed.)
                }
                com.myhunterxh.hatsu.NenFlavor.handBurst(p,
                        new com.myhunterxh.particle.AuraParticleOptions(type().getColor()), 5);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.getEyePosition(), 0.8,
                        new com.myhunterxh.particle.AuraParticleOptions(type().getColor()), 18);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("nen_whisper", NenType.SPECIALIST, MentorRank.PRINCIPIANTE, 12F, 40, 40F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            // Rework — Onda de Vacío: un puñetazo a distancia. Un frente de viento comprimido viaja
            // hasta el punto de mira y estalla (7 de daño + congelación), destruyendo el terreno en
            // un radio de 7. Cargable: a más carga, más alcance (15..30).
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                ServerLevel level = p.serverLevel();
                double range = 15.0 + pct * 15.0;
                Vec3 impact = com.myhunterxh.hatsu.HatsuImpact.lookImpact(p, range);
                // Estela de viento desde el puño hasta el punto de impacto.
                Vec3 eye = p.getEyePosition();
                Vec3 step = impact.subtract(eye);
                int seg = Math.max(4, (int) (step.length()));
                for (int i = 1; i <= seg; i++) {
                    Vec3 q = eye.add(step.scale((double) i / seg));
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.SWEEP_ATTACK,
                            q.x, q.y, q.z, 1, 0.1, 0.1, 0.1, 0.0);
                }
                // Estallido: daño + congelación + viento a todo ser vivo cercano al impacto.
                float dmg = scaledCharged(7.0F, pct);
                for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(impact, impact).inflate(3.0), e -> e != p && e.isAlive())) {
                    t.hurtServer(level, p.damageSources().playerAttack(p), dmg);
                    t.setTicksFrozen(t.getTicksRequiredToFreeze() + 140); // congelación
                    Vec3 push = t.position().subtract(impact).normalize();
                    t.push(push.x * 1.2, 0.5, push.z * 1.2);
                    t.hurtMarked = true;
                }
                com.myhunterxh.hatsu.HatsuImpact.crater(level, net.minecraft.core.BlockPos.containing(impact), 7);
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION,
                        impact.x, impact.y, impact.z, 6, 1.4, 0.6, 1.4, 0.0);
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE,
                        impact.x, impact.y, impact.z, 40, 1.6, 0.8, 1.6, 0.05);
                level.playSound(null, net.minecraft.core.BlockPos.containing(impact),
                        com.myhunterxh.common.registry.ModSounds.vanilla("entity.generic.explode"),
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.9F);
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.SWEEP_ATTACK, 4);
                return true;
            }
        });
    }

    // ── Helpers ──

    private static LivingEntity targetInFront(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        LivingEntity best = null;
        double bestDist = range + 1.0;
        for (Entity e : p.level().getEntities(p, box, x -> x instanceof LivingEntity && x.isAlive())) {
            Optional<Vec3> clip = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (clip.isPresent()) {
                double d = eye.distanceTo(clip.get());
                if (d < bestDist) {
                    bestDist = d;
                    best = (LivingEntity) e;
                }
            }
        }
        return best;
    }

    private static java.util.List<LivingEntity> nearbyLiving(ServerPlayer p, double range) {
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range),
                e -> e != p && e.isAlive());
    }

    private static Player nearestOtherPlayer(ServerPlayer p, double range) {
        Player best = null;
        double bestSq = range * range;
        for (Player other : p.level().players()) {
            if (other == p) continue;
            double sq = other.distanceToSqr(p);
            if (sq <= bestSq) {
                bestSq = sq;
                best = other;
            }
        }
        return best;
    }

    private static Mob nearestOtherMob(ServerPlayer p, Mob exclude, double range) {
        Mob best = null;
        double bestSq = range * range;
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, exclude.getBoundingBox().inflate(range))) {
            if (m == exclude || !m.isAlive()) continue;
            double sq = m.distanceToSqr(exclude);
            if (sq <= bestSq) {
                bestSq = sq;
                best = m;
            }
        }
        return best;
    }

    private static void pushAway(ServerPlayer p, LivingEntity target, double strength) {
        Vec3 dir = target.position().subtract(p.position()).normalize();
        target.push(dir.x * strength, 0.4, dir.z * strength);
        target.hurtMarked = true;
    }

    private static void burst(ServerPlayer p, Vec3 pos, int rgb, int count) {
        ServerLevel level = p.serverLevel();
        DustParticleOptions dust = new DustParticleOptions(rgb, 1.2F);
        level.sendParticles(dust, pos.x, pos.y + 1.0, pos.z, count, 0.4, 0.6, 0.4, 0.01);
    }
}
