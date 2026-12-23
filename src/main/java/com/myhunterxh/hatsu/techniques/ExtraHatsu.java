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

    /** Rosa del Bungee Gum. */
    private static final int GUM_COLOR = 0xFF1493;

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
                pr.setShape("lance"); // modelo 3D de lanza
                pr.setRenderScale(0.8F + pct * 0.7F); // más grande cuanto más se cargó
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
        HatsuRegistry.register(new HatsuTechnique("aura_ward", NenType.ENHANCER, MentorRank.AVANZADO, 30F, 240, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return executeCharged(p, cap, 0F); }
            // Rework — Tormenta de Golpeos: eleva al objetivo por los aires y descarga una ráfaga de
            // puñetazos (3→7 según carga), cada uno con el doble de daño base y destrucción de radio 3.
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                ServerLevel level = p.serverLevel();
                LivingEntity t = targetInFront(p, 6.0);
                if (t == null) {
                    p.displayClientMessage(Component.literal("§7Tormenta de Golpeos: no hay objetivo enfrente."), true);
                    return false;
                }
                cast(p, aura(type().getColor()), 8);
                // Lo lanza hacia arriba.
                t.push(0.0, 1.1, 0.0);
                t.hurtMarked = true;
                int punches = 3 + Math.round(pct * 4); // 3..7
                float perPunch = scaled(6.0F); // "doble del daño base"
                for (int i = 0; i < punches; i++) {
                    t.invulnerableTime = 0; // permite golpes consecutivos (gatling)
                    t.hurtServer(level, p.damageSources().playerAttack(p), perPunch);
                    burst(p, t.position(), type().getColor(), 12);
                }
                com.myhunterxh.hatsu.HatsuImpact.crater(level, t.blockPosition(), 3);
                com.myhunterxh.hatsu.HatsuImpact.shockwave(level, t.position());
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
                // El pozo ignora la armadura (daño mágico) y precipita a todo lo que esté en el aire.
                for (LivingEntity t : p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                        new AABB(at, at).inflate(5.0), e -> e != p && e.isAlive())) {
                    t.hurtServer(p.serverLevel(), p.damageSources().magic(), scaled(2.0F));
                    Vec3 v = t.getDeltaMovement();
                    t.setDeltaMovement(v.x, Math.min(v.y, -0.6), v.z); // caída forzada
                    t.hurtMarked = true;
                }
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
                com.myhunterxh.entity.NenProjectile.visualBolt(p, type(), type().getColor(), t); // rayo 3D al objetivo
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
                    com.myhunterxh.entity.NenProjectile.spawnAt(p, type(), scaled(7.0F), pos, vel, true)
                            .setGravity(true).setShape("star"); // modelo 3D de estrella
                }
                return true;
            }
        });

        // ════════════════ PRINCIPIANTE ════════════════

        // Gon (ENHANCER) — Jajanken: Tijera. Corte rapido, daño medio, cooldown bajo.
        HatsuRegistry.register(new HatsuTechnique("jajanken_scissors", NenType.ENHANCER, MentorRank.PRINCIPIANTE, 18F, 40, 55F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — Tijera con más alcance y un tajo en arco: corta a todos los seres en un cono
                // frontal de 7 bloques (no solo al enfilado).
                ServerLevel level = p.serverLevel();
                cast(p, aura(0xFFD700), 5);
                float dmg = scaled(2.5F * (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE));
                Vec3 look = p.getLookAngle();
                boolean any = false;
                for (LivingEntity t : nearbyLiving(p, 7.0)) {
                    Vec3 to = t.getBoundingBox().getCenter().subtract(p.getEyePosition());
                    if (to.normalize().dot(look) < 0.35) continue; // solo dentro del arco frontal
                    t.hurtServer(level, p.damageSources().playerAttack(p), dmg);
                    burst(p, t.position(), 0xFFD700, 14);
                    any = true;
                }
                // Tajo de barrido dorado delante del jugador.
                Vec3 c = p.getEyePosition().add(look.scale(2.0));
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.SWEEP_ATTACK, c.x, c.y, c.z, 3, 1.0, 0.4, 1.0, 0.0);
                return any;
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
                com.myhunterxh.entity.NenProjectile.needleDart(p, t, 0x9B30FF); // dardo 3D teledirigido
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

        // Pairo (SPECIALIST) — El Cristal: coloca un cristal de aura en el suelo donde miras.
        HatsuRegistry.register(new HatsuTechnique("aura_sense", NenType.SPECIALIST, MentorRank.PRINCIPIANTE, 17F, 300, 45F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — El Cristal: materializa un cristal (end crystal) directamente en el suelo del
                // punto de mira. Sirve de baliza/carga; no daña al invocador al colocarlo.
                ServerLevel level = p.serverLevel();
                Vec3 hit = com.myhunterxh.hatsu.HatsuImpact.lookImpact(p, 12.0);
                net.minecraft.core.BlockPos ground = net.minecraft.core.BlockPos.containing(hit.x, hit.y, hit.z);
                // Asegura apoyarlo sobre la superficie sólida (baja hasta 8 bloques buscando suelo).
                for (int i = 0; i < 8 && level.getBlockState(ground).isAir(); i++) {
                    ground = ground.below();
                }
                net.minecraft.world.entity.boss.enderdragon.EndCrystal crystal =
                        new net.minecraft.world.entity.boss.enderdragon.EndCrystal(level,
                                ground.getX() + 0.5, ground.getY() + 1.0, ground.getZ() + 0.5);
                crystal.setShowBottom(false);
                level.addFreshEntity(crystal);
                cast(p, aura(type().getColor()), 6);
                com.myhunterxh.hatsu.NenFlavor.ring(level, Vec3.atCenterOf(ground).add(0, 1.0, 0), 1.2,
                        aura(type().getColor()), 18);
                burst(p, Vec3.atCenterOf(ground), type().getColor(), 24);
                p.displayClientMessage(Component.literal("§bEl Cristal materializado."), true);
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
                // Bungee Gum en dos toques: el primero pega el chicle; el segundo tira del enemigo hacia ti,
                // sin volver a apuntar. Quién lleva el chicle lo recuerda TwoStep: no depende del veneno,
                // al que son inmunes los no-muertos y las arañas.
                DustParticleOptions gum = new DustParticleOptions(GUM_COLOR, 1.2F);
                if (com.myhunterxh.hatsu.TwoStep.isArmed(p, cap, id())) {
                    LivingEntity glued = com.myhunterxh.hatsu.TwoStep.target(p, cap);
                    if (glued == null) return true; // murió en este mismo tick: se suelta y recarga
                    Vec3 to = p.position().subtract(glued.position());
                    double flat = Math.max(0.1, Math.sqrt(to.x * to.x + to.z * to.z));
                    // Más lejos, más tirón: que llegue hasta ti sin pasarse de largo cuando está cerca.
                    double pull = Math.min(3.2, 0.7 + flat * 0.14);
                    double lift = Math.min(1.2, 0.38 + Math.max(0.0, to.y) * 0.09);
                    glued.setDeltaMovement(to.x / flat * pull, lift, to.z / flat * pull);
                    glued.hasImpulse = true;
                    glued.hurtMarked = true;
                    glued.fallDistance = 0.0F;
                    cast(p, aura(GUM_COLOR), 8);
                    com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, glued, gum);
                    burst(p, glued.position(), GUM_COLOR, 28);
                    p.level().playSound(null, glued.blockPosition(),
                            com.myhunterxh.common.registry.ModSounds.vanilla("entity.slime.jump"),
                            net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.7F);
                    return true;
                }
                LivingEntity t = targetInFront(p, 16.0);
                if (t == null) {
                    p.displayClientMessage(Component.translatable("hatsu.myhunterxh.two_step.no_target"), true);
                    return false;
                }
                t.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0)); // Veneno I, 4s (daño, no estado)
                cast(p, aura(GUM_COLOR), 6);
                com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, t, gum);
                burst(p, t.position(), GUM_COLOR, 16);
                p.level().playSound(null, t.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("entity.slime.squish"),
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.2F);
                markPrimed(t);
                return true;
            }

            /** Mientras está pegado se ve la goma tensa entre tu mano y el enemigo. */
            @Override public void onArmedTick(ServerPlayer p, INenCapability cap, LivingEntity target) {
                if (target == null || p.tickCount % 4 != 0) return;
                com.myhunterxh.hatsu.NenFlavor.tether(p.serverLevel(), com.myhunterxh.hatsu.NenFlavor.handPos(p),
                        target.getBoundingBox().getCenter(), new DustParticleOptions(GUM_COLOR, 0.8F), 0.9);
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
                    pr.setShape("star"); // modelo 3D de estrella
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
        HatsuRegistry.register(new HatsuTechnique("nen_barrier", NenType.CONJURER, MentorRank.AVANZADO, 30F, 220, 75F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — Barrera de escape: Resistencia II + ignifugo, y levanta un muro de roca
                // conjurada justo detrás del jugador para cortar la persecución.
                ServerLevel level = p.serverLevel();
                cast(p, aura(0x32CD32), 6);
                com.myhunterxh.hatsu.NenFlavor.ring(level, p.position().add(0, 1.0, 0), 1.8, aura(0x32CD32), 22);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 1)); // Resistencia II
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
                // Muro de roca detrás (dirección opuesta a la mirada): 3 de ancho × 3 de alto.
                if (com.myhunterxh.hatsu.HatsuImpact.blockDamageEnabled()
                        && !com.myhunterxh.dimension.ArenaProtection.protectedDim(level)) {
                    Vec3 look = p.getLookAngle();
                    Vec3 backDir = new Vec3(-look.x, 0, -look.z).normalize();
                    Vec3 side = new Vec3(-backDir.z, 0, backDir.x); // perpendicular horizontal
                    net.minecraft.core.BlockPos base = net.minecraft.core.BlockPos.containing(
                            p.getX() + backDir.x * 1.5, p.getY(), p.getZ() + backDir.z * 1.5);
                    for (int w = -1; w <= 1; w++) {
                        net.minecraft.core.BlockPos col = base.offset(
                                (int) Math.round(side.x * w), 0, (int) Math.round(side.z * w));
                        for (int h = 0; h < 3; h++) {
                            net.minecraft.core.BlockPos pos = col.above(h);
                            if (level.getBlockState(pos).isAir()) {
                                level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                            }
                        }
                    }
                }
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
                // Rework — invoca un doble de humo (mini-entidad) que atrae la atención: reutilizamos un
                // golem de nieve marcado como aliado, frágil, que distrae y hostiga a los hostiles.
                net.minecraft.world.entity.animal.SnowGolem decoy = new net.minecraft.world.entity.animal.SnowGolem(
                        net.minecraft.world.entity.EntityType.SNOW_GOLEM, p.serverLevel());
                decoy.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0.0F);
                decoy.setCustomName(Component.literal("§7Doble de Humo"));
                p.serverLevel().addFreshEntity(decoy);
                p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                        p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.4, 0.6, 0.4, 0.02);
                burst(p, p.position(), 0x808080, 40);
                p.displayClientMessage(Component.literal("Doble Falso: " + count + " enemigos confundidos"), true);
                return true;
            }
        });

        // Pouf (MANIPULATOR) — Nube de Esporas: veneno y lentitud en area.
        HatsuRegistry.register(new HatsuTechnique("spore_cloud", NenType.MANIPULATOR, MentorRank.AVANZADO, 50F, 180, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // En dos toques: el primero te impulsa ~5 bloques hacia arriba y te suspende (caída lenta 3s);
                // el segundo arroja la nube de esporas donde apuntas, aunque ya hayas aterrizado.
                if (com.myhunterxh.hatsu.TwoStep.isArmed(p, cap, id())) {
                    com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.WITCH, 6);
                    Vec3 at = com.myhunterxh.hatsu.HatsuImpact.lookImpact(p, 18.0);
                    com.myhunterxh.hatsu.NenZone.spawn(p.serverLevel(), at, 4.0, 120, 20, type(), p,
                            com.myhunterxh.hatsu.NenZone.Kind.POISON, scaled(2.0F));
                    p.removeEffect(MobEffects.SLOW_FALLING);
                    return true;
                }
                // Primer tiempo: salto suspendido.
                cast(p, net.minecraft.core.particles.ParticleTypes.WITCH, 6);
                p.setDeltaMovement(p.getDeltaMovement().x, 1.0, p.getDeltaMovement().z);
                p.hurtMarked = true;
                p.fallDistance = 0.0F;
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0)); // suspensión 3s
                markPrimed(); // solo se ARMA: sin cooldown hasta el segundo toque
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
                pr.setShape("disc");     // modelo 3D de disco/sierra (encima de las partículas)
                pr.setRenderScale(0.9F + pct * 0.7F); // más grande cuanto más se cargó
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
                // Rework — Bomba Rosa: proyectil que cae en arco y detona con un cráter enorme (radio 12),
                // deja una nube de pétalos rosas y marchita (Wither 5s) a todo lo cercano al impacto.
                float dmg = scaledCharged(26.0F, pct);
                cast(p, aura(0xFF1493), 8);
                com.myhunterxh.entity.NenProjectile pr =
                        com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, 1.3F + pct * 0.5F, false);
                pr.setGravity(true);
                pr.setPowerSphere(true); // Bomba Rosa: esfera de poder que cae en arco y detona.
                pr.setShape("bomb");     // modelo 3D de bomba (encima de las partículas)
                pr.setRenderScale(0.9F + pct * 0.8F); // más grande cuanto más se cargó
                pr.setCraterRadius(12);            // cráter enorme (puede generar lag; es intencional)
                pr.setImpactWither(100, 6.0);      // Wither 5s a los seres cercanos al impacto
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
                // Rework — deja un clon de humo (frágil, muere de un golpe) que combate a los hostiles
                // mientras escapas. Constructo 3D propio, tintado del color del tipo de Nen.
                com.myhunterxh.entity.SmokeSoldierEntity clone = new com.myhunterxh.entity.SmokeSoldierEntity(
                        com.myhunterxh.common.registry.ModEntities.SMOKE_SOLDIER.get(), p.serverLevel());
                clone.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0.0F);
                clone.setColor(type().getColor());
                clone.setCustomName(Component.literal("§7Clon de Humo"));
                p.serverLevel().addFreshEntity(clone);
                burst(p, p.position(), 0x696969, 70);
                return true;
            }
        });

        // Ging (SPECIALIST) — Mano de Midas: convierte en oro lo que toca su aura.
        HatsuRegistry.register(new HatsuTechnique("nen_insight", NenType.SPECIALIST, MentorRank.MAESTRO, 20F, 200, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — Mano de Midas: el toque de aura del Especialista transmuta el terreno del punto
                // de mira en oro (3×3) y "dora" al ser enfilado (lo petrifica con lentitud extrema y
                // suelta oro). Un capricho de nivel maestro.
                ServerLevel level = p.serverLevel();
                cast(p, aura(0xFFD700), 6);
                Vec3 hit = com.myhunterxh.hatsu.HatsuImpact.lookImpact(p, 12.0);
                net.minecraft.core.BlockPos center = net.minecraft.core.BlockPos.containing(hit.x, hit.y - 0.1, hit.z);
                int gilded = 0;
                if (com.myhunterxh.hatsu.HatsuImpact.blockDamageEnabled()
                        && !com.myhunterxh.dimension.ArenaProtection.protectedDim(level)) {
                    double maxH = com.myhunterxh.common.config.NenConfig.COMMON.impactMaxBlockHardness.get();
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                        net.minecraft.core.BlockPos pos = center.offset(dx, 0, dz);
                        net.minecraft.world.level.block.state.BlockState st = level.getBlockState(pos);
                        if (st.isAir()) continue;
                        float h = st.getDestroySpeed(level, pos);
                        if (h < 0 || h > maxH) continue;
                        level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.GOLD_BLOCK.defaultBlockState());
                        gilded++;
                    }
                }
                LivingEntity t = targetInFront(p, 6.0);
                if (t != null) {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 6)); // "petrificado" en oro
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 3));
                    t.hurtServer(level, p.damageSources().magic(), scaled(4.0F));
                    net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(
                            level, t.getX(), t.getY() + 0.5, t.getZ(),
                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_NUGGET, 2));
                    level.addFreshEntity(drop);
                    level.sendParticles(new DustParticleOptions(0xFFD700, 1.4F),
                            t.getX(), t.getY() + 1.0, t.getZ(), 30, 0.4, 0.6, 0.4, 0.0);
                }
                burst(p, Vec3.atCenterOf(center), 0xFFD700, 30);
                p.displayClientMessage(Component.literal("§6Mano de Midas: " + gilded + " bloques dorados."), true);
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
