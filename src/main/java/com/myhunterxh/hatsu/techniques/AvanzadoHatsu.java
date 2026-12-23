package com.myhunterxh.hatsu.techniques;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Tecnicas Hatsu de los mentores AVANZADO (fase 4.3). */
public final class AvanzadoHatsu {

    private AvanzadoHatsu() {}

    public static void register() {
        // ── MANIPULATOR (Illumi, tecnica 2) ──
        HatsuRegistry.register(new HatsuTechnique("hypnotic_needle", NenType.MANIPULATOR, MentorRank.AVANZADO, 55F, 300, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — Aguja hipnótica: clava una aguja de control en el objetivo enfilado.
                //  • Objetivo con aura (Nen): lo aturde (bloqueo de Nen) y lo ciega 3s.
                //  • Enemigo hostil: pasa a luchar por ti contra otros hostiles.
                //  • Criatura normal: cae al instante con un botín extra (estilo Saqueo III).
                LivingEntity t = targetInFront(p, 6.0);
                if (!(t instanceof Mob mob)) return false;
                ServerLevel level = p.serverLevel();
                cast(p, aura(0x9B30FF), 5);
                com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, mob, new DustParticleOptions(0x9B30FF, 0.9F));
                com.myhunterxh.entity.NenProjectile.needleDart(p, mob, 0x9B30FF); // dardo 3D teledirigido
                burst(p, mob.position(), 0x9B30FF, 20);

                INenCapability tc = mob.getData(ModCapabilities.NEN);
                boolean auraTarget = tc != null && tc.isNenUnlocked();
                if (auraTarget) {
                    tc.setCollapseLockout(60); // aturdido: Nen bloqueado 3s
                    mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                    mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4));
                    mob.setTarget(null);
                    p.displayClientMessage(Component.literal("§5Aguja hipnótica: objetivo aturdido."), true);
                    return true;
                }
                if (mob instanceof net.minecraft.world.entity.monster.Enemy) {
                    // Aliado temporal: busca otro hostil cercano y lo enfrenta a él.
                    Mob foe = null;
                    double bestSq = 16.0 * 16.0;
                    for (Mob m : level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(16.0))) {
                        if (m == mob || !m.isAlive() || !(m instanceof net.minecraft.world.entity.monster.Enemy)) continue;
                        double sq = m.distanceToSqr(mob);
                        if (sq < bestSq) { bestSq = sq; foe = m; }
                    }
                    mob.setTarget(foe);
                    mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1));
                    mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
                    mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
                    p.displayClientMessage(Component.literal("§5Aguja hipnótica: enemigo bajo tu control."), true);
                    return true;
                }
                // Criatura normal: ejecución instantánea (suelta su botín al morir).
                mob.hurtServer(level, p.damageSources().playerAttack(p), mob.getMaxHealth() * 4.0F + 1000.0F);
                p.displayClientMessage(Component.literal("§5Aguja hipnótica: objetivo eliminado."), true);
                return true;
            }
        });

        // ── ENHANCER (Biscuit) ──
        HatsuRegistry.register(new HatsuTechnique("muscle_reinforce", NenType.ENHANCER, MentorRank.AVANZADO, 25F, 200, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                int dur = 300 + (int) (pct * 300);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, dur, 2)); // Resistencia III
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, 1));       // Fuerza II
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, dur, 2));               // salto elevado
                // Aura del Potenciador reforzando los músculos.
                cast(p, aura(0xFFD700), 6 + (int) (pct * 6));
                burst(p, p.position(), 0xFFD700, 25);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("nen_regen_boost", NenType.ENHANCER, MentorRank.AVANZADO, 0F, 300, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — activa la técnica de Ko: concentra el aura y deja "armado" el próximo golpe
                // cuerpo a cuerpo con Ko (multiplicador de daño del Ko). El Hatsu la concede directamente.
                cap.setKoArmed(true);
                p.serverLevel().playSound(null, p.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("block.anvil.land"),
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.8F);
                cast(p, aura(0xFFD700), 8);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.2, aura(0xFFD700), 20);
                burst(p, p.position(), 0xFFD700, 24);
                p.displayClientMessage(Component.literal("§6¡Ko armado! El próximo golpe concentra todo el aura."), true);
                return true;
            }
        });

        // ── TRANSMUTER (Hisoka) ──
        HatsuRegistry.register(new HatsuTechnique("bungee_gum", NenType.TRANSMUTER, MentorRank.AVANZADO, 23F, 80, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — Goma-Goma tipo "Spiderman": engancha hasta 40 bloques. Si apuntas a un ser
                // vivo, tira de ti hacia él y lo ciega 2s; si apuntas a un bloque, te columpias hacia el
                // punto de anclaje.
                ServerLevel level = p.serverLevel();
                LivingEntity t = targetInFront(p, 40.0);
                Vec3 anchor;
                if (t != null) {
                    anchor = t.getBoundingBox().getCenter();
                    t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0)); // Oscuridad 2s
                    com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, t, new DustParticleOptions(0x1E90FF, 1.2F));
                } else {
                    anchor = com.myhunterxh.hatsu.HatsuImpact.lookImpact(p, 40.0);
                }
                Vec3 dir = anchor.subtract(p.getEyePosition());
                if (dir.lengthSqr() < 1.0E-4) return false;
                Vec3 pull = dir.normalize().scale(2.4);
                p.setDeltaMovement(pull.x, Math.max(0.5, pull.y + 0.35), pull.z);
                p.hurtMarked = true;
                p.fallDistance = 0.0F;
                p.connection.send(new ClientboundSetEntityMotionPacket(p));
                // Hilo elástico azul desde el ojo hasta el punto de anclaje.
                Vec3 eye = p.getEyePosition();
                Vec3 seg = anchor.subtract(eye);
                int n = Math.max(4, (int) seg.length());
                DustParticleOptions thread = new DustParticleOptions(0x1E90FF, 1.0F);
                for (int i = 1; i <= n; i++) {
                    Vec3 q = eye.add(seg.scale((double) i / n));
                    level.sendParticles(thread, q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                cast(p, aura(0x1E90FF), 6);
                burst(p, anchor, 0x1E90FF, 15);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("texture_surprise", NenType.TRANSMUTER, MentorRank.AVANZADO, 20F, 200, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Textura sorpresa: parpadeo de aura al fundirse con el entorno (invisibilidad).
                cast(p, aura(0x1E90FF), 6);
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0));
                // Invisibilidad VERDADERA: oculta también armadura/objetos (render cliente). + curación.
                p.addEffect(new MobEffectInstance(com.myhunterxh.common.registry.ModEffects.TRUE_INVISIBILITY, 200, 0));
                p.heal(4.0F);
                cap.setEnActive(false);
                burst(p, p.position(), 0x1E90FF, 15);
                return true;
            }
        });

        // ── EMITTER (Razor) ──
        // Nen Ball: lanza un PROYECTIL de aura con estela (no hitscan). Mas carga = mas dano y velocidad.
        HatsuRegistry.register(new HatsuTechnique("nen_ball", NenType.EMITTER, MentorRank.AVANZADO, 30F, 100, 75F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                float dmg = scaledCharged(14.0F, pct);
                float speed = 1.4F + pct * 0.9F;
                // El proyectil lleva el tipo de la técnica (EMITTER): su impacto es la firma de ese tipo.
                cast(p, aura(type().getColor()), 8);
                com.myhunterxh.entity.NenProjectile pr =
                        com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, speed, pct > 0.5F);
                pr.setPowerSphere(true); // Bola de aura de Razor: esfera de poder en vuelo.
                pr.setRenderScale(0.85F + pct * 0.7F); // más grande cuanto más se cargó
                pr.setTrailAccent(new DustParticleOptions(type().getColor(), 1.6F));
                burst(p, p.getEyePosition().add(p.getLookAngle().scale(0.8)), type().getColor(), 16);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("devils_gallery", NenType.EMITTER, MentorRank.AVANZADO, 20F, 160, 75F) {
            void deflect(ServerPlayer p) {
                for (Projectile proj : p.level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(6.0))) {
                    proj.discard();
                }
            }
            @Override public com.myhunterxh.hatsu.HatsuCastMode castMode() {
                return com.myhunterxh.hatsu.HatsuCastMode.CHANNELED;
            }
            @Override public int maxChannelTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChannelMaxTicks.get();
            }
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Barrera sostenida: mientras la mantengas, destruye los proyectiles cercanos.
                deflect(p);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
                cast(p, aura(type().getColor()), 6);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 2.5, aura(type().getColor()), 28);
                burst(p, p.position(), 0xFF2020, 30);
                return true;
            }
            @Override public boolean onChannelTick(ServerPlayer p, INenCapability cap, int elapsed) {
                deflect(p);
                if (elapsed % 4 == 0) {
                    com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 2.5,
                            aura(type().getColor()), 14);
                }
                return true;
            }
        });

        // ── CONJURER (Shizuku) ──
        HatsuRegistry.register(new HatsuTechnique("deme_chan", NenType.CONJURER, MentorRank.AVANZADO, 15F, 120, 70F) {
            // Rework — Deme-chan: objeto conjurado que aspira durante ~20s mientras lo mantienes.
            // Cada segundo succiona objetos y orbes de experiencia cercanos hacia ti y drena vida de
            // los enemigos próximos para curarte (objetos / vida / utilidad).
            void vacuum(ServerPlayer p) {
                ServerLevel level = p.serverLevel();
                for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(10.0))) {
                    if (item.distanceToSqr(p) < 2.25) {
                        ItemStack stack = item.getItem().copy();
                        if (p.getInventory().add(stack)) item.discard();
                    } else {
                        Vec3 to = p.position().add(0, 0.5, 0).subtract(item.position()).normalize().scale(0.5);
                        item.setDeltaMovement(to);
                        item.setPickUpDelay(0);
                    }
                }
                for (net.minecraft.world.entity.ExperienceOrb orb :
                        level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, p.getBoundingBox().inflate(10.0))) {
                    Vec3 to = p.position().add(0, 0.5, 0).subtract(orb.position()).normalize().scale(0.6);
                    orb.setDeltaMovement(to);
                }
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        p.getBoundingBox().inflate(4.0), x -> x != p && x.isAlive())) {
                    e.hurtServer(level, p.damageSources().magic(), 1.0F);
                    p.heal(1.0F);
                }
                cast(p, aura(0x32CD32), 4);
                com.myhunterxh.hatsu.NenFlavor.ring(level, p.position().add(0, 1.0, 0), 2.0, aura(0x32CD32), 16);
            }
            @Override public com.myhunterxh.hatsu.HatsuCastMode castMode() {
                return com.myhunterxh.hatsu.HatsuCastMode.CHANNELED;
            }
            @Override public int maxChannelTicks() { return 400; } // ~20s
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                vacuum(p);
                burst(p, p.position(), 0x32CD32, 20);
                return true;
            }
            @Override public boolean onChannelTick(ServerPlayer p, INenCapability cap, int elapsed) {
                if (elapsed % 20 == 0) vacuum(p);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("nen_shield", NenType.CONJURER, MentorRank.AVANZADO, 30F, 300, 70F) {
            // Rework — Escudo de Nen conjurado que flota delante del jugador: mientras lo mantengas
            // (hasta ~5s) destruye los proyectiles que llegan de frente y aporta Resistencia.
            void guard(ServerPlayer p) {
                Vec3 look = p.getLookAngle();
                for (Projectile proj : p.level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(5.0))) {
                    Vec3 to = proj.position().subtract(p.getEyePosition());
                    if (to.dot(look) > 0) proj.discard(); // solo lo que viene por delante
                }
                // Disco de aura flotante delante del jugador (el "escudo").
                Vec3 c = p.getEyePosition().add(look.scale(1.6));
                Vec3 up = new Vec3(0, 1, 0);
                Vec3 right = look.cross(up).normalize();
                Vec3 realUp = right.cross(look).normalize();
                ServerLevel level = p.serverLevel();
                for (int i = 0; i < 24; i++) {
                    double a = (Math.PI * 2.0 / 24) * i;
                    Vec3 q = c.add(right.scale(Math.cos(a) * 1.1)).add(realUp.scale(Math.sin(a) * 1.1));
                    level.sendParticles(new com.myhunterxh.particle.AuraParticleOptions(0x32CD32),
                            q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            @Override public com.myhunterxh.hatsu.HatsuCastMode castMode() {
                return com.myhunterxh.hatsu.HatsuCastMode.CHANNELED;
            }
            @Override public int maxChannelTicks() { return 100; } // ~5s
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                cast(p, aura(0x32CD32), 6);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 2));
                guard(p);
                burst(p, p.position(), 0x32CD32, 20);
                return true;
            }
            @Override public boolean onChannelTick(ServerPlayer p, INenCapability cap, int elapsed) {
                guard(p);
                if (elapsed % 20 == 0) {
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 2));
                }
                return true;
            }
        });

        // ── CONJURER (Kortopi) ──
        HatsuRegistry.register(new HatsuTechnique("gallery_fake", NenType.CONJURER, MentorRank.AVANZADO, 20F, 200, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return executeCharged(p, cap, 0F); }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                net.minecraft.world.phys.HitResult hr = p.pick(6.0, 1.0F, false);
                if (hr instanceof net.minecraft.world.phys.BlockHitResult bhr) {
                    net.minecraft.world.level.block.state.BlockState st = p.level().getBlockState(bhr.getBlockPos());
                    net.minecraft.world.item.Item item = st.getBlock().asItem();
                    if (item != net.minecraft.world.item.Items.AIR) {
                        // Bloques más duros/valiosos exigen más carga de aura (20 → ~60).
                        float hardness = st.getDestroySpeed(p.level(), bhr.getBlockPos());
                        float req = Math.min(1.0F, Math.max(0.0F, hardness / 5.0F));
                        if (pct + 0.001F < req) {
                            p.displayClientMessage(Component.literal("§7Gallery Fake: carga más aura para copiar §f"
                                    + st.getBlock().getName().getString()), true);
                            return false;
                        }
                        p.getInventory().add(new ItemStack(item, 1));
                        cast(p, aura(0x32CD32), 8);
                        com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.6, aura(0x32CD32), 16);
                        burst(p, p.position(), 0x32CD32, 60);
                        p.displayClientMessage(Component.literal("§aGallery Fake: copia perfecta de §f"
                                + st.getBlock().getName().getString()), true);
                        return true;
                    }
                }
                p.displayClientMessage(Component.literal("§7Gallery Fake: mira a un bloque para copiarlo."), true);
                return false;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("copy_object", NenType.CONJURER, MentorRank.AVANZADO, 30F, 200, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return executeCharged(p, cap, 0F); }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                ItemStack held = p.getMainHandItem();
                if (held.isEmpty()) return false;
                // Objetos encantados o de alta rareza requieren carga máxima (30 → ~90).
                boolean valuable = held.isEnchanted() || held.getRarity() != net.minecraft.world.item.Rarity.COMMON;
                if (valuable && pct < 0.95F) {
                    p.displayClientMessage(Component.literal(
                            "§7Copiar Objeto: los objetos encantados o raros necesitan carga máxima."), true);
                    return false;
                }
                ItemStack copy = held.copy();
                copy.setCount(1);
                p.getInventory().add(copy);
                cast(p, aura(0x32CD32), 6);
                burst(p, p.position(), 0x32CD32, 20);
                return true;
            }
        });

        // ── MANIPULATOR (Pouf) ──
        HatsuRegistry.register(new HatsuTechnique("scale_powder", NenType.MANIPULATOR, MentorRank.AVANZADO, 30F, 160, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Escamas de Pouf: polvo morado que se esparce desde la mano y cae alrededor.
                cast(p, net.minecraft.core.particles.ParticleTypes.WITCH, 8);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.2, 0), 3.0,
                        net.minecraft.core.particles.ParticleTypes.WITCH, 24);
                int affected = 0;
                for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class,
                        p.getBoundingBox().inflate(6.0), e -> e != p && e.isAlive())) {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2)); // Lentitud III
                    t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0));
                    affected++;
                }
                burst(p, p.position(), 0x9B30FF, 40);
                com.myhunterxh.hatsu.HatsuImpact.crater(p.serverLevel(), p.blockPosition(), 2);
                return affected > 0;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("spiritual_message", NenType.MANIPULATOR, MentorRank.AVANZADO, 10F, 120, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Rework — Lanzamiento guiado: proyecta el arma en mano hasta 7 bloques. Con espada/hacha
                // asesta un golpe guiado (daño del arma +5, o +7 si está imbuida/encantada o con En). Con
                // pico, excava un 3×3 en el punto de mira.
                ItemStack held = p.getMainHandItem();
                if (held.isEmpty()) {
                    p.displayClientMessage(Component.literal("§7Lanzamiento guiado: necesitas un arma o pico en mano."), true);
                    return false;
                }
                ServerLevel level = p.serverLevel();
                if (held.is(net.minecraft.tags.ItemTags.PICKAXES)) {
                    Vec3 impact = com.myhunterxh.hatsu.HatsuImpact.lookImpact(p, 7.0);
                    net.minecraft.core.BlockPos center = net.minecraft.core.BlockPos.containing(impact);
                    if (com.myhunterxh.hatsu.HatsuImpact.blockDamageEnabled()
                            && !com.myhunterxh.dimension.ArenaProtection.isProtected(level, center)) {
                        double maxH = com.myhunterxh.common.config.NenConfig.COMMON.impactMaxBlockHardness.get();
                        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                            net.minecraft.core.BlockPos pos = center.offset(dx, dy, dz);
                            net.minecraft.world.level.block.state.BlockState st = level.getBlockState(pos);
                            if (st.isAir()) continue;
                            float h = st.getDestroySpeed(level, pos);
                            if (h < 0 || h > maxH) continue;
                            level.destroyBlock(pos, true);
                        }
                    }
                    cast(p, aura(0x9B30FF), 6);
                    burst(p, impact, 0x9B30FF, 24);
                    return true;
                }
                boolean isWeapon = held.is(net.minecraft.tags.ItemTags.SWORDS) || held.is(net.minecraft.tags.ItemTags.AXES);
                if (!isWeapon) {
                    p.displayClientMessage(Component.literal("§7Lanzamiento guiado: solo funciona con espadas, hachas o picos."), true);
                    return false;
                }
                LivingEntity t = targetInFront(p, 7.0);
                if (t == null) {
                    p.displayClientMessage(Component.literal("§7Lanzamiento guiado: no hay objetivo a 7 bloques."), true);
                    return false;
                }
                float base = held.is(net.minecraft.tags.ItemTags.AXES) ? 7.0F : 6.0F;
                boolean imbued = held.isEnchanted() || cap.isEnActive();
                float dmg = scaled(base + (imbued ? 7.0F : 5.0F));
                t.hurtServer(level, p.damageSources().playerAttack(p), dmg);
                // Estela del arma "volando" hacia el objetivo.
                Vec3 eye = p.getEyePosition();
                Vec3 seg = t.getBoundingBox().getCenter().subtract(eye);
                int n = Math.max(3, (int) seg.length());
                DustParticleOptions trail = new DustParticleOptions(0x9B30FF, 1.2F);
                for (int i = 1; i <= n; i++) {
                    Vec3 q = eye.add(seg.scale((double) i / n));
                    level.sendParticles(trail, q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                cast(p, aura(0x9B30FF), 5);
                burst(p, t.position(), 0x9B30FF, 18);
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

    private static void pushAway(ServerPlayer p, LivingEntity target, double strength) {
        Vec3 dir = target.position().subtract(p.position()).normalize();
        target.push(dir.x * strength, 0.4, dir.z * strength);
        target.hurtMarked = true;
    }

    private static String direction(ServerPlayer p, LivingEntity target) {
        double dx = target.getX() - p.getX();
        double dz = target.getZ() - p.getZ();
        if (Math.abs(dx) > Math.abs(dz)) {
            return dx > 0 ? "Este" : "Oeste";
        }
        return dz > 0 ? "Sur" : "Norte";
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
