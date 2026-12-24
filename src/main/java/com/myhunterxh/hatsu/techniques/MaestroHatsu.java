package com.myhunterxh.hatsu.techniques;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.entity.SmokeSoldierEntity;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuImpact;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.hatsu.NenFlavor;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.mau.MauEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Tecnicas Hatsu de los mentores MAESTRO (fase 4.4). */
public final class MaestroHatsu {

    private MaestroHatsu() {}

    public static void register() {
        // ── ENHANCER (Uvogin) ──
        HatsuRegistry.register(new HatsuTechnique("big_bang_impact", NenType.ENHANCER, MentorRank.MAESTRO, 85F, 240, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            // Big Bang Impact — cargable: mantener amplia radio, dano y empuje.
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                // Golpe al suelo devastador — radio extendido, doble onda
                // Aura del Potenciador acumulándose en el puño + anillo de choque en expansión.
                cast(p, aura(0xFFD700), 10 + (int) (pct * 10));
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 0.2, 0),
                        3.0 + pct * 2.0, aura(0xFFD700), 30);
                double radius = 10.0 + pct * 4.0;
                for (LivingEntity t : Aim.near(p, radius)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaledCharged(30.0F, pct));
                    pushAway(p, t, 2.5 + pct * 1.5);
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
                }
                burst(p, p.position(), 0xFFD700, 140 + (int) (pct * 80));
                com.myhunterxh.hatsu.HatsuImpact.shockwave(p.serverLevel(), p.position());
                // Cráter masivo con profundidad (fuera de arenas): técnica devastadora.
                com.myhunterxh.hatsu.HatsuImpact.bigCrater(p.serverLevel(),
                        net.minecraft.core.BlockPos.containing(p.position()),
                        8 + (int) (pct * 4), 4 + (int) (pct * 2));
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("skin_fortification", NenType.ENHANCER, MentorRank.MAESTRO, 50F, 300, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            // Quiebra Montañas: un puñetazo que lo atraviesa todo en línea recta, de 9 a 12 bloques según la carga, y revienta
            // el terreno donde acaba.
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                ServerLevel level = p.serverLevel();
                double range = 9.0 + pct * 3.0; // 9..12
                Vec3 eye = p.getEyePosition();
                Vec3 end = HatsuImpact.lookImpact(p, range);
                float dmg = scaledCharged(18.0F, pct);
                for (LivingEntity t : Aim.near(p, range + 2.0)) {
                    // Solo los que caen sobre la línea del puñetazo.
                    Optional<Vec3> clip = t.getBoundingBox().inflate(0.4).clip(eye, end);
                    if (clip.isEmpty()) continue;
                    t.hurtServer(level, p.damageSources().playerAttack(p), dmg);
                    pushAway(p, t, 1.6);
                }
                com.myhunterxh.hatsu.HatsuImpact.crater(level, net.minecraft.core.BlockPos.containing(end), 4);
                // Rayo/haz de aura dorada del puño al punto de impacto.
                Vec3 seg = end.subtract(eye);
                int n = Math.max(4, (int) seg.length());
                DustParticleOptions beam = new DustParticleOptions(0xFFD700, 1.4F);
                for (int i = 1; i <= n; i++) {
                    Vec3 q = eye.add(seg.scale((double) i / n));
                    level.sendParticles(beam, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0.0);
                }
                cast(p, aura(0xFFD700), 8);
                com.myhunterxh.hatsu.HatsuImpact.shockwave(level, end);
                burst(p, end, 0xFFD700, 30);
                return true;
            }
        });

        // ── TRANSMUTER (Silva) ──
        HatsuRegistry.register(new HatsuTechnique("double_orb", NenType.TRANSMUTER, MentorRank.MAESTRO, 50F, 200, 110F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return executeCharged(p, cap, 0F); }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                // Dos orbes, uno de cada mano, que se juntan donde miras y detonan.
                cast(p, aura(type().getColor()), 8 + (int) (pct * 8));
                float dmg = scaledCharged(14.0F, pct);
                Vec3 side = Vec3.directionFromRotation(0.0F, p.getYRot() + 90.0F).scale(0.9);
                Vec3 at = Aim.point(p, 30.0);
                for (int i = 0; i < 2; i++) {
                    com.myhunterxh.entity.NenProjectile pr =
                            com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, 1.4F + pct * 0.6F, false);
                    Vec3 from = pr.position().add(i == 0 ? side : side.scale(-1.0));
                    pr.setPos(from.x, from.y, from.z);
                    pr.setSplash(2.5, 0.5F).setVolley(true);
                    pr.setPowerSphere(true);
                    pr.setRenderScale(0.9F + pct * 0.6F); // más grande cuanto más se cargó
                    pr.setTrailAccent(new DustParticleOptions(type().getColor(), 1.6F + pct));
                    pr.setDeltaMovement(at.subtract(from).normalize().scale(1.4 + pct * 0.6));
                }
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("rhythm_echo", NenType.TRANSMUTER, MentorRank.MAESTRO, 40F, 200, 110F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Dragón Dive: una cabeza de dragón de aura que arrasa a quien le da y a quien tenga alrededor.
                cast(p, aura(0x8A2BE2), 8);
                float dmg = scaled(20.0F);
                com.myhunterxh.entity.NenProjectile pr =
                        com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, 1.15F, false);
                pr.setColorRgb(0x8A2BE2);
                pr.setPowerSphere(true);
                pr.setSplash(4.0, 0.6F);
                pr.setCraterRadius(6);
                pr.setTrailAccent(new DustParticleOptions(0x8A2BE2, 1.8F));
                burst(p, p.getEyePosition().add(p.getLookAngle().scale(0.8)), 0x8A2BE2, 24);
                return true;
            }
        });

        // ── EMITTER (Meruem) ──
        HatsuRegistry.register(new HatsuTechnique("aura_radiation", NenType.EMITTER, MentorRank.MAESTRO, 50F, 160, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                // Radiación de aura: pulso rojo que irradia desde la palma hacia fuera.
                cast(p, aura(0xFF2020), 8 + (int) (pct * 6));
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0),
                        3.0 + pct * 2.0, aura(0xFF2020), 30);
                int poisonAmp = 1 + (int) (pct * 3);          // Veneno II..V
                int poisonDur = 100 + (int) (pct * 60);        // 5..8 s
                for (LivingEntity t : Aim.near(p, 5.0 + pct * 4.0)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaledCharged(12.0F, pct));
                    t.addEffect(new MobEffectInstance(MobEffects.POISON, poisonDur, poisonAmp));
                }
                burst(p, p.position(), 0xFF2020, 60 + (int) (pct * 60));
                com.myhunterxh.hatsu.HatsuImpact.shockwave(p.serverLevel(), p.position());
                // Onda destructiva de radiación: arrasa el terreno en un radio de 7.
                com.myhunterxh.hatsu.HatsuImpact.crater(p.serverLevel(), p.blockPosition(), 7);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("nen_absorption", NenType.EMITTER, MentorRank.MAESTRO, 30F, 230, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = Aim.target(p, 12.0);
                if (t == null) return fail(p, "target");
                // Absorción: haz rojo que conecta al objetivo con la mano y le drena el aura.
                cast(p, aura(0xFF2020), 6);
                com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, t, new DustParticleOptions(0xFF2020, 1.2F));
                // A quien tiene Nen le quita el 40 % del aura (a un jefe, el 10 %); de quien no tiene se saca poco: su vitalidad.
                // Nunca más del 40 % de la que cabe en ti.
                INenCapability tc = t.getData(ModCapabilities.NEN);
                if (tc.isNenUnlocked()) {
                    float share = t instanceof NenMentor mentor && mentor.isBoss() ? 0.1F : 0.4F;
                    float drained = Math.min(tc.getCurrentAura() * share, cap.getMaxAura() * 0.4F);
                    tc.setCurrentAura(tc.getCurrentAura() - drained);
                    cap.addAura(drained);
                    if (t instanceof ServerPlayer sp) NenCapabilityProvider.sync(sp);
                } else {
                    cap.addAura(cap.getMaxAura() * 0.08F);
                }
                NenControl.bind(t, 30);
                t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(6.0F));
                burst(p, t.position(), 0xFF2020, 25);
                return true;
            }
        });

        // ── CONJURER (Neferpitou) ──
        HatsuRegistry.register(new HatsuTechnique("doctor_blythe", NenType.CONJURER, MentorRank.MAESTRO, 35F, 500, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                // Doctor Blythe: cura de golpe y deja regenerándose a ti, a los tuyos y a los demás jugadores que tengas cerca.
                float heal = 8.0F * (1.0F + pct * 1.5F);
                int regenDur = 300; // 15 s
                int amp = pct > 0.6F ? 2 : 1;
                for (LivingEntity ally : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8.0 + pct * 4.0),
                        e -> e.isAlive() && (Aim.friend(p, e) || e instanceof Player && p.getLastHurtMob() != e && p.getLastHurtByMob() != e))) {
                    ally.heal(heal);
                    ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenDur, amp));
                }
                // Área curativa verde (partículas de "felicidad"/corazones) alrededor del doctor.
                ServerLevel level = p.serverLevel();
                cast(p, aura(0x55FF99), 6);
                for (int r = 1; r <= 3; r++) {
                    com.myhunterxh.hatsu.NenFlavor.ring(level, p.position().add(0, 0.2, 0),
                            r * 1.5, aura(0x55FF99), 12 + r * 6);
                }
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                        p.getX(), p.getY() + 1.0, p.getZ(), 30, 3.0, 1.0, 3.0, 0.0);
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,
                        p.getX(), p.getY() + p.getBbHeight() * 0.7, p.getZ(), 6, 0.5, 0.5, 0.5, 0.0);
                burst(p, p.position(), 0x32CD32, 40);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("terpsichora", NenType.CONJURER, MentorRank.MAESTRO, 50F, 480, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Terpsícora: marioneta conjurada que acelera los movimientos del jugador.
                cast(p, aura(0x32CD32), 6);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.6, aura(0x32CD32), 18);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 2));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 2));
                p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 240, 2));
                burst(p, p.position(), 0x32CD32, 40);
                return true;
            }
        });

        // ── MANIPULATOR (Morel) ──
        HatsuRegistry.register(new HatsuTechnique("deep_purple", NenType.MANIPULATOR, MentorRank.MAESTRO, 70F, 900, 120F) {
            // Siete soldados de humo que pelean por ti medio minuto. Son más duros cuanto más nivel tengas, y llamar a otros disipa a
            // los que quedaran.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                SmokeSoldierEntity.dismiss(p);
                int level = cap.getHunterLevel();
                for (int i = 0; i < 7; i++) {
                    double ang = (Math.PI * 2.0 / 7) * i;
                    SmokeSoldierEntity.summon(p, p.position().add(Math.cos(ang) * 2.5, 0.2, Math.sin(ang) * 2.5), type().getColor(),
                            12.0 + level * 0.3, 4.0 + level * 0.12, 600);
                }
                cast(p, aura(type().getColor()), 8);
                burst(p, p.position(), type().getColor(), 40);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("smoky_jail", NenType.MANIPULATOR, MentorRank.MAESTRO, 60F, 360, 120F) {
            // Una jaula de humo a distancia: seis segundos sin moverse, sin Nen y ahogándose. A la asfixia no la para una armadura.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = Aim.target(p, 24.0);
                if (t == null) return fail(p, "target");
                ServerLevel level = p.serverLevel();
                cast(p, ParticleTypes.LARGE_SMOKE, 6);
                NenControl.silence(t, 120);
                NenControl.ensnare(level, t.position(), 2.0, 120, p, type().getColor());
                float choke = scaled(3.0F);
                int[] left = {120};
                MauEffects.add(() -> {
                    if (--left[0] < 0 || !t.isAlive()) return false;
                    if (left[0] % 20 == 0) {
                        asHatsu(() -> t.hurtServer(level, p.damageSources().indirectMagic(p, p), choke));
                        level.sendParticles(ParticleTypes.LARGE_SMOKE, t.getX(), t.getY() + 1.0, t.getZ(), 14, 0.5, 0.7, 0.5, 0.01);
                    }
                    return true;
                });
                NenFlavor.ring(level, t.position().add(0, 0.5, 0), 1.6, ParticleTypes.LARGE_SMOKE, 20);
                NenFlavor.tetherToEntity(p, t, ParticleTypes.SMOKE);
                burst(p, t.position(), type().getColor(), 30);
                return true;
            }
        });

        // ── SPECIALIST (Ging) ──
        HatsuRegistry.register(new HatsuTechnique("nen_copy", NenType.SPECIALIST, MentorRank.MAESTRO, 30F, 600, 150F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Repite tu última técnica a media carga, cueste lo que cueste la original y aunque esté recargándose.
                String last = cap.getLastHatsu();
                if (last == null || last.isEmpty() || "nen_copy".equals(last)) {
                    return fail(p, "nothing_to_copy");
                }
                com.myhunterxh.hatsu.HatsuTechnique copied = com.myhunterxh.hatsu.HatsuRegistry.get(last);
                if (copied == null) return fail(p, "own_technique"); // un Hatsu propio tiene sus juramentos: no se copia
                boolean cast = repeat(p, cap, copied);
                if (!cast) return false; // la copiada ya ha dicho por qué
                p.displayClientMessage(Component.translatable("hatsu.myhunterxh.nen_copy.done", Component.translatable(copied.nameKey())), true);
                // Mimetismo del Especialista: destello rosa en la palma antes de relanzar la técnica.
                cast(p, aura(0xFF69B4), 8);
                burst(p, p.position(), 0xFF69B4, 40);
                return true;
            }

            private boolean repeat(ServerPlayer p, INenCapability cap, HatsuTechnique copied) {
                if (copied.isChargeable()) return copied.executeCharged(p, cap, 0.5F);
                if (copied.castMode() != HatsuCastMode.CHANNELED) return copied.execute(p, cap);
                // Las que se mantienen siguen solas tres segundos.
                float power = powerOf(cap, this);
                if (!copied.onChannelTick(p, cap, 0)) return false;
                int[] elapsed = {0};
                MauEffects.add(() -> {
                    if (!p.isAlive() || p.hasDisconnected() || ++elapsed[0] >= 60) return false;
                    beginCast(power);
                    try {
                        return copied.onChannelTick(p, cap, elapsed[0]);
                    } finally {
                        endCast();
                    }
                });
                return true;
            }

            /** Si copia una técnica de dos toques, también se ve su espera (la goma del Bungee Gum). */
            @Override public void onArmedTick(ServerPlayer p, INenCapability cap, LivingEntity target) {
                com.myhunterxh.hatsu.HatsuTechnique copied =
                        com.myhunterxh.hatsu.HatsuRegistry.get(cap.getLastHatsu());
                if (copied != null && copied != this) copied.onArmedTick(p, cap, target);
            }
        });
        HatsuRegistry.register(new HatsuTechnique("aura_reading", NenType.SPECIALIST, MentorRank.MAESTRO, 15F, 400, 150F) {
            // Leer a un rival es saber por dónde entrarle: sale su ficha y, durante doce segundos, todo lo que le hagan los jugadores
            // le hace más daño ({@code hatsu.analyzed_bonus}).
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = Aim.target(p, 32.0);
                if (t == null) return fail(p, "target");
                cast(p, aura(type().getColor()), 4);
                NenFlavor.ring(p.serverLevel(), p.getEyePosition(), 0.7, aura(type().getColor()), 14);
                t.addEffect(new MobEffectInstance(ModEffects.ANALYZED, 240, 0));
                t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0));
                INenCapability tc = t.getData(ModCapabilities.NEN);
                int health = Math.round(t.getHealth()), most = Math.round(t.getMaxHealth());
                p.displayClientMessage(tc.isNenUnlocked()
                        ? Component.translatable("hatsu.myhunterxh.aura_reading.nen", t.getDisplayName(),
                                Component.translatable("nen.myhunterxh.type." + tc.getNenType().name().toLowerCase(java.util.Locale.ROOT)),
                                tc.getHunterLevel(), health, most, (int) tc.getCurrentAura(), (int) tc.getMaxAura())
                        : Component.translatable("hatsu.myhunterxh.aura_reading.plain", t.getDisplayName(), health, most), false);
                return true;
            }
        });
    }

    // ── Helpers ──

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

    /** Sabor de casteo: emite el acento desde la palma al lanzar (coherencia casteo↔efecto). */
    private static void cast(ServerPlayer p, net.minecraft.core.particles.ParticleOptions accent, int count) {
        com.myhunterxh.hatsu.NenFlavor.handBurst(p, accent, count);
    }

    /** Partícula de aura del mod teñida a un color (recoloreable). */
    private static com.myhunterxh.particle.AuraParticleOptions aura(int rgb) {
        return new com.myhunterxh.particle.AuraParticleOptions(rgb);
    }
}
