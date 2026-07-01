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
                return true;
            }
            @Override public boolean onChannelTick(ServerPlayer p, INenCapability cap, int elapsed) {
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, 3);
                com.myhunterxh.hatsu.NenBeam.cone(p.serverLevel(), p, type(), 7.0, 16.0, scaled(3.0F),
                        net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK);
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
        HatsuRegistry.register(new HatsuTechnique("dowsing_chain", NenType.CONJURER, MentorRank.PRINCIPIANTE, 10F, 200, 45F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                int count = 0;
                for (LivingEntity t : nearbyLiving(p, 32.0)) {
                    t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
                    count++;
                }
                // Pulso de péndulo: anillos concéntricos de luz que barren la zona al rastrear.
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.END_ROD, 4);
                for (int r = 1; r <= 3; r++) {
                    com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), r * 1.5,
                            net.minecraft.core.particles.ParticleTypes.END_ROD, 12 + r * 6);
                }
                p.displayClientMessage(Component.literal("Dowsing: " + count + " seres cercanos"), true);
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
                }
                com.myhunterxh.hatsu.NenFlavor.handBurst(p,
                        new com.myhunterxh.particle.AuraParticleOptions(type().getColor()), 5);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.getEyePosition(), 0.8,
                        new com.myhunterxh.particle.AuraParticleOptions(type().getColor()), 18);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("nen_whisper", NenType.SPECIALIST, MentorRank.PRINCIPIANTE, 5F, 40, 40F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                Player other = nearestOtherPlayer(p, 64.0);
                if (other instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal("[Susurro de Nen] " + p.getGameProfile().getName()), true);
                    p.displayClientMessage(Component.literal("Susurro enviado"), true);
                    // Hilo de aura del Especialista que se eleva al enviar el susurro.
                    com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.SOUL, 4);
                    return true;
                }
                p.displayClientMessage(Component.literal("Nadie cerca a quien susurrar"), true);
                return false;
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
