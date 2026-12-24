package com.myhunterxh.hatsu.techniques;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.dimension.ArenaProtection;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuImpact;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.NenBeam;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.hatsu.NenFlavor;
import com.myhunterxh.items.ConjuredCopy;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.MobMinds;
import com.myhunterxh.nen.technique.KoHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import java.util.List;

/** Tecnicas Hatsu de los mentores AVANZADO (fase 4.3). */
public final class AvanzadoHatsu {

    private AvanzadoHatsu() {}

    public static void register() {
        // ── MANIPULATOR (Illumi, tecnica 2) ──
        HatsuRegistry.register(new HatsuTechnique("hypnotic_needle", NenType.MANIPULATOR, MentorRank.AVANZADO, 55F, 500, 80F) {
            // Lo que hace depende de a quién se la claves: un enemigo pelea para ti quince segundos y con más fuerza; a uno muy
            // grande, o a otro jugador, lo deja ciego y sin Nen; un animal suelto cae al momento. Con los jefes no puede.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                LivingEntity t = Aim.target(p, 10.0);
                if (t == null) return fail(p, "target");
                if (t instanceof NenMentor mentor && mentor.isBoss()) return fail(p, "will");
                ServerLevel level = p.serverLevel();
                String what;
                if (t instanceof Mob mob && Aim.hostile(mob) && MobMinds.puppet(p, mob, 300, 150.0F)) {
                    mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
                    mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
                    what = "puppet";
                } else if (t instanceof Animal || t instanceof WaterAnimal) {
                    if (t instanceof OwnableEntity pet && pet.getOwnerUUID() != null) return fail(p, "will"); // la mascota de otro
                    t.hurtServer(level, p.damageSources().playerAttack(p), t.getMaxHealth() * 4.0F + 1000.0F);
                    what = "slain";
                } else {
                    NenControl.stun(t, 80);
                    t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                    what = "stunned";
                }
                cast(p, aura(0x9B30FF), 5);
                NenFlavor.tetherToEntity(p, t, new DustParticleOptions(0x9B30FF, 0.9F));
                NenProjectile.needleDart(p, t, 0x9B30FF); // dardo 3D teledirigido
                burst(p, t.position(), 0x9B30FF, 20);
                p.displayClientMessage(Component.translatable("hatsu.myhunterxh.hypnotic_needle." + what, t.getDisplayName()), true);
                return true;
            }
        });

        // ── ENHANCER (Biscuit) ──
        HatsuRegistry.register(new HatsuTechnique("muscle_reinforce", NenType.ENHANCER, MentorRank.AVANZADO, 35F, 600, 70F) {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                return executeCharged(p, cap, 0F);
            }
            @Override public int maxChargeTicks() {
                return com.myhunterxh.common.config.NenConfig.COMMON.hatsuChargeMaxTicks.get();
            }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                int dur = 200 + (int) (pct * 200);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, dur, 1)); // Resistencia II
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, 1));       // Fuerza II
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, dur, 2));               // salto elevado
                // Aura del Potenciador reforzando los músculos.
                cast(p, aura(0xFFD700), 6 + (int) (pct * 6));
                burst(p, p.position(), 0xFFD700, 25);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("nen_regen_boost", NenType.ENHANCER, MentorRank.AVANZADO, 45F, 400, 70F) {
            // Un Ko aparte del Ko: tiene su propia recarga y cuesta siempre lo mismo, así que se pueden encadenar los dos. Como
            // con el otro, si no llegas a pegar vuelve parte del aura.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                if (cap.isKoArmed()) return fail(p, "ko_ready");
                KoHandler.arm(p, cap, baseNenCost() * NenConfig.COMMON.koRefund.get().floatValue());
                cast(p, aura(0xFFD700), 8);
                NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.2, aura(0xFFD700), 20);
                burst(p, p.position(), 0xFFD700, 24);
                p.displayClientMessage(Component.translatable("hatsu.myhunterxh.nen_regen_boost.ready"), true);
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
                LivingEntity t = Aim.target(p, 40.0);
                Vec3 anchor;
                if (t != null) {
                    anchor = t.getBoundingBox().getCenter();
                    t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0)); // Oscuridad 2s
                    com.myhunterxh.hatsu.NenFlavor.tetherToEntity(p, t, new DustParticleOptions(0x1E90FF, 1.2F));
                } else {
                    anchor = Aim.point(p, 40.0);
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
        HatsuRegistry.register(new HatsuTechnique("texture_surprise", NenType.TRANSMUTER, MentorRank.AVANZADO, 20F, 400, 70F) {
            // Te despegas de los ojos de todos: quien te perseguía te pierde y nadie te encuentra mientras no pegues a alguien ni te
            // pongas a su lado (MobMinds).
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                cast(p, aura(0x1E90FF), 6);
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0));
                p.addEffect(new MobEffectInstance(ModEffects.TRUE_INVISIBILITY, 200, 0));
                p.heal(4.0F);
                cap.setEnActive(false);
                MobMinds.shakeOff(p, 32.0);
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
            @Override public HatsuCastMode castMode() { return HatsuCastMode.CHANNELED; }
            @Override public int maxChannelTicks() { return NenConfig.COMMON.hatsuChannelMaxTicks.get(); }
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return onChannelTick(p, cap, 0); }
            // Mientras la mantienes, lo que te lanzan vuelve a quien lo lanzó.
            @Override public boolean onChannelTick(ServerPlayer p, INenCapability cap, int elapsed) {
                for (Projectile shot : p.level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(5.0),
                        x -> x.isAlive() && !Aim.friend(p, x.getOwner() == null ? x : x.getOwner()))) {
                    bounce(p, shot);
                }
                if (elapsed % 5 == 0) {
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, 1, false, false));
                    NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 2.5, aura(type().getColor()), 14);
                }
                return true;
            }
            private void bounce(ServerPlayer p, Projectile shot) {
                if (shot instanceof NenProjectile nen) {
                    nen.bounce(p);
                    return;
                }
                Vec3 v = shot.getDeltaMovement();
                if (v.lengthSqr() < 0.04) return; // una flecha clavada en el suelo
                Vec3 back = shot.getOwner() == null ? v.scale(-1.0)
                        : shot.getOwner().getBoundingBox().getCenter().subtract(shot.position()).normalize().scale(v.length());
                shot.setOwner(p);
                shot.setDeltaMovement(back);
                shot.hasImpulse = true;
                shot.hurtMarked = true;
            }
        });

        // ── CONJURER (Shizuku) ──
        HatsuRegistry.register(new HatsuTechnique("deme_chan", NenType.CONJURER, MentorRank.AVANZADO, 10F, 120, 70F) {
            // La aspiradora de Shizuku: mientras la mantienes se traga lo que hay por el suelo, arrastra a los enemigos y les chupa
            // vida para ti, y saca de tu cuerpo el veneno. Lo vivo no se lo traga, como en la historia.
            @Override public HatsuCastMode castMode() { return HatsuCastMode.CHANNELED; }
            @Override public int maxChannelTicks() { return 400; } // 20 s
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return onChannelTick(p, cap, 0); }
            @Override public boolean onChannelTick(ServerPlayer p, INenCapability cap, int elapsed) {
                ServerLevel level = p.serverLevel();
                Vec3 mouth = p.position().add(0, 0.5, 0);
                for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12.0))) {
                    item.setPickUpDelay(0);
                    item.setDeltaMovement(mouth.subtract(item.position()).normalize().scale(0.55));
                    item.hurtMarked = true;
                }
                for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, p.getBoundingBox().inflate(12.0))) {
                    orb.setDeltaMovement(mouth.subtract(orb.position()).normalize().scale(0.6));
                }
                if (elapsed % 5 == 0) {
                    for (LivingEntity e : Aim.near(p, 7.0)) {
                        Vec3 to = p.position().subtract(e.position());
                        if (to.length() < 1.8 || !p.hasLineOfSight(e)) continue;
                        e.push(to.normalize().x * 0.35, 0.02, to.normalize().z * 0.35);
                        e.hurtMarked = true;
                    }
                }
                if (elapsed % 20 != 0) return true;
                p.removeEffect(MobEffects.POISON);
                p.removeEffect(MobEffects.WITHER);
                float drained = 0.0F;
                for (LivingEntity e : Aim.near(p, 4.0)) {
                    if (e.hurtServer(level, p.damageSources().indirectMagic(p, p), scaled(1.0F))) drained += 1.0F;
                }
                if (drained > 0.0F) p.heal(Math.min(3.0F, drained));
                cast(p, aura(0x32CD32), 4);
                NenFlavor.ring(level, p.position().add(0, 1.0, 0), 2.0, aura(0x32CD32), 16);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("nen_shield", NenType.CONJURER, MentorRank.AVANZADO, 20F, 300, 70F) {
            // Escudo conjurado por delante: para lo que te lancen de frente, aparta a quien se te eche encima y te cubre como
            // ninguna otra técnica. Dura poco, y por la espalda no para nada.
            @Override public HatsuCastMode castMode() { return HatsuCastMode.CHANNELED; }
            @Override public int maxChannelTicks() { return 100; } // 5 s
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return onChannelTick(p, cap, 0); }
            @Override public boolean onChannelTick(ServerPlayer p, INenCapability cap, int elapsed) {
                Vec3 look = p.getLookAngle();
                for (Projectile shot : p.level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(4.0),
                        x -> x.isAlive() && !Aim.friend(p, x.getOwner() == null ? x : x.getOwner()))) {
                    if (shot instanceof NenProjectile ball && ball.isReturnable()) continue;
                    if (shot.position().subtract(p.getEyePosition()).dot(look) > 0) shot.discard();
                }
                if (elapsed % 10 == 0) {
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 15, 2, false, false));
                    for (LivingEntity e : NenBeam.inCone(p, 3.0, 60.0)) pushAway(p, e, 0.7);
                }
                disc(p, look);
                return true;
            }
            private void disc(ServerPlayer p, Vec3 look) {
                Vec3 c = p.getEyePosition().add(look.scale(1.6));
                Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
                Vec3 up = right.cross(look).normalize();
                for (int i = 0; i < 24; i++) {
                    double a = (Math.PI * 2.0 / 24) * i;
                    Vec3 q = c.add(right.scale(Math.cos(a) * 1.1)).add(up.scale(Math.sin(a) * 1.1));
                    p.serverLevel().sendParticles(aura(0x32CD32), q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        });

        // ── CONJURER (Kortopi) ──
        HatsuRegistry.register(new HatsuTechnique("gallery_fake", NenType.CONJURER, MentorRank.AVANZADO, 20F, 200, 70F) {
            // Copia material de construcción, y en cantidad: de 16 a un montón entero. Lo que vale por sí mismo (menas, bloques de
            // mineral, lo que guarda algo dentro) no se puede copiar: una copia no tiene ese valor.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return executeCharged(p, cap, 0F); }
            @Override public int maxChargeTicks() { return NenConfig.COMMON.hatsuChargeMaxTicks.get(); }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                if (!(p.pick(8.0, 1.0F, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) {
                    return fail(p, "block");
                }
                BlockState st = p.level().getBlockState(hit.getBlockPos());
                Item item = st.getBlock().asItem();
                if (item == Items.AIR || !isPlain(st, st.getDestroySpeed(p.level(), hit.getBlockPos()), item)) {
                    return fail(p, "worthless", st.getBlock().getName());
                }
                ItemStack made = new ItemStack(item, Math.min(item.getDefaultMaxStackSize(), 16 + Math.round(pct * 48)));
                p.displayClientMessage(Component.translatable("hatsu.myhunterxh.gallery_fake.made", made.getCount(), st.getBlock().getName()), true);
                if (!p.getInventory().add(made)) p.drop(made, false);
                cast(p, aura(0x32CD32), 8);
                NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.0, 0), 1.6, aura(0x32CD32), 16);
                burst(p, p.position(), 0x32CD32, 60);
                return true;
            }
            private boolean isPlain(BlockState st, float hardness, Item item) {
                return hardness >= 0.0F && hardness <= 5.0F && !st.hasBlockEntity()
                        && BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("minecraft")
                        && new ItemStack(item).getRarity() == Rarity.COMMON
                        && !st.is(Tags.Blocks.ORES) && !st.is(Tags.Blocks.STORAGE_BLOCKS)
                        && !st.is(Blocks.TNT) && !st.is(Blocks.SPONGE) && !st.is(Blocks.WET_SPONGE)
                        && !st.is(Blocks.LODESTONE) && !st.is(Blocks.BUDDING_AMETHYST);
            }
        });
        HatsuRegistry.register(new HatsuTechnique("copy_object", NenType.CONJURER, MentorRank.AVANZADO, 30F, 400, 70F) {
            // Copia lo que llevas en la mano si es un arma, una herramienta o una armadura: sale como nueva, con sus encantamientos,
            // y dura de tres a seis minutos (ConjuredCopy). El original no se desgasta mientras tanto.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) { return executeCharged(p, cap, 0F); }
            @Override public int maxChargeTicks() { return NenConfig.COMMON.hatsuChargeMaxTicks.get(); }
            @Override public boolean executeCharged(ServerPlayer p, INenCapability cap, float pct) {
                ItemStack held = p.getMainHandItem();
                if (!held.isDamageableItem()) return fail(p, "gear");
                // Lo encantado o raro exige la carga entera.
                if ((held.isEnchanted() || held.getRarity() != Rarity.COMMON) && pct < 0.95F) return fail(p, "full_charge");
                int seconds = 180 + Math.round(pct * 180);
                ItemStack copy = ConjuredCopy.of(held, p.level().getGameTime() + seconds * 20L);
                if (!p.getInventory().add(copy)) return fail(p, "no_room");
                p.displayClientMessage(Component.translatable("hatsu.myhunterxh.copy_object.made", held.getHoverName(), seconds / 60), true);
                cast(p, aura(0x32CD32), 6);
                burst(p, p.position(), 0x32CD32, 20);
                return true;
            }
        });

        // ── MANIPULATOR (Pouf) ──
        HatsuRegistry.register(new HatsuTechnique("scale_powder", NenType.MANIPULATOR, MentorRank.AVANZADO, 30F, 240, 80F) {
            // Escamas de Pouf: quien las respira no ve más allá de sus narices y te pierde el rastro (MobMinds).
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                List<LivingEntity> foes = Aim.near(p, 7.0);
                if (foes.isEmpty()) return fail(p, "nobody");
                cast(p, ParticleTypes.WITCH, 8);
                NenFlavor.ring(p.serverLevel(), p.position().add(0, 1.2, 0), 3.0, ParticleTypes.WITCH, 24);
                for (LivingEntity t : foes) {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2)); // Lentitud III
                    t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0));
                }
                burst(p, p.position(), 0x9B30FF, 40);
                HatsuImpact.crater(p.serverLevel(), p.blockPosition(), 2);
                return true;
            }
        });
        HatsuRegistry.register(new HatsuTechnique("spiritual_message", NenType.MANIPULATOR, MentorRank.AVANZADO, 25F, 120, 80F) {
            // Manda lo que llevas en la mano: un arma golpea a diez bloques con todo su daño y algo más; un pico excava un cubo de
            // 3×3×3 como si lo picaras tú, con su material y sus encantamientos.
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ItemStack held = p.getMainHandItem();
                if (held.is(ItemTags.PICKAXES)) return dig(p, held);
                if (!held.is(ItemTags.SWORDS) && !held.is(ItemTags.AXES)) return fail(p, "weapon");
                LivingEntity t = Aim.target(p, 10.0);
                if (t == null) return fail(p, "target");
                ServerLevel level = p.serverLevel();
                boolean imbued = held.isEnchanted() || NenImbuedItem.isImbued(held, level.getGameTime());
                float dmg = scaled(0.8F * (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE) + (imbued ? 4.0F : 2.0F));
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
            private boolean dig(ServerPlayer p, ItemStack pick) {
                ServerLevel level = p.serverLevel();
                if (!(p.pick(10.0, 1.0F, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return fail(p, "block");
                BlockPos center = hit.getBlockPos();
                if (!HatsuImpact.blockDamageEnabled() || ArenaProtection.isProtected(level, center)) return fail(p, "protected");
                double hardest = NenConfig.COMMON.impactMaxBlockHardness.get();
                int dug = 0;
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
                    BlockState st = level.getBlockState(pos);
                    float h = st.getDestroySpeed(level, pos);
                    if (st.isAir() || h < 0 || h > hardest || st.hasBlockEntity()) continue;
                    if (st.requiresCorrectToolForDrops() && !pick.isCorrectToolForDrops(st)) continue;
                    Block.dropResources(st, level, pos, null, p, pick);
                    level.destroyBlock(pos, false, p);
                    dug++;
                }
                if (dug == 0) return fail(p, "too_hard");
                pick.hurtAndBreak(3, p, EquipmentSlot.MAINHAND);
                cast(p, aura(0x9B30FF), 6);
                burst(p, Vec3.atCenterOf(center), 0x9B30FF, 24);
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
