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
        HatsuRegistry.register(new HatsuTechnique("hypnotic_needle", NenType.MANIPULATOR, MentorRank.AVANZADO, 30F, 240, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = targetInFront(p, 6.0);
                if (!(t instanceof Mob mob)) return false;
                mob.setTarget(null);
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 1));
                // Aguja hipnótica: chispa morada en la palma + hilo fino que clava al objetivo.
                cast(p, aura(0x9B30FF), 5);
                com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, mob, new DustParticleOptions(0x9B30FF, 0.9F));
                burst(p, mob.position(), 0x9B30FF, 20);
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
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                // Restaura mas aura cuanto mas se carga (50% -> 100% del maximo).
                cap.addAura(cap.getMaxAura() * (0.5F + pct * 0.5F));
                // Aura reabsorbiéndose: brote en la palma + anillo que se cierra hacia el jugador.
                cast(p, aura(0xFFD700), 6);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.5, aura(0xFFD700), 18);
                burst(p, p.position(), 0xFFD700, 20);
                return true;
            }
        });

        // ── TRANSMUTER (Hisoka) ──
        HatsuRegistry.register(new HatsuTechnique("bungee_gum", NenType.TRANSMUTER, MentorRank.AVANZADO, 20F, 80, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = targetInFront(p, 24.0);
                if (t == null) return false;
                // Goma elástica: hilo azul de la mano al objetivo que tira del jugador hacia él.
                cast(p, aura(0x1E90FF), 6);
                com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, t, new DustParticleOptions(0x1E90FF, 1.2F));
                Vec3 dir = t.position().subtract(p.position()).normalize().scale(1.6);
                p.setDeltaMovement(dir.x, 0.4, dir.z);
                p.hurtMarked = true;
                p.connection.send(new ClientboundSetEntityMotionPacket(p));
                burst(p, t.position(), 0x1E90FF, 15);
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
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                int sucked = 0;
                for (ItemEntity item : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(8.0))) {
                    ItemStack stack = item.getItem().copy();
                    if (p.getInventory().add(stack)) {
                        item.discard();
                        sucked++;
                    }
                }
                // Deme-chan: aspiradora conjurada; anillo verde que succiona hacia el jugador.
                cast(p, aura(0x32CD32), 6);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 2.0, aura(0x32CD32), 20);
                burst(p, p.position(), 0x32CD32, 20);
                p.displayClientMessage(Component.literal("Deme-chan aspira " + sucked + " objetos"), true);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("nen_shield", NenType.CONJURER, MentorRank.AVANZADO, 25F, 300, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Escudo de Nen conjurado: cúpula verde alrededor del jugador.
                cast(p, aura(0x32CD32), 6);
                com.myhunterxh.hatsu.NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.8, aura(0x32CD32), 22);
                com.myhunterxh.hatsu.NenFlavor.shockwave(p.serverLevel(), p.position().add(0, 0.1, 0), 0x32CD32, 3.6F, true);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 2));
                burst(p, p.position(), 0x32CD32, 25);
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
                // Mensaje espiritual: pulso tenue de aura del Manipulador al sondear.
                cast(p, aura(0x9B30FF), 4);
                LivingEntity best = null;
                float bestAura = -1F;
                for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(64.0))) {
                    if (e == p) continue;
                    INenCapability c = e.getData(ModCapabilities.NEN);
                    if (c != null && c.isNenUnlocked() && c.getCurrentAura() > bestAura) {
                        bestAura = c.getCurrentAura();
                        best = e;
                    }
                }
                if (best == null) {
                    p.displayClientMessage(Component.literal("No se detecta Nen cercano"), true);
                    return false;
                }
                p.displayClientMessage(Component.literal("Mayor Nen al " + direction(p, best)
                        + " (" + (int) p.distanceTo(best) + " bloques)"), true);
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
