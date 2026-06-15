package com.myhunterxh.hatsu.techniques;

import com.myhunterxh.common.registry.ModCapabilities;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Tecnicas Hatsu de los mentores MAESTRO (fase 4.4). */
public final class MaestroHatsu {

    private MaestroHatsu() {}

    public static void register() {
        // ── ENHANCER (Uvogin) ──
        HatsuRegistry.register(new HatsuTechnique("big_bang_impact", NenType.ENHANCER, MentorRank.MAESTRO, 45F, 240, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            // Big Bang Impact — cargable: mantener amplia radio, dano y empuje.
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                // Golpe al suelo devastador — radio extendido, doble onda
                double radius = 10.0 + pct * 4.0;
                for (LivingEntity t : nearbyLiving(p, radius)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaledCharged(18.0F, pct));
                    pushAway(p, t, 2.5 + pct * 1.5);
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
                }
                burst(p, p.position(), 0xFFD700, 140 + (int) (pct * 80));
                com.myhunterxh.hatsu.HatsuImpact.shockwave(p.serverLevel(), p.position());
                com.myhunterxh.hatsu.HatsuImpact.blast(p.serverLevel(), p.position());
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("skin_fortification", NenType.ENHANCER, MentorRank.MAESTRO, 30F, 300, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                int dur = 300 + (int) (pct * 400);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, dur, pct > 0.7F ? 3 : 2));
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, dur, pct > 0.7F ? 3 : 2));
                burst(p, p.position(), 0xFFD700, 30);
                return true;
            }
        });

        // ── TRANSMUTER (Silva) ──
        HatsuRegistry.register(new HatsuTechnique("double_orb", NenType.TRANSMUTER, MentorRank.MAESTRO, 40F, 200, 110F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Dos orbes teledirigidos que buscan enemigos; impacto elemental por su afinidad.
                for (int i = 0; i < 2; i++) {
                    com.myhunterxh.entity.NenProjectile pr =
                            com.myhunterxh.entity.NenProjectile.shoot(p, type(), scaled(12.0F), 1.5F, false);
                    pr.setHoming(true);
                    pr.setDeltaMovement(p.getLookAngle().add(
                            (p.getRandom().nextDouble() - 0.5) * 0.35,
                            (p.getRandom().nextDouble() - 0.5) * 0.2,
                            (p.getRandom().nextDouble() - 0.5) * 0.35).normalize().scale(1.5));
                }
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("rhythm_echo", NenType.TRANSMUTER, MentorRank.MAESTRO, 25F, 200, 110F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(10.0))) {
                    if (m.getTarget() == p) m.setTarget(null);
                    m.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                }
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1));
                burst(p, p.position(), 0x1E90FF, 30);
                return true;
            }
        });

        // ── EMITTER (Meruem) ──
        HatsuRegistry.register(new HatsuTechnique("aura_radiation", NenType.EMITTER, MentorRank.MAESTRO, 40F, 160, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                for (LivingEntity t : nearbyLiving(p, 5.0 + pct * 4.0)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaledCharged(8.0F, pct));
                }
                burst(p, p.position(), 0xFF2020, 60 + (int) (pct * 60));
                com.myhunterxh.hatsu.HatsuImpact.shockwave(p.serverLevel(), p.position());
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("nen_absorption", NenType.EMITTER, MentorRank.MAESTRO, 20F, 200, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = targetInFront(p, 12.0);
                if (t == null) return false;
                INenCapability tc = t.getData(ModCapabilities.NEN);
                if (tc != null && tc.isNenUnlocked()) {
                    float drained = tc.getCurrentAura() * 0.3F;
                    tc.setCurrentAura(tc.getCurrentAura() - drained);
                    cap.addAura(drained);
                    if (t instanceof ServerPlayer sp) com.myhunterxh.nen.capability.NenCapabilityProvider.sync(sp);
                }
                t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(4.0F));
                burst(p, t.position(), 0xFF2020, 25);
                return true;
            }
        });

        // ── CONJURER (Neferpitou) ──
        HatsuRegistry.register(new HatsuTechnique("doctor_blythe", NenType.CONJURER, MentorRank.MAESTRO, 35F, 240, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                float heal = 6.0F * (1.0F + pct * 1.5F);
                int dur = 200 + (int) (pct * 200);
                double range = 64.0 + pct * 64.0; // distancia^2; mas carga, mas alcance al equipo
                p.heal(heal);
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, dur, pct > 0.6F ? 2 : 1));
                for (Player ally : p.level().players()) {
                    if (ally != p && ally.distanceToSqr(p) <= range) {
                        ally.heal(heal);
                        ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, dur, pct > 0.6F ? 2 : 1));
                    }
                }
                burst(p, p.position(), 0x32CD32, 40);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("terpsichora", NenType.CONJURER, MentorRank.MAESTRO, 50F, 300, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 2));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 1));
                p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 160, 1));
                burst(p, p.position(), 0x32CD32, 40);
                return true;
            }
        });

        // ── MANIPULATOR (Morel) ──
        HatsuRegistry.register(new HatsuTechnique("deep_purple", NenType.MANIPULATOR, MentorRank.MAESTRO, 40F, 240, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Telequinesis: arrastra a los seres hacia un punto delante y los confunde.
                com.myhunterxh.hatsu.NenControl.pull(p.serverLevel(),
                        p.getEyePosition().add(p.getLookAngle().scale(5)), 6.0, 1.0, p, type().getColor());
                for (LivingEntity t : nearbyLiving(p, 8.0)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(6.0F));
                    t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
                }
                burst(p, p.position(), type().getColor(), 60);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("smoky_jail", NenType.MANIPULATOR, MentorRank.MAESTRO, 30F, 240, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Cárcel de humo: enraíza/atrapa a los seres cercanos durante un buen rato.
                com.myhunterxh.hatsu.NenControl.ensnare(p.serverLevel(), p.position(), 5.0, 400, p, type().getColor());
                burst(p, p.position(), type().getColor(), 40);
                return true;
            }
        });

        // ── SPECIALIST (Ging) ──
        HatsuRegistry.register(new HatsuTechnique("nen_copy", NenType.SPECIALIST, MentorRank.MAESTRO, 30F, 300, 150F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Nen Copy: mimetiza y relanza GRATIS tu última técnica Hatsu.
                String last = cap.getLastHatsu();
                if (last == null || last.isEmpty() || "nen_copy".equals(last)) {
                    p.displayClientMessage(Component.literal("§dNen Copy: aún no hay técnica que copiar."), true);
                    return false;
                }
                com.myhunterxh.hatsu.HatsuTechnique copied = com.myhunterxh.hatsu.HatsuRegistry.get(last);
                if (copied == null) {
                    p.displayClientMessage(Component.literal("§dNen Copy: técnica desconocida."), true);
                    return false;
                }
                p.displayClientMessage(Component.literal("§d✦ Nen Copy: §f"
                        + Component.translatable("hatsu.myhunterxh." + last).getString()), true);
                burst(p, p.position(), 0xFF69B4, 40);
                return copied.execute(p, cap);
            }
        });
        HatsuRegistry.register(new HatsuTechnique("aura_reading", NenType.SPECIALIST, MentorRank.MAESTRO, 10F, 100, 150F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = targetInFront(p, 32.0);
                if (t == null) return false;
                INenCapability tc = t.getData(ModCapabilities.NEN);
                if (tc != null && tc.isNenUnlocked()) {
                    p.displayClientMessage(Component.literal(t.getName().getString() + ": "
                            + tc.getNenType().getDisplayName() + " · Nivel " + tc.getHunterLevel()
                            + " · Aura " + (int) tc.getCurrentAura() + "/" + (int) tc.getMaxAura()), true);
                } else {
                    p.displayClientMessage(Component.literal(t.getName().getString() + ": sin Nen"), true);
                }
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

    private static void pushAway(ServerPlayer p, LivingEntity target, double strength) {
        Vec3 dir = target.position().subtract(p.position()).normalize();
        target.push(dir.x * strength, 0.4, dir.z * strength);
        target.hurtMarked = true;
    }

    private static void burst(ServerPlayer p, Vec3 pos, int rgb, int count) {
        ServerLevel level = p.serverLevel();
        DustParticleOptions dust = new DustParticleOptions(rgb, 1.2F);
        level.sendParticles(dust, pos.x, pos.y + 1.0, pos.z, count, 0.5, 0.7, 0.5, 0.02);
    }
}
