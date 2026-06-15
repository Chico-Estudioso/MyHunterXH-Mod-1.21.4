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
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, dur, pct > 0.6F ? 2 : 1));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, pct > 0.6F ? 1 : 0));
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
                burst(p, p.position(), 0xFFD700, 20);
                return true;
            }
        });

        // ── TRANSMUTER (Hisoka) ──
        HatsuRegistry.register(new HatsuTechnique("bungee_gum", NenType.TRANSMUTER, MentorRank.AVANZADO, 20F, 80, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = targetInFront(p, 24.0);
                if (t == null) return false;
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
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0));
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
                com.myhunterxh.entity.NenProjectile.shoot(p, type(), dmg, speed, pct > 0.5F);
                burst(p, p.getEyePosition().add(p.getLookAngle().scale(0.8)), type().getColor(), 16);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("devils_gallery", NenType.EMITTER, MentorRank.AVANZADO, 20F, 160, 75F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                int blocked = 0;
                for (Projectile proj : p.level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(6.0))) {
                    proj.discard();
                    blocked++;
                }
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
                burst(p, p.position(), 0xFF2020, 30);
                p.displayClientMessage(Component.literal("Barrera de Nen: " + blocked + " proyectiles"), true);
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
                burst(p, p.position(), 0x32CD32, 20);
                p.displayClientMessage(Component.literal("Deme-chan aspira " + sucked + " objetos"), true);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("nen_shield", NenType.CONJURER, MentorRank.AVANZADO, 25F, 300, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 2));
                burst(p, p.position(), 0x32CD32, 25);
                return true;
            }
        });

        // ── CONJURER (Kortopi) ──
        HatsuRegistry.register(new HatsuTechnique("gallery_fake", NenType.CONJURER, MentorRank.AVANZADO, 20F, 200, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Gallery Fake (Kortopi): crea una copia perfecta del bloque que miras.
                net.minecraft.world.phys.HitResult hr = p.pick(6.0, 1.0F, false);
                if (hr instanceof net.minecraft.world.phys.BlockHitResult bhr) {
                    net.minecraft.world.level.block.state.BlockState st = p.level().getBlockState(bhr.getBlockPos());
                    net.minecraft.world.item.Item item = st.getBlock().asItem();
                    if (item != net.minecraft.world.item.Items.AIR) {
                        p.getInventory().add(new ItemStack(item, 1));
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
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ItemStack held = p.getMainHandItem();
                if (held.isEmpty()) return false;
                ItemStack copy = held.copy();
                copy.setCount(1);
                p.getInventory().add(copy);
                burst(p, p.position(), 0x32CD32, 20);
                return true;
            }
        });

        // ── MANIPULATOR (Pouf) ──
        HatsuRegistry.register(new HatsuTechnique("scale_powder", NenType.MANIPULATOR, MentorRank.AVANZADO, 25F, 160, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                int affected = 0;
                for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class,
                        p.getBoundingBox().inflate(6.0), e -> e != p && e.isAlive())) {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2));
                    affected++;
                }
                burst(p, p.position(), 0x9B30FF, 40);
                return affected > 0;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("spiritual_message", NenType.MANIPULATOR, MentorRank.AVANZADO, 10F, 120, 80F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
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
}
