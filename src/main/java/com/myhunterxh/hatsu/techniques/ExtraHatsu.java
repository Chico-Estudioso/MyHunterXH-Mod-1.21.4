package com.myhunterxh.hatsu.techniques;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.dimension.ArenaProtection;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.entity.SmokeSoldierEntity;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.AuraCrystal;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuImpact;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.NenBeam;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.hatsu.NenDash;
import com.myhunterxh.hatsu.NenFlavor;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.mau.MauEffects;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.MobMinds;
import com.myhunterxh.story.BlockKeeper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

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
                return NenDash.blink(p, 8.0, type().getColor()) || fail(p, "no_way");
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
                pr.setLifesteal(0.5F, 5.0F + pct * 10.0F);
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
                for (LivingEntity t : Aim.near(p, 6.0)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(8.0F));
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 4));
                    t.setTicksFrozen(t.getTicksFrozen() + 160);
                }
                p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE,
                        p.getX(), p.getY() + 1.0, p.getZ(), 60, 2.0, 0.6, 2.0, 0.05);
                burst(p, p.position(), type().getColor(), 40);
                com.myhunterxh.hatsu.HatsuImpact.crater(p.serverLevel(), p.blockPosition(), 2);
                return true;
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
                LivingEntity t = Aim.target(p, 6.0);
                if (t == null) return fail(p, "target");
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
                Vec3 at = Aim.ground(p, 16.0);
                double r = 2.5 + pct * 2.5; // radio de la zona escala con la carga
                com.myhunterxh.hatsu.NenZone.spawn(p.serverLevel(), at, r, 100, 20, type(), p,
                        com.myhunterxh.hatsu.NenZone.Kind.FIRE, scaledCharged(3.5F, pct * 0.5F));
                return true;
            }
        });

        // Pozo de Gravedad (SPECIALIST) — agujero negro que atrae y daña en zona.
        HatsuRegistry.register(new HatsuTechnique("gravity_well", NenType.SPECIALIST, MentorRank.MAESTRO, 45F, 260, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.PORTAL, 8);
                Vec3 at = Aim.ground(p, 20.0);
                com.myhunterxh.hatsu.NenZone.spawn(p.serverLevel(), at, 5.0, 120, 5, type(), p,
                        com.myhunterxh.hatsu.NenZone.Kind.VOID, scaled(1.0F));
                // Mini-terremoto: destroza un poco la zona + partículas rosas persistentes.
                com.myhunterxh.hatsu.HatsuImpact.crater(p.serverLevel(), net.minecraft.core.BlockPos.containing(at), 4);
                p.serverLevel().sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xFF69B4, 1.4F),
                        at.x, at.y + 0.5, at.z, 40, 4.0, 1.0, 4.0, 0.0);
                // El pozo ignora la armadura (daño mágico) y precipita a todo lo que esté en el aire.
                for (LivingEntity t : Aim.near(p.serverLevel(), at, 5.0, p)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().indirectMagic(p, p), scaled(4.0F));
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
                LivingEntity t = Aim.target(p, 18.0);
                if (t == null) return fail(p, "target");
                com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, 6);
                boolean alone = Aim.near(p.serverLevel(), t.position(), 5.0, p).size() < 2;
                com.myhunterxh.hatsu.NenChain.lightning(p.serverLevel(), p, t, type().getColor(), scaled(7.0F), 5, 5.0);
                com.myhunterxh.entity.NenProjectile.visualBolt(p, type(), type().getColor(), t); // rayo 3D al objetivo
                // Si no hay más objetivos que encadenar, el rayo golpea al último una segunda vez.
                if (alone && t.isAlive()) {
                    t.invulnerableTime = 0;
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(7.0F));
                }
                return true;
            }
        });

        // Lluvia de Estrellas (EMITTER) — proyectiles que caen del cielo sobre la zona apuntada.
        HatsuRegistry.register(new HatsuTechnique("star_rain", NenType.EMITTER, MentorRank.MAESTRO, 45F, 240, 120F) {
            // Siete estrellas: una al centro, que es donde apuntas, y seis alrededor. Quien está debajo se lleva la suya y lo que le
            // salpica de las demás.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                NenFlavor.handBurst(p, ParticleTypes.END_ROD, 6);
                Vec3 at = Aim.ground(p, 24.0);
                // Bajo techo caen desde el techo.
                HitResult roof = p.level().clip(new ClipContext(at.add(0, 0.5, 0), at.add(0, 10.5, 0),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                double up = roof.getType() == HitResult.Type.MISS ? 10.0 : Math.max(1.5, roof.getLocation().y - at.y - 0.6);
                for (int i = 0; i < 7; i++) {
                    double ang = Math.toRadians(i * 60), far = i == 6 ? 0.0 : 2.0;
                    Vec3 from = at.add(Math.cos(ang) * far, up, Math.sin(ang) * far);
                    NenProjectile.spawnAt(p, type(), scaled(5.5F), from, new Vec3(0.0, -1.3, 0.0), true)
                            .setSplash(2.2, 0.5F).setVolley(true).setGravity(true).setShape("star"); // modelo 3D de estrella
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
                float dmg = scaled(6.0F * HunterAttributes.meleeMult(cap)); // la cuchilla es de aura: da igual el arma
                Vec3 look = p.getLookAngle();
                boolean any = false;
                for (LivingEntity t : Aim.near(p, 7.0)) {
                    Vec3 to = t.getBoundingBox().getCenter().subtract(p.getEyePosition());
                    if (to.normalize().dot(look) < 0.35 || !p.hasLineOfSight(t)) continue; // solo dentro del arco frontal
                    t.hurtServer(level, p.damageSources().playerAttack(p), dmg);
                    burst(p, t.position(), 0xFFD700, 14);
                    any = true;
                }
                // Tajo de barrido dorado delante del jugador.
                Vec3 c = p.getEyePosition().add(look.scale(2.0));
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.SWEEP_ATTACK, c.x, c.y, c.z, 3, 1.0, 0.4, 1.0, 0.0);
                return any || fail(p, "nobody");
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
                for (LivingEntity t : Aim.near(p, 7.0)) {
                    if (!t.getBoundingBox().intersects(new AABB(p.position(), dest).inflate(1.5))) continue;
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
            @Override public HatsuCastMode castMode() { return HatsuCastMode.CHANNELED; }
            @Override public int maxChannelTicks() { return NenConfig.COMMON.hatsuChannelMaxTicks.get(); }
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return onChannelTick(p, cap, 0); }
            // Un chorro ancho que pega dos veces por segundo y echa hacia atrás: nadie se te acerca mientras lo mantienes.
            @Override public boolean onChannelTick(ServerPlayer p, INenCapability cap, int elapsed) {
                cast(p, aura(type().getColor()), 3);
                NenBeam.spray(p.serverLevel(), p, type().getColor(), 8.0, 28.0, null);
                if (elapsed % 10 != 0) return true;
                for (LivingEntity t : NenBeam.inCone(p, 8.0, 28.0)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(2.5F));
                    pushAway(p, t, 0.7);
                }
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
                LivingEntity t = Aim.target(p, 10.0);
                if (t == null) return fail(p, "target");
                // Aguja de control: chispa morada en la palma + hilo que clava al objetivo.
                cast(p, aura(0x9B30FF), 5);
                com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, t, new DustParticleOptions(0x9B30FF, 0.9F));
                com.myhunterxh.entity.NenProjectile.needleDart(p, t, 0x9B30FF); // dardo 3D teledirigido
                NenControl.bind(t, 60);
                NenControl.silence(t, 80);
                burst(p, t.position(), 0x9B30FF, 20);
                return true;
            }
        });

        // Pairo (SPECIALIST) — El Cristal: coloca un cristal de aura en el suelo donde miras.
        HatsuRegistry.register(new HatsuTechnique("aura_sense", NenType.SPECIALIST, MentorRank.PRINCIPIANTE, 20F, 300, 45F) {
            // El Cristal: vigila donde lo pongas y estalla cuando alguien se acerca (AuraCrystal).
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                Vec3 at = Aim.ground(p, 12.0);
                AuraCrystal.place(p, at, scaled(10.0F), type().getColor());
                cast(p, aura(type().getColor()), 6);
                NenFlavor.ring(p.serverLevel(), at.add(0, 1.0, 0), 1.2, aura(type().getColor()), 18);
                burst(p, at, type().getColor(), 24);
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
                if (isSecondTap()) {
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
                LivingEntity t = Aim.target(p, 16.0);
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
                float dmg = scaledCharged(4.5F, pct * 0.5F); // cargar da sobre todo más estrellas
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
                    pr.setHoming(true).setVolley(true);
                    pr.setTrailAccent(new DustParticleOptions(type().getColor(), 1.3F));
                }
                burst(p, p.getEyePosition().add(look.scale(1.2)), type().getColor(), 24);
                return true;
            }
        });

        // Shizuku (CONJURER) — Barrera de Nen: resistencia + ignifuga.
        HatsuRegistry.register(new HatsuTechnique("nen_barrier", NenType.CONJURER, MentorRank.AVANZADO, 30F, 360, 75F) {
            // Para huir: levanta un muro a tu espalda que se deshace solo a los ocho segundos, y mientras tanto aguantas más.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                cast(p, aura(0x32CD32), 6);
                NenFlavor.ring(level, p.position().add(0, 1.0, 0), 1.8, aura(0x32CD32), 22);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1)); // Resistencia II
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 160, 0));
                if (!ArenaProtection.isProtected(level, p.blockPosition())) wall(p, level);
                burst(p, p.position(), 0x32CD32, 30);
                return true;
            }
            private void wall(ServerPlayer p, ServerLevel level) {
                Vec3 back = Vec3.directionFromRotation(0.0F, p.getYRot()).scale(-1.0);
                Vec3 side = new Vec3(-back.z, 0, back.x);
                BlockKeeper wall = new BlockKeeper(level);
                for (int w = -2; w <= 2; w++) for (int h = 0; h < 3; h++) {
                    BlockPos pos = BlockPos.containing(p.position().add(back.scale(2.0)).add(side.scale(w)).add(0, h + 0.1, 0));
                    // Cristal: deja ver a quien se queda detrás y no suelta nada si lo pican.
                    if (level.getBlockState(pos).isAir() && !p.getBoundingBox().intersects(new AABB(pos))) {
                        wall.set(pos, Blocks.GREEN_STAINED_GLASS.defaultBlockState());
                    }
                }
                MauEffects.add(new MauEffects.Active() {
                    private int left = 160;
                    @Override public boolean tick() {
                        if (--left > 0) return true;
                        wall.restore();
                        return false;
                    }
                    @Override public void close() { wall.restore(); }
                });
            }
        });

        // Kortopi (CONJURER) — Doble Falso: enemigos cercanos pierden el objetivo.
        HatsuRegistry.register(new HatsuTechnique("fake_double", NenType.CONJURER, MentorRank.AVANZADO, 25F, 300, 75F) {
            // Un doble que se queda donde estabas: quien iba a por ti se va a por él.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                cast(p, aura(0x32CD32), 5);
                NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.5, ParticleTypes.LARGE_SMOKE, 14);
                MobMinds.shakeOff(p, 14.0);
                SmokeSoldierEntity.dismiss(p);
                SmokeSoldierEntity.summon(p, p.position(), type().getColor(), 12.0 + cap.getHunterLevel() * 0.4, 0.0, 240);
                burst(p, p.position(), 0x808080, 40);
                return true;
            }
        });

        // Pouf (MANIPULATOR) — Nube de Esporas: veneno y lentitud en area.
        HatsuRegistry.register(new HatsuTechnique("spore_cloud", NenType.MANIPULATOR, MentorRank.AVANZADO, 35F, 180, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // En dos toques: el primero te impulsa ~5 bloques hacia arriba y te suspende (caída lenta 3s);
                // el segundo arroja la nube de esporas donde apuntas, aunque ya hayas aterrizado.
                if (isSecondTap()) {
                    com.myhunterxh.hatsu.NenFlavor.handBurst(p, net.minecraft.core.particles.ParticleTypes.WITCH, 6);
                    Vec3 at = Aim.ground(p, 18.0);
                    com.myhunterxh.hatsu.NenZone.spawn(p.serverLevel(), at, 5.0, 120, 20, type(), p,
                            com.myhunterxh.hatsu.NenZone.Kind.POISON, scaled(5.0F));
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
                for (LivingEntity t : Aim.near(p, 8.0)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(14.0F));
                    pushAway(p, t, 2.2);
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                    NenControl.silence(t, 40); // se le corta lo que estuviera haciendo
                }
                burst(p, p.position(), 0xFFD700, 80);
                com.myhunterxh.hatsu.HatsuImpact.shockwave(p.serverLevel(), p.position());
                return true;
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
                float dmg = scaledCharged(32.0F, pct);
                cast(p, aura(0xFF1493), 8);
                com.myhunterxh.entity.NenProjectile pr =
                        com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, 1.3F + pct * 0.5F, false);
                pr.setGravity(true);
                pr.setSplash(6.0, 0.6F);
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
        HatsuRegistry.register(new HatsuTechnique("puppeteer_dance", NenType.CONJURER, MentorRank.MAESTRO, 45F, 400, 120F) {
            // Los hilos mueven a todos los que te rodean: durante seis segundos se pegan entre ellos y a ti no te tocan (MobMinds).
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                List<LivingEntity> foes = Aim.near(p, 8.0);
                if (foes.isEmpty()) return fail(p, "nobody");
                cast(p, aura(0x32CD32), 8);
                NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 3.0, aura(0x32CD32), 26);
                for (LivingEntity t : foes) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(7.0F));
                    t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
                    if (t instanceof Player) t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 2));
                }
                burst(p, p.position(), 0x32CD32, 60);
                return true;
            }
        });

        // Morel (MANIPULATOR) — Clon de Humo: invisibilidad y velocidad para escapar.
        HatsuRegistry.register(new HatsuTechnique("smoke_clone", NenType.MANIPULATOR, MentorRank.MAESTRO, 35F, 400, 120F) {
            // Desapareces y el humo se queda en tu sitio: los enemigos pelean con él mientras tú te mueves.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                cast(p, ParticleTypes.LARGE_SMOKE, 8);
                NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.8, ParticleTypes.LARGE_SMOKE, 20);
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0));
                p.addEffect(new MobEffectInstance(ModEffects.TRUE_INVISIBILITY, 200, 0));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
                MobMinds.shakeOff(p, 32.0);
                SmokeSoldierEntity.dismiss(p);
                SmokeSoldierEntity.summon(p, p.position(), type().getColor(), 20.0 + cap.getHunterLevel() * 0.6, 0.0, 200);
                burst(p, p.position(), 0x696969, 70);
                return true;
            }
        });

        // Ging (SPECIALIST) — Mano de Midas: convierte en oro lo que toca su aura.
        HatsuRegistry.register(new HatsuTechnique("nen_insight", NenType.SPECIALIST, MentorRank.MAESTRO, 40F, 400, 120F) {
            // Mano de Midas: a un enemigo lo baña en oro cinco segundos, clavado y soltando pepitas; un bloque lo vuelve mena de oro.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                LivingEntity t = Aim.target(p, 10.0);
                Vec3 where;
                if (t != null) {
                    where = t.position();
                    NenControl.bind(t, 100);
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
                    t.hurtServer(level, p.damageSources().indirectMagic(p, p), scaled(12.0F));
                    level.addFreshEntity(new ItemEntity(level, t.getX(), t.getY() + 0.5, t.getZ(),
                            new ItemStack(Items.GOLD_NUGGET, 3 + p.getRandom().nextInt(4))));
                } else {
                    if (!(p.pick(10.0, 1.0F, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) {
                        return fail(p, "target_or_block");
                    }
                    BlockPos pos = hit.getBlockPos();
                    BlockState st = level.getBlockState(pos);
                    float hardness = st.getDestroySpeed(level, pos);
                    if (!HatsuImpact.blockDamageEnabled() || ArenaProtection.isProtected(level, pos)) return fail(p, "protected");
                    if (hardness < 0 || hardness > NenConfig.COMMON.impactMaxBlockHardness.get() || st.hasBlockEntity()) return fail(p, "too_hard");
                    level.setBlockAndUpdate(pos, Blocks.GOLD_ORE.defaultBlockState());
                    where = Vec3.atBottomCenterOf(pos);
                }
                cast(p, aura(0xFFD700), 6);
                level.sendParticles(new DustParticleOptions(0xFFD700, 1.4F), where.x, where.y + 1.0, where.z, 30, 0.4, 0.6, 0.4, 0.0);
                burst(p, where, 0xFFD700, 30);
                return true;
            }
        });
    }

    // ── Helpers (identicos al resto de tiers) ──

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
