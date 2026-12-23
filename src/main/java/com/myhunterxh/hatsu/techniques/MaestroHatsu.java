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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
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
                for (LivingEntity t : nearbyLiving(p, radius)) {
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
            // Rework — Quiebra Montañas: un puñetazo perforante de aura que atraviesa todo en línea recta
            // (alcance 9→12 cargable), destruye el terreno en un radio de 4 al final y golpea a todos
            // los seres del trayecto. 10 de daño (14 con En/aura activada).
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                ServerLevel level = p.serverLevel();
                double range = 9.0 + pct * 3.0; // 9..12
                Vec3 eye = p.getEyePosition();
                Vec3 end = com.myhunterxh.hatsu.HatsuImpact.lookImpact(p, range);
                float dmg = scaled(cap.isEnActive() ? 14.0F : 10.0F);
                for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(eye, end).inflate(1.2), e -> e != p && e.isAlive())) {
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
        HatsuRegistry.register(new HatsuTechnique("double_orb", NenType.TRANSMUTER, MentorRank.MAESTRO, 70F, 200, 110F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return executeCharged(p, cap, 0F); }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                // Dos orbes que se lanzan hacia donde miras y DETONAN al impactar. Cargar sube daño/tamaño.
                cast(p, aura(type().getColor()), 8 + (int) (pct * 8));
                float dmg = scaledCharged(16.0F, pct);
                net.minecraft.world.phys.Vec3 look = p.getLookAngle();
                net.minecraft.world.phys.Vec3 side = new net.minecraft.world.phys.Vec3(-look.z, 0, look.x)
                        .normalize().scale(0.6);
                for (int i = 0; i < 2; i++) {
                    net.minecraft.world.phys.Vec3 dir = look.add(i == 0 ? side : side.scale(-1)).normalize();
                    com.myhunterxh.entity.NenProjectile pr =
                            com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, 1.4F + pct * 0.6F, false);
                    pr.setPowerSphere(true);
                    pr.setRenderScale(0.9F + pct * 0.6F); // más grande cuanto más se cargó
                    pr.setTrailAccent(new DustParticleOptions(type().getColor(), 1.6F + pct));
                    pr.setDeltaMovement(dir.scale(1.4 + pct * 0.6));
                }
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("rhythm_echo", NenType.TRANSMUTER, MentorRank.MAESTRO, 40F, 200, 110F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — Dragón Dive: una cabeza de dragón de aura morada se lanza a velocidad media,
                // golpea con fuerza (26) y arrasa el terreno en un radio de 6 al impactar.
                cast(p, aura(0x8A2BE2), 8);
                float dmg = scaled(26.0F);
                com.myhunterxh.entity.NenProjectile pr =
                        com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, 1.15F, false);
                pr.setColorRgb(0x8A2BE2);
                pr.setPowerSphere(true);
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
                for (LivingEntity t : nearbyLiving(p, 5.0 + pct * 4.0)) {
                    t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaledCharged(8.0F, pct));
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
                LivingEntity t = targetInFront(p, 12.0);
                if (t == null) return false;
                // Absorción: haz rojo que conecta al objetivo con la mano y le drena el aura.
                cast(p, aura(0xFF2020), 6);
                com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, t, new DustParticleOptions(0xFF2020, 1.2F));
                INenCapability tc = t.getData(ModCapabilities.NEN);
                if (tc != null && tc.isNenUnlocked()) {
                    float drained = tc.getCurrentAura() * 0.4F;
                    tc.setCurrentAura(tc.getCurrentAura() - drained);
                    cap.addAura(drained);
                    if (t instanceof ServerPlayer sp) com.myhunterxh.nen.capability.NenCapabilityProvider.sync(sp);
                }
                // Parálisis breve (1s): lentitud severa que corta el movimiento.
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 6));
                t.hurtServer(p.serverLevel(), p.damageSources().playerAttack(p), scaled(6.0F));
                burst(p, t.position(), 0xFF2020, 25);
                return true;
            }
        });

        // ── CONJURER (Neferpitou) ──
        HatsuRegistry.register(new HatsuTechnique("doctor_blythe", NenType.CONJURER, MentorRank.MAESTRO, 35F, 300, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                // Rework — Doctor Blythe: conjura un área curativa verde. Cura de golpe y otorga
                // Regeneración 30s SOLO a aliados (tú y otros jugadores) dentro del área; los enemigos
                // no reciben nada.
                float heal = 8.0F * (1.0F + pct * 1.5F);
                int regenDur = 600; // 30 s
                int amp = pct > 0.6F ? 2 : 1;
                double range = 64.0 + pct * 64.0; // distancia^2; mas carga, mas alcance al equipo
                p.heal(heal);
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenDur, amp));
                for (Player ally : p.level().players()) {
                    if (ally != p && ally.distanceToSqr(p) <= range) {
                        ally.heal(heal);
                        ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenDur, amp));
                    }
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
        HatsuRegistry.register(new HatsuTechnique("terpsichora", NenType.CONJURER, MentorRank.MAESTRO, 50F, 300, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Terpsícora: marioneta conjurada que acelera los movimientos del jugador.
                cast(p, aura(0x32CD32), 6);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.6, aura(0x32CD32), 18);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 2));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 1));
                p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 160, 1));
                burst(p, p.position(), 0x32CD32, 40);
                return true;
            }
        });

        // ── MANIPULATOR (Morel) ──
        HatsuRegistry.register(new HatsuTechnique("deep_purple", NenType.MANIPULATOR, MentorRank.MAESTRO, 70F, 240, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — Deep Purple: invoca 7 "soldados de humo" aliados (estadísticas de hierro) que
                // patrullan la zona y combaten a los hostiles. Reutilizamos golems de hierro marcados como
                // creados por el jugador (no te atacan) con un aura de humo morado.
                ServerLevel level = p.serverLevel();
                cast(p, aura(type().getColor()), 8);
                int spawned = 0;
                for (int i = 0; i < 7; i++) {
                    double ang = (Math.PI * 2.0 / 7) * i;
                    double dx = Math.cos(ang) * 2.5, dz = Math.sin(ang) * 2.5;
                    net.minecraft.world.entity.animal.IronGolem golem = new net.minecraft.world.entity.animal.IronGolem(
                            net.minecraft.world.entity.EntityType.IRON_GOLEM, level);
                    golem.setPlayerCreated(true);
                    golem.moveTo(p.getX() + dx, p.getY(), p.getZ() + dz, p.getYRot(), 0.0F);
                    golem.setCustomName(Component.literal("§5Soldado de Humo"));
                    level.addFreshEntity(golem);
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                            golem.getX(), golem.getY() + 1.0, golem.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
                    spawned++;
                }
                p.displayClientMessage(Component.literal("§5Deep Purple: " + spawned + " soldados de humo invocados."), true);
                burst(p, p.position(), type().getColor(), 40);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("smoky_jail", NenType.MANIPULATOR, MentorRank.MAESTRO, 60F, 240, 120F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — Cárcel de humo: proyecta una jaula de humo sobre el objetivo enfilado. Lo
                // aprisiona 6s (inmóvil) y lo asfixia ~2/s ignorando armadura y aura (efecto Wither, y
                // bloqueo de Nen para saltarse el aura defensiva).
                ServerLevel level = p.serverLevel();
                LivingEntity t = targetInFront(p, 24.0);
                if (t == null) {
                    p.displayClientMessage(Component.literal("§7Cárcel de humo: no hay objetivo enfilado."), true);
                    return false;
                }
                cast(p, net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, 6);
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 9));
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 4));
                t.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 1)); // asfixia, ignora armadura
                INenCapability tc = t.getData(ModCapabilities.NEN);
                if (tc != null) tc.setCollapseLockout(120); // ignora aura: Nen bloqueado 6s
                // Jaula de humo alrededor del objetivo.
                com.myhunterxh.hatsu.NenControl.ensnare(level, t.position(), 2.0, 120, p, type().getColor());
                com.myhunterxh.hatsu.NenFlavor.ring(level, t.position().add(0, 0.5, 0), 1.6,
                        net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, 20);
                // Estela de humo desde la mano hasta el objetivo.
                Vec3 eye = p.getEyePosition();
                Vec3 seg = t.getBoundingBox().getCenter().subtract(eye);
                int n = Math.max(4, (int) seg.length());
                for (int i = 1; i <= n; i++) {
                    Vec3 q = eye.add(seg.scale((double) i / n));
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0.0);
                }
                burst(p, t.position(), type().getColor(), 30);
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
                // Mimetismo del Especialista: destello rosa en la palma antes de relanzar la técnica.
                cast(p, aura(0xFF69B4), 8);
                burst(p, p.position(), 0xFF69B4, 40);
                return copied.execute(p, cap);
            }

            /** Si copia una técnica de dos toques, también se ve su espera (la goma del Bungee Gum). */
            @Override public void onArmedTick(ServerPlayer p, INenCapability cap, LivingEntity target) {
                com.myhunterxh.hatsu.HatsuTechnique copied =
                        com.myhunterxh.hatsu.HatsuRegistry.get(cap.getLastHatsu());
                if (copied != null && copied != this) copied.onArmedTick(p, cap, target);
            }
        });
        HatsuRegistry.register(new HatsuTechnique("aura_reading", NenType.SPECIALIST, MentorRank.MAESTRO, 10F, 100, 150F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Lectura de aura: anillo tenue a la altura de los ojos del Especialista al "leer".
                cast(p, aura(type().getColor()), 4);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.getEyePosition(), 0.7, aura(type().getColor()), 14);
                LivingEntity t = targetInFront(p, 32.0);
                if (t == null) return false;
                // Rework — el análisis se entrega en un libro escrito con el informe completo del objetivo.
                INenCapability tc = t.getData(ModCapabilities.NEN);
                String body;
                if (tc != null && tc.isNenUnlocked()) {
                    body = t.getName().getString() + "\n\n"
                            + "Tipo: " + tc.getNenType().getDisplayName() + "\n"
                            + "Nivel de cazador: " + tc.getHunterLevel() + "\n"
                            + "Aura: " + (int) tc.getCurrentAura() + " / " + (int) tc.getMaxAura();
                } else {
                    body = t.getName().getString() + "\n\nSin Nen detectable.";
                }
                ItemStack book = new ItemStack(net.minecraft.world.item.Items.WRITTEN_BOOK);
                java.util.List<net.minecraft.server.network.Filterable<Component>> pages =
                        java.util.List.of(net.minecraft.server.network.Filterable.passThrough(Component.literal(body)));
                net.minecraft.world.item.component.WrittenBookContent content =
                        new net.minecraft.world.item.component.WrittenBookContent(
                                net.minecraft.server.network.Filterable.passThrough("Lectura de Aura"),
                                p.getGameProfile().getName(), 0, pages, true);
                book.set(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT, content);
                if (!p.getInventory().add(book)) p.drop(book, false);
                p.displayClientMessage(Component.literal("§bLectura de aura registrada en un libro."), true);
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

    /** Sabor de casteo: emite el acento desde la palma al lanzar (coherencia casteo↔efecto). */
    private static void cast(ServerPlayer p, net.minecraft.core.particles.ParticleOptions accent, int count) {
        com.myhunterxh.hatsu.NenFlavor.handBurst(p, accent, count);
    }

    /** Partícula de aura del mod teñida a un color (recoloreable). */
    private static com.myhunterxh.particle.AuraParticleOptions aura(int rgb) {
        return new com.myhunterxh.particle.AuraParticleOptions(rgb);
    }
}
