package com.myhunterxh.hatsu.techniques;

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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Segunda tanda de tecnicas Hatsu: una tecnica extra por cada mentor, acorde a su tipo
 * y rango. Amplia el repertorio aprendible mas alla de las 36 base. Se registran como
 * subclases anonimas; el sistema las expone automaticamente en entrenamiento y rueda.
 */
public final class ExtraHatsu {

    private ExtraHatsu() {}

    public static void register() {
        // ═══ Adaptaciones de arquetipos de Iron's Spells (reimplementadas en el Nen) ═══

        // Paso Relámpago (TRANSMUTER) — blink/parpadeo: teletransporte corto en la mirada.
        HatsuRegistry.register(new HatsuTechnique("blink_step", NenType.TRANSMUTER, MentorRank.PRINCIPIANTE, 12F, 80, 45F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Parpadeo eléctrico: chispas en la palma al desaparecer.
                cast(p, net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, 6);
                return com.myhunterxh.hatsu.NenDash.blink(p, 8.0, type().getColor());
            }
        });

        // Lanza de Sangre (EMITTER) — proyectil que roba vida al impactar (lifesteal 50%).
        HatsuRegistry.register(new HatsuTechnique("blood_lance", NenType.EMITTER, MentorRank.AVANZADO, 30F, 140, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                com.myhunterxh.entity.NenProjectile pr = com.myhunterxh.entity.NenProjectile.shoot(
                        p, type(), scaledCharged(9.0F, pct), 1.7F + pct * 0.6F, false);
                pr.setLifesteal(0.5F);
                pr.setTrailAccent(new net.minecraft.core.particles.DustParticleOptions(0x8B0000, 1.3F));
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, new net.minecraft.core.particles.DustParticleOptions(0x8B0000, 1.3F), 6);
                return true;
            }
        });

        // Nova de Escarcha (TRANSMUTER) — AoE alrededor: daño + congela y ralentiza a los cercanos.
        HatsuRegistry.register(new HatsuTechnique("frost_nova", NenType.TRANSMUTER, MentorRank.AVANZADO, 28F, 150, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.SNOWFLAKE, 6);
                boolean any = false;
                for (LivingEntity t : nearbyLiving(p, 6.0)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(8.0F));
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 4));
                    t.setTicksFrozen(t.getTicksFrozen() + 160);
                    any = true;
                }
                p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE,
                        p.getX(), p.getY() + 1.0, p.getZ(), 60, 2.0, 0.6, 2.0, 0.05);
                burst(p, p.position(), type().getColor(), 40);
                com.myhunterxh.hatsu.HatsuImpact.crater(p.serverLevel(), p.blockPosition(), 2);
                return any || true;
            }
        });

        // Égida de Aura (ENHANCER) — escudo: absorción + resistencia temporal sobre ti.
        HatsuRegistry.register(new HatsuTechnique("aura_ward", NenType.ENHANCER, MentorRank.AVANZADO, 25F, 240, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Égida: aura del Potenciador formando una cúpula protectora.
                cast(p, aura(type().getColor()), 6);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.8, aura(type().getColor()), 22);
                com.myhunterxh.hatsu.NenFlavor.shockwave(p.serverLevel(), p.position().add(0, 0.1, 0), type().getColor(), 3.6F, true);
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 2));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
                burst(p, p.position(), type().getColor(), 50);
                return true;
            }
        });

        // Campo de Llamas (EMITTER) — zona de fuego persistente donde apuntas.
        HatsuRegistry.register(new HatsuTechnique("flame_field", NenType.EMITTER, MentorRank.AVANZADO, 32F, 220, 85F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return executeCharged(p, cap, 0F); }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.FLAME, 6);
                Vec3 at = com.myhunterxh.hatsu.HatsuImpact.lookImpact(p, 16.0);
                double r = 2.5 + pct * 2.5; // radio de la zona escala con la carga
                com.myhunterxh.hatsu.NenZone.spawn(p.serverLevel(), at, r, 100, 10, type(), p,
                        com.myhunterxh.hatsu.NenZone.Kind.FIRE, scaled(3.0F));
                return true;
            }
        });

        // Pozo de Gravedad (SPECIALIST) — agujero negro que atrae y daña en zona.
        HatsuRegistry.register(new HatsuTechnique("gravity_well", NenType.SPECIALIST, MentorRank.MAESTRO, 45F, 260, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.PORTAL, 8);
                Vec3 at = com.myhunterxh.hatsu.HatsuImpact.lookImpact(p, 20.0);
                com.myhunterxh.hatsu.NenZone.spawn(p.serverLevel(), at, 5.0, 120, 5, type(), p,
                        com.myhunterxh.hatsu.NenZone.Kind.VOID, scaled(2.0F));
                // Mini-terremoto: destroza un poco la zona + partículas rosas persistentes.
                com.myhunterxh.hatsu.HatsuImpact.crater(p.serverLevel(), net.minecraft.core.BlockPos.containing(at), 4);
                p.serverLevel().sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xFF69B4, 1.4F),
                        at.x, at.y + 0.5, at.z, 40, 4.0, 1.0, 4.0, 0.0);
                return true;
            }
        });

        // Cadena de Rayo (TRANSMUTER) — el rayo salta entre enemigos cercanos.
        HatsuRegistry.register(new HatsuTechnique("chain_lightning", NenType.TRANSMUTER, MentorRank.AVANZADO, 28F, 160, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = targetInFront(p, 18.0);
                if (t == null) return false;
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, 6);
                com.myhunterxh.hatsu.NenChain.lightning(p.serverLevel(), p, t, type().getColor(), scaled(7.0F), 5, 5.0);
                // Si no hay más objetivos que encadenar, el rayo golpea al último una segunda vez.
                if (p.level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(5.0),
                        e -> e != p && e != t && e.isAlive()).isEmpty()) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(7.0F));
                }
                return true;
            }
        });

        // Lluvia de Estrellas (EMITTER) — proyectiles que caen del cielo sobre la zona apuntada.
        HatsuRegistry.register(new HatsuTechnique("star_rain", NenType.EMITTER, MentorRank.MAESTRO, 45F, 240, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.END_ROD, 6);
                Vec3 at = com.myhunterxh.hatsu.HatsuImpact.lookImpact(p, 24.0);
                // Doble triángulo (hexagrama): 6 puntos de impacto en los vértices, más concentrado.
                double rr = 2.5;
                for (int i = 0; i < 6; i++) {
                    double ang = Math.toRadians(i * 60);
                    Vec3 pos = at.add(Math.cos(ang) * rr, 10.0, Math.sin(ang) * rr);
                    Vec3 vel = new Vec3(0.0, -1.3, 0.0);
                    com.myhunterxh.entity.NenProjectile.spawnAt(p, type(), scaled(7.0F), pos, vel, true).setGravity(true);
                }
                return true;
            }
        });

        // ════════════════ PRINCIPIANTE ════════════════

        // Gon (ENHANCER) — Jajanken: Tijera. Corte rapido, daño medio, cooldown bajo.
        HatsuRegistry.register(new HatsuTechnique("jajanken_scissors", NenType.ENHANCER, MentorRank.PRINCIPIANTE, 18F, 40, 55F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = targetInFront(p, 4.0);
                if (t == null) return false;
                // Aura dorada cortante en la mano antes del tajo.
                cast(p, aura(0xFFD700), 5);
                float dmg = 2.5F * (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE);
                t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(dmg));
                burst(p, t.position(), 0xFFD700, 18);
                return true;
            }
        });

        // Killua (TRANSMUTER) — Aceleracion: dash con velocidad y salto.
        HatsuRegistry.register(new HatsuTechnique("electric_dash", NenType.TRANSMUTER, MentorRank.PRINCIPIANTE, 18F, 120, 45F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                Vec3 look = p.getLookAngle();
                // Chispas eléctricas en la palma al arrancar el dash.
                cast(p, net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, 8);
                // Impulso violento hacia adelante
                p.push(look.x * 3.5, 0.6, look.z * 3.5);
                p.hurtMarked = true;
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 3));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 120, 2));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 80, 1));
                burst(p, p.position(), 0x1E90FF, 60);
                // Daño de rayo a entidades en la trayectoria
                Vec3 dest = p.position().add(look.scale(5.0));
                for (LivingEntity t : p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                        new AABB(p.position(), dest).inflate(1.5), e -> e != p && e.isAlive())) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(6.0F));
                    t.push(look.x * 1.5, 0.5, look.z * 1.5);
                    burst(p, t.position(), 0x66BBFF, 20);
                }
                com.myhunterxh.hatsu.HatsuImpact.shockwave(p.serverLevel(), dest);
                return true;
            }
        });

        // Leorio (EMITTER) — Onda de Nen: empuje y daño frontal a varios.
        // Onda de Nen: CHANNELED — chorro/cono de aura sostenido mientras se mantiene pulsada.
        HatsuRegistry.register(new HatsuTechnique("nen_wave", NenType.EMITTER, MentorRank.PRINCIPIANTE, 22F, 90, 50F) {
            @Override public com.myhunterxh.hatsu.HatsuCastMode castMode() {
                return com.myhunterxh.hatsu.HatsuCastMode.CHANNELED;
            }
            @Override public int maxChannelTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChannelMaxTicks.get();
            }
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Aura del Emisor brotando de la palma mientras empuja el chorro.
                cast(p, aura(type().getColor()), 5);
                com.myhunterxh.hatsu.NenBeam.cone(p.serverLevel(), p, type(), 8.0, 28.0, scaled(2.0F));
                return true;
            }
            @Override public boolean onChannelTick(ServerPlayer p, INenCapability cap, int elapsed) {
                cast(p, aura(type().getColor()), 3);
                com.myhunterxh.hatsu.NenBeam.cone(p.serverLevel(), p, type(), 8.0, 28.0, scaled(2.0F));
                return true;
            }
        });

        // Kurapika (CONJURER) — Cadena del Juicio: marca a un objetivo (debilidad larga).
        HatsuRegistry.register(new HatsuTechnique("judgment_chain", NenType.CONJURER, MentorRank.PRINCIPIANTE, 22F, 160, 50F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Cadena conjurada teledirigida: su impacto encadena (lentitud + debilidad) por la
                // firma de tipo CONJURER de NenImpact.
                cast(p, aura(type().getColor()), 6);
                com.myhunterxh.entity.NenProjectile pr =
                        com.myhunterxh.entity.NenProjectile.shoot(p, type(), scaled(7.0F), 1.4F, false);
                pr.setHoming(true);
                pr.setTrailAccent(new DustParticleOptions(type().getColor(), 1.4F));
                return true;
            }
        });

        // Illumi (MANIPULATOR) — Aguja de control: inmoviliza brevemente.
        HatsuRegistry.register(new HatsuTechnique("pin_needle", NenType.MANIPULATOR, MentorRank.PRINCIPIANTE, 30F, 140, 50F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = targetInFront(p, 7.0);
                if (t == null) return false;
                // Aguja de control: chispa morada en la palma + hilo que clava al objetivo.
                cast(p, aura(0x9B30FF), 5);
                com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, t, new DustParticleOptions(0x9B30FF, 0.9F));
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 9));
                t.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 250)); // impide saltar (valor negativo efectivo)
                // Zetsu forzado / cancelación de aura (2s): el objetivo no puede usar Hatsu.
                com.myhunterxh.nen.capability.INenCapability tc =
                        com.myhunterxh.nen.capability.NenCapabilityProvider.getOrNull(t);
                if (tc != null) {
                    tc.setCollapseLockout(40);
                    if (t instanceof ServerPlayer sp) com.myhunterxh.nen.capability.NenCapabilityProvider.sync(sp);
                }
                t.addEffect(new MobEffectInstance(com.myhunterxh.common.registry.ModEffects.FORCED_ZETSU, 40, 0));
                burst(p, t.position(), 0x9B30FF, 20);
                return true;
            }
        });

        // Pairo (SPECIALIST) — Sentido del Aura: revela seres cercanos (radio amplio).
        HatsuRegistry.register(new HatsuTechnique("aura_sense", NenType.SPECIALIST, MentorRank.PRINCIPIANTE, 8F, 120, 45F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Pulso de percepción que barre la zona.
                cast(p, aura(type().getColor()), 4);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 2.5, aura(type().getColor()), 20);
                int count = 0;
                for (LivingEntity t : nearbyLiving(p, 24.0)) {
                    t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
                    count++;
                }
                p.displayClientMessage(Component.literal("Sentido del Aura: " + count + " seres percibidos"), true);
                return true;
            }
        });

        // ════════════════ AVANZADO ════════════════

        // Biscuit (ENHANCER) — Cookie-chan: cura y regeneracion propias.
        HatsuRegistry.register(new HatsuTechnique("cookie_heal", NenType.ENHANCER, MentorRank.AVANZADO, 30F, 240, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                p.heal(6.0F * (1.0F + pct * 1.5F));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200 + (int) (pct * 200), pct > 0.6F ? 2 : 1));
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300 + (int) (pct * 300), pct > 0.6F ? 2 : 1));
                // Cookie-chan: aura curativa rosa + corazones sobre el jugador.
                cast(p, aura(0xFF69B4), 6);
                p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,
                        p.getX(), p.getY() + p.getBbHeight() * 0.7, p.getZ(), 5, 0.4, 0.5, 0.4, 0.0);
                burst(p, p.position(), 0xFF69B4, 30);
                return true;
            }
        });

        // Hisoka (TRANSMUTER) — Bungee Gum: atrae al enemigo hacia el jugador.
        HatsuRegistry.register(new HatsuTechnique("bungee_pull", NenType.TRANSMUTER, MentorRank.AVANZADO, 25F, 120, 75F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = targetInFront(p, 16.0);
                if (t == null) return false;
                // Bungee Gum: hilo elástico rosa de la mano al enemigo, que tira de él.
                cast(p, aura(0xFF1493), 6);
                com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, t, new DustParticleOptions(0xFF1493, 1.2F));
                Vec3 dir = p.position().subtract(t.position()).normalize();
                t.push(dir.x * 2.2, 0.3, dir.z * 2.2);
                t.hurtMarked = true;
                burst(p, t.position(), 0xFF1493, 20);
                return true;
            }
        });

        // Razor (EMITTER) — Descarga de Nen: daño a varios objetivos en cono.
        // Rafaga de Nen: dispara una salva de proyectiles de aura TELEDIRIGIDOS (homing). Mas carga
        // = mas proyectiles y mas dano; cada uno busca al enemigo mas cercano.
        HatsuRegistry.register(new HatsuTechnique("nen_volley", NenType.EMITTER, MentorRank.AVANZADO, 35F, 160, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                int count = 3 + Math.round(pct * 3); // 3..6
                Vec3 look = p.getLookAngle();
                float dmg = scaledCharged(6.0F, pct);
                cast(p, aura(type().getColor()), 8);
                for (int i = 0; i < count; i++) {
                    com.myhunterxh.entity.NenProjectile pr =
                            com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, 1.2F, false);
                    Vec3 spread = look.add(
                            (p.getRandom().nextDouble() - 0.5) * 0.5,
                            (p.getRandom().nextDouble() - 0.5) * 0.5,
                            (p.getRandom().nextDouble() - 0.5) * 0.5).normalize().scale(1.2);
                    pr.setDeltaMovement(spread);
                    pr.setHoming(true);
                    pr.setTrailAccent(new DustParticleOptions(type().getColor(), 1.3F));
                }
                burst(p, p.getEyePosition().add(look.scale(1.2)), type().getColor(), 24);
                return true;
            }
        });

        // Shizuku (CONJURER) — Barrera de Nen: resistencia + ignifuga.
        HatsuRegistry.register(new HatsuTechnique("nen_barrier", NenType.CONJURER, MentorRank.AVANZADO, 28F, 220, 75F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Barrera conjurada: cúpula verde alrededor del jugador.
                cast(p, aura(0x32CD32), 6);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.8, aura(0x32CD32), 22);
                com.myhunterxh.hatsu.NenFlavor.shockwave(p.serverLevel(), p.position().add(0, 0.1, 0), 0x32CD32, 3.6F, true);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 1));
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
                burst(p, p.position(), 0x32CD32, 30);
                return true;
            }
        });

        // Kortopi (CONJURER) — Doble Falso: enemigos cercanos pierden el objetivo.
        HatsuRegistry.register(new HatsuTechnique("fake_double", NenType.CONJURER, MentorRank.AVANZADO, 25F, 200, 75F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Doble falso conjurado: aura verde + bocanada de humo que despista.
                cast(p, aura(0x32CD32), 5);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.5,
                        net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, 14);
                int count = 0;
                for (LivingEntity t : nearbyLiving(p, 12.0)) {
                    if (t instanceof Mob mob && mob.getTarget() == p) {
                        mob.setTarget(null);
                        mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                        count++;
                    }
                }
                burst(p, p.position(), 0x808080, 40);
                p.displayClientMessage(Component.literal("Doble Falso: " + count + " enemigos confundidos"), true);
                return true;
            }
        });

        // Pouf (MANIPULATOR) — Nube de Esporas: veneno y lentitud en area.
        HatsuRegistry.register(new HatsuTechnique("spore_cloud", NenType.MANIPULATOR, MentorRank.AVANZADO, 30F, 180, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Nube de esporas persistente donde apuntas: envenena a quien la pise.
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.WITCH, 6);
                Vec3 at = com.myhunterxh.hatsu.HatsuImpact.lookImpact(p, 14.0);
                com.myhunterxh.hatsu.NenZone.spawn(p.serverLevel(), at, 4.0, 120, 20, type(), p,
                        com.myhunterxh.hatsu.NenZone.Kind.POISON, scaled(2.0F));
                return true;
            }
        });

        // ════════════════ MAESTRO ════════════════

        // Uvogin (ENHANCER) — Rugido de Nen: empuje masivo + daño + lentitud en area amplia.
        HatsuRegistry.register(new HatsuTechnique("nen_roar", NenType.ENHANCER, MentorRank.MAESTRO, 45F, 240, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rugido: aura dorada estallando en anillo de choque desde el Potenciador.
                cast(p, aura(0xFFD700), 10);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 3.0, aura(0xFFD700), 28);
                boolean any = false;
                for (LivingEntity t : nearbyLiving(p, 8.0)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(8.0F));
                    pushAway(p, t, 2.2);
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                    any = true;
                }
                burst(p, p.position(), 0xFFD700, 80);
                com.myhunterxh.hatsu.HatsuImpact.shockwave(p.serverLevel(), p.position());
                return any || true;
            }
        });

        // Silva (TRANSMUTER) — Ciclotron: orbe que daña objetivo y cercanos.
        HatsuRegistry.register(new HatsuTechnique("ripper_cyclotron", NenType.TRANSMUTER, MentorRank.MAESTRO, 40F, 200, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                // Ciclotron: disco-proyectil que TRASPASA varios objetivos (pierce) y revienta el
                // terreno con el elemento del Transmutador (firma de impacto TRANSMUTER en NenImpact).
                float dmg = scaledCharged(18.0F, pct);
                cast(p, aura(type().getColor()), 8);
                com.myhunterxh.entity.NenProjectile pr =
                        com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, 1.6F + pct * 0.6F, true);
                pr.setPierce(3 + Math.round(pct * 2));
                pr.setPowerSphere(true); // Ciclotrón: disco de energía con aros y rayos.
                pr.setTrailAccent(new DustParticleOptions(type().getColor(), 1.6F));
                return true;
            }
        });

        // Meruem (EMITTER) — Bomba Rosa: explosion AoE potente alrededor del objetivo.
        HatsuRegistry.register(new HatsuTechnique("rose_bomb", NenType.EMITTER, MentorRank.MAESTRO, 90F, 300, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                // Bomba Rosa: proyectil que cae en arco (gravedad) y estalla con cráter al impactar.
                float dmg = scaledCharged(26.0F, pct);
                // Bomba Rosa: chispa rosa en la mano + estela rosa en el proyectil que cae en arco.
                cast(p, aura(0xFF1493), 8);
                com.myhunterxh.entity.NenProjectile pr =
                        com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, 1.3F + pct * 0.5F, true);
                pr.setGravity(true);
                pr.setPowerSphere(true); // Bomba Rosa: esfera de poder que cae en arco y detona.
                pr.setTrailAccent(new DustParticleOptions(0xFF1493, 1.5F));
                return true;
            }
        });

        // Neferpitou (CONJURER) — Danza de Marionetas: aturde a los enemigos cercanos.
        HatsuRegistry.register(new HatsuTechnique("puppeteer_dance", NenType.CONJURER, MentorRank.MAESTRO, 45F, 260, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Danza de marionetas: hilos conjurados verdes barriendo a los enemigos.
                cast(p, aura(0x32CD32), 8);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 3.0, aura(0x32CD32), 26);
                int count = 0;
                for (LivingEntity t : nearbyLiving(p, 8.0)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(7.0F));
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 4));
                    t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 160, 0));
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 2));
                    if (t instanceof Mob mob) mob.setTarget(null);
                    count++;
                }
                burst(p, p.position(), 0x32CD32, 60);
                p.displayClientMessage(Component.literal("Danza de Marionetas: " + count + " controlados"), true);
                return count > 0;
            }
        });

        // Morel (MANIPULATOR) — Clon de Humo: invisibilidad y velocidad para escapar.
        HatsuRegistry.register(new HatsuTechnique("smoke_clone", NenType.MANIPULATOR, MentorRank.MAESTRO, 35F, 240, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Clon de humo: nube que envuelve al jugador al desaparecer.
                cast(p, net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, 8);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.8,
                        net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, 20);
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0));
                p.addEffect(new MobEffectInstance(com.myhunterxh.common.registry.ModEffects.TRUE_INVISIBILITY, 200, 0));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
                for (LivingEntity t : nearbyLiving(p, 8.0)) {
                    if (t instanceof Mob mob && mob.getTarget() == p) mob.setTarget(null);
                }
                burst(p, p.position(), 0x696969, 70);
                return true;
            }
        });

        // Ging (SPECIALIST) — Percepcion Total: revela todo en gran radio.
        HatsuRegistry.register(new HatsuTechnique("nen_insight", NenType.SPECIALIST, MentorRank.MAESTRO, 20F, 200, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                cap.setEnActive(true);
                // Percepción total: destello en los ojos + pulso amplio de aura.
                cast(p, aura(type().getColor()), 5);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.getEyePosition(), 0.8, aura(type().getColor()), 16);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 4.0, aura(type().getColor()), 30);
                int count = 0;
                for (LivingEntity t : nearbyLiving(p, 40.0)) {
                    t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                    count++;
                }
                p.displayClientMessage(Component.literal("Percepción Total: " + count + " seres revelados"), true);
                return true;
            }
        });
    }

    // ── Helpers (identicos al resto de tiers) ──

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
        level.sendParticles(dust, pos.x, pos.y + 1.0, pos.z, count, 0.4, 0.6, 0.4, 0.01);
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
