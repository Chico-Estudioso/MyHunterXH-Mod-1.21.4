package com.myhunterxh.nen.mau;

import com.myhunterxh.items.ConjuredNenPistolItem;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Registro e implementacion de las tecnicas Mau (触) de cada tipo de Nen. Coste de aura
 * bajo, daño contenido pero mucho impacto visual y ambiental (fluidos, bloques fisicos,
 * cadenas de entidades, propagacion de fuego, gravedad). El Transmutador despacha segun
 * su afinidad elemental.
 */
public final class Maus {

    private Maus() {}

    public static void init() {
        registerEnhancer();
        registerTransmuter();
        registerEmitter();
        registerConjurer();
        registerManipulator();
        registerSpecialist();
        registerQuimeraMaus();
        registerExtraMaus();
    }

    // ── ENHANCER: gran salto + onda de choque al aterrizar ──────────────────────
    private static void registerEnhancer() {
        MauRegistry.register(NenType.ENHANCER, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                p.push(0, 1.15, 0);
                p.hurtMarked = true;
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, true));
                level.playSound(null, p.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("entity.generic.explode"),
                        SoundSource.PLAYERS, 0.6F, 1.6F);
                particles(level, ParticleTypes.CLOUD, p.position(), 20, 0.4, 0.05);

                // Vigila el aterrizaje: al volver a tocar el suelo, onda de choque.
                MauEffects.add(new MauEffects.Active() {
                    int t = 0;
                    boolean airborne = false;
                    @Override public boolean tick() {
                        t++;
                        if (!p.isAlive() || t > 200) return false;
                        if (!p.onGround()) { airborne = true; return true; }
                        if (airborne) {
                            shockwave(p, level);
                            return false;
                        }
                        return true;
                    }
                });
                return true;
            }
        });
    }

    private static void shockwave(ServerPlayer p, ServerLevel level) {
        Vec3 c = p.position();
        level.playSound(null, p.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.generic.explode"),
                SoundSource.PLAYERS, 1.2F, 0.7F);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 6, 1.5, 0.2, 1.5, 0.0);
        crater(level, p.blockPosition(), 2);
        for (LivingEntity e : MauTechnique.livingAround(p, c, 5.0)) {
            MauTechnique.pushFrom(e, c, 1.4, 0.9);
            e.hurtServer(level, p.damageSources().playerAttack(p), 4.0F);
        }
    }

    /** Rompe bloques no irrompibles en un radio alrededor del centro (cráter). */
    private static void crater(ServerLevel level, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -1; dy <= 0; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (center.distSqr(pos) > (radius + 0.5) * (radius + 0.5)) continue;
                    BlockState st = level.getBlockState(pos);
                    if (st.isAir()) continue;
                    float hardness = st.getDestroySpeed(level, pos);
                    if (hardness < 0 || hardness > 5.0F) continue; // respeta bedrock/obsidiana
                    if (com.myhunterxh.dimension.ArenaProtection.protectedDim(level)) continue;
                    level.destroyBlock(pos, true);
                }
            }
        }
    }

    // ── TRANSMUTER: proyectil elemental segun afinidad ──────────────────────────
    private static void registerTransmuter() {
        MauRegistry.register(NenType.TRANSMUTER, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                Vec3 impact = blockRayEnd(p, 24.0);
                com.myhunterxh.nen.ElementAffinity ea = cap.getElementAffinity();
                // Estela del proyectil tematizada por el elemento + aviso del elemento (que se note).
                line(level, trailParticle(ea), p.getEyePosition(), impact, 0.5);
                if (ea != null && ea != com.myhunterxh.nen.ElementAffinity.NONE) {
                    p.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "§b✦ Mau elemental: §f" + ea.getDisplayName()), true);
                }
                BlockPos at = BlockPos.containing(impact);
                List<LivingEntity> near = livingAround(p, impact, 4.0);
                switch (cap.getElementAffinity()) {
                    case FUEGO  -> elementFire(p, level, at, near, impact);
                    case AGUA   -> elementWater(p, level, at, near, impact);
                    case HIELO  -> elementIce(p, level, at, near, impact);
                    case RAYO   -> elementLightning(p, level, near, impact);
                    case TIERRA -> elementEarth(p, level, at, impact);
                    case VIENTO -> elementWind(p, level, impact);
                    case VENENO -> elementPoison(p, level, impact);
                    default     -> {
                        // Sin afinidad (no deberia ocurrir en Transmutador): pequeño golpe.
                        for (LivingEntity e : near) e.hurtServer(level, p.damageSources().playerAttack(p), 3.0F);
                    }
                }
                return true;
            }
        });
    }

    /** Partícula de estela del Mau según el elemento del Transmutador. */
    private static net.minecraft.core.particles.ParticleOptions trailParticle(com.myhunterxh.nen.ElementAffinity ea) {
        if (ea == null) return ParticleTypes.CRIT;
        return switch (ea) {
            case FUEGO -> ParticleTypes.FLAME;
            case AGUA -> ParticleTypes.SPLASH;
            case HIELO -> ParticleTypes.SNOWFLAKE;
            case RAYO -> ParticleTypes.ELECTRIC_SPARK;
            case TIERRA -> ParticleTypes.CRIT;
            case VIENTO -> ParticleTypes.CLOUD;
            case VENENO -> ParticleTypes.SNEEZE;
            default -> ParticleTypes.CRIT;
        };
    }

    private static void elementFire(ServerPlayer p, ServerLevel level, BlockPos at,
                                    List<LivingEntity> near, Vec3 impact) {
        level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 40, 1.2, 1.0, 1.2, 0.02);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            BlockPos col = at.offset(dx, 0, dz);
            BlockPos up = col.above();
            if (level.getBlockState(col).isSolidRender() && level.getBlockState(up).isAir()) {
                level.setBlockAndUpdate(up, Blocks.FIRE.defaultBlockState());
            }
        }
        for (LivingEntity e : near) {
            e.setRemainingFireTicks(100);
            e.hurtServer(level, p.damageSources().playerAttack(p), 4.0F);
        }
        level.playSound(null, BlockPos.containing(impact),
                com.myhunterxh.common.registry.ModSounds.vanilla("item.firecharge.use"),
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void elementWater(ServerPlayer p, ServerLevel level, BlockPos at,
                                     List<LivingEntity> near, Vec3 impact) {
        level.sendParticles(ParticleTypes.SPLASH, impact.x, impact.y, impact.z, 40, 1.2, 0.6, 1.2, 0.1);
        for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 2; dz++) {
            BlockPos pos = at.offset(dx, dy, dz);
            BlockState st = level.getBlockState(pos);
            if (st.is(Blocks.FIRE)) level.removeBlock(pos, false);
            else if (st.getFluidState().is(Fluids.LAVA)) {
                level.setBlockAndUpdate(pos, st.getFluidState().isSource()
                        ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
            }
        }
        for (LivingEntity e : near) {
            MauTechnique.pushFrom(e, impact, 1.2, 0.3);
            e.hurtServer(level, p.damageSources().playerAttack(p), 2.0F);
        }
        level.playSound(null, at, com.myhunterxh.common.registry.ModSounds.vanilla("entity.player.splash"),
                SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    private static void elementIce(ServerPlayer p, ServerLevel level, BlockPos at,
                                   List<LivingEntity> near, Vec3 impact) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, impact.x, impact.y, impact.z, 50, 1.5, 1.0, 1.5, 0.02);
        for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 2; dz++) {
            BlockPos pos = at.offset(dx, dy, dz);
            BlockState st = level.getBlockState(pos);
            if (st.getFluidState().is(Fluids.WATER) && st.getFluidState().isSource()) {
                level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
            } else if (st.isSolidRender() && level.getBlockState(pos.above()).isAir()) {
                level.setBlockAndUpdate(pos.above(), Blocks.SNOW.defaultBlockState());
            }
        }
        for (LivingEntity e : near) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 4));
            e.hurtServer(level, p.damageSources().playerAttack(p), 3.0F);
        }
        level.playSound(null, at, com.myhunterxh.common.registry.ModSounds.vanilla("block.glass.break"),
                SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    private static void elementLightning(ServerPlayer p, ServerLevel level,
                                         List<LivingEntity> near, Vec3 impact) {
        // Encadena hasta 3 entidades cercanas al punto de impacto, estilo Killua.
        int chained = 0;
        for (LivingEntity e : near) {
            if (chained >= 3) break;
            LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
            bolt.setVisualOnly(true);
            bolt.moveTo(e.getX(), e.getY(), e.getZ());
            level.addFreshEntity(bolt);
            e.hurtServer(level, p.damageSources().playerAttack(p), 5.0F);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
            chained++;
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z, 40, 1.0, 1.0, 1.0, 0.2);
        level.playSound(null, BlockPos.containing(impact),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.lightning_bolt.thunder"),
                SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    private static void elementEarth(ServerPlayer p, ServerLevel level, BlockPos at, Vec3 impact) {
        // Levanta una pequeña columna/barrera de bloques en el impacto.
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos base = at.offset(dx, 0, dz);
            for (int dy = 1; dy <= 2; dy++) {
                BlockPos pos = base.above(dy);
                if (level.getBlockState(pos).isAir()) {
                    level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                }
            }
        }
        level.sendParticles(ParticleTypes.CRIT, impact.x, impact.y, impact.z, 20, 1.0, 0.5, 1.0, 0.0);
        level.playSound(null, at, com.myhunterxh.common.registry.ModSounds.vanilla("block.stone.place"),
                SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    private static void elementWind(ServerPlayer p, ServerLevel level, Vec3 impact) {
        // Onda de presion: empuja todo y destruye bloques fragiles (plantas, hojas).
        for (LivingEntity e : MauTechnique.livingAround(p, impact, 5.0)) {
            MauTechnique.pushFrom(e, impact, 1.8, 0.6);
        }
        BlockPos at = BlockPos.containing(impact);
        for (int dx = -3; dx <= 3; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -3; dz <= 3; dz++) {
            BlockPos pos = at.offset(dx, dy, dz);
            BlockState st = level.getBlockState(pos);
            if (st.isAir()) continue;
            float hardness = st.getDestroySpeed(level, pos);
            if (hardness == 0.0F && !com.myhunterxh.dimension.ArenaProtection.protectedDim(level)) {
                level.destroyBlock(pos, true); // instabreak: plantas/hojas/hierba
            }
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, impact.x, impact.y, impact.z, 10, 2.0, 1.0, 2.0, 0.0);
        level.playSound(null, at, com.myhunterxh.common.registry.ModSounds.vanilla("entity.player.attack.sweep"),
                SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    private static void elementPoison(ServerPlayer p, ServerLevel level, Vec3 impact) {
        // Charco de veneno: nube a ras de suelo (~5s) + alfombra verde de partículas que se nota.
        AreaEffectCloud cloud = new AreaEffectCloud(level, impact.x, impact.y, impact.z);
        cloud.setRadius(3.5F);
        cloud.setDuration(100);
        cloud.setParticle(ParticleTypes.SNEEZE);
        // Alfombra de partículas verdes en el suelo (lectura de "charco").
        for (double a = 0; a < Math.PI * 2; a += Math.PI / 8) {
            for (double r = 0.6; r <= 3.4; r += 1.0) {
                level.sendParticles(ParticleTypes.ITEM_SLIME,
                        impact.x + Math.cos(a) * r, impact.y + 0.1, impact.z + Math.sin(a) * r,
                        2, 0.1, 0.02, 0.1, 0.0);
            }
        }
        cloud.setPotionContents(new net.minecraft.world.item.alchemy.PotionContents(
                java.util.Optional.empty(), java.util.Optional.empty(),
                List.of(new MobEffectInstance(MobEffects.POISON, 80, 0),
                        new MobEffectInstance(MobEffects.WITHER, 40, 0)),
                java.util.Optional.empty()));
        cloud.setOwner(p);
        level.addFreshEntity(cloud);
        level.playSound(null, BlockPos.containing(impact),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.witch.throw"),
                SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    // ── EMITTER: rayo de aura sostenido ~2s ─────────────────────────────────────
    private static void registerEmitter() {
        MauRegistry.register(NenType.EMITTER, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                level.playSound(null, p.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("entity.evoker.cast_spell"),
                        SoundSource.PLAYERS, 1.0F, 1.4F);
                MauEffects.add(new MauEffects.Active() {
                    int t = 0;
                    final int dur = 40; // ~2s
                    @Override public boolean tick() {
                        t++;
                        if (!p.isAlive()) return false;
                        Vec3 eye = p.getEyePosition();
                        Vec3 end = blockRayEnd(p, 24.0);
                        line(level, ParticleTypes.END_ROD, eye, end, 0.4);
                        // Daño continuo a entidades en la linea.
                        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class,
                                new net.minecraft.world.phys.AABB(eye, end).inflate(0.4),
                                x -> x != p && x.isAlive())) {
                            if (e.getBoundingBox().inflate(0.3).clip(eye, end).isPresent()) {
                                e.hurtServer(level, p.damageSources().playerAttack(p), 1.0F);
                            }
                        }
                        // Quema bloques inflamables y marca el final.
                        BlockPos endPos = BlockPos.containing(end);
                        if (t % 5 == 0 && level.getBlockState(endPos).isAir()
                                && level.getBlockState(endPos.below()).isSolidRender()) {
                            level.setBlockAndUpdate(endPos, Blocks.FIRE.defaultBlockState());
                        }
                        if (t >= dur) {
                            // Pulso final: golpe extra al objetivo enfocado.
                            LivingEntity tgt = targetInFront(p, 24.0);
                            if (tgt != null) {
                                tgt.hurtServer(level, p.damageSources().playerAttack(p), 6.0F);
                                pushFrom(tgt, eye, 1.0, 0.4);
                            }
                            level.sendParticles(ParticleTypes.FLASH, end.x, end.y, end.z, 1, 0, 0, 0, 0);
                            return false;
                        }
                        return true;
                    }
                });
                return true;
            }
        });
    }

    // ── CONJURER: pistola de Nen con 5 balas ────────────────────────────────────
    private static void registerConjurer() {
        MauRegistry.register(NenType.CONJURER, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                // Solo una pistola conjurada a la vez.
                for (ItemStack s : p.getInventory().items) {
                    if (s.getItem() instanceof ConjuredNenPistolItem) {
                        p.displayClientMessage(Component.literal("§7Ya tienes una pistola de Nen conjurada."), true);
                        return false;
                    }
                }
                ItemStack pistol = ConjuredNenPistolItem.createLoaded();
                if (!p.getInventory().add(pistol)) p.drop(pistol, false);
                p.serverLevel().sendParticles(ParticleTypes.WAX_ON,
                        p.getX(), p.getEyeY(), p.getZ(), 30, 0.4, 0.4, 0.4, 0.02);
                p.level().playSound(null, p.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("block.amethyst_block.chime"),
                        SoundSource.PLAYERS, 1.0F, 1.2F);
                return true;
            }
        });
    }

    // ── MANIPULATOR: proyectil lento que levita y lanza ─────────────────────────
    private static void registerManipulator() {
        MauRegistry.register(NenType.MANIPULATOR, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                LivingEntity target = targetInFront(p, 12.0);
                if (target != null) {
                    final Vec3 launchDir = p.getLookAngle();
                    target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 1, false, true));
                    level.sendParticles(ParticleTypes.PORTAL,
                            target.getX(), target.getY() + 0.5, target.getZ(), 30, 0.3, 0.6, 0.3, 0.1);
                    MauEffects.add(new MauEffects.Active() {
                        int t = 0;
                        @Override public boolean tick() {
                            t++;
                            if (!target.isAlive() || !p.isAlive()) return false;
                            if (t >= 40) {
                                target.push(launchDir.x * 2.2, 0.8, launchDir.z * 2.2);
                                target.hurtMarked = true;
                                target.hurtServer(level, p.damageSources().playerAttack(p), 3.0F);
                                return false;
                            }
                            return true;
                        }
                    });
                    return true;
                }

                BlockPos block = lookedBlock(p, 8.0);
                if (block != null) {
                    BlockState st = level.getBlockState(block);
                    if (st.getFluidState().isSource()) {
                        // Absorbe el fluido en un radio pequeño momentaneamente.
                        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                            BlockPos pos = block.offset(dx, dy, dz);
                            if (level.getBlockState(pos).getFluidState().isSource()) {
                                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                            }
                        }
                        level.sendParticles(ParticleTypes.BUBBLE, block.getX(), block.getY(), block.getZ(),
                                30, 0.5, 0.5, 0.5, 0.1);
                        return true;
                    }
                    float hardness = st.getDestroySpeed(level, block);
                    if (hardness >= 0 && hardness <= 50.0F && !st.isAir()) {
                        FallingBlockEntity fb = FallingBlockEntity.fall(level, block, st);
                        fb.setNoGravity(true);
                        fb.setDeltaMovement(0, 0.2, 0);
                        boolean heavy = hardness >= 1.0F;
                        if (heavy) fb.setHurtsEntities(2.0F, 20);
                        MauEffects.add(new MauEffects.Active() {
                            int t = 0;
                            @Override public boolean tick() {
                                t++;
                                if (!fb.isAlive()) return false;
                                if (t >= 30) { fb.setNoGravity(false); return false; }
                                return true;
                            }
                        });
                        level.playSound(null, block, com.myhunterxh.common.registry.ModSounds.vanilla("block.gravel.hit"),
                                SoundSource.PLAYERS, 1.0F, 0.6F);
                        return true;
                    }
                }
                p.displayClientMessage(Component.literal("§7No hay objetivo para manipular."), true);
                return false;
            }
        });
    }

    // ── SPECIALIST: pequeña zona de dominio ─────────────────────────────────────
    private static void registerSpecialist() {
        MauRegistry.register(NenType.SPECIALIST, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                final Vec3 center = p.position();
                final double radius = 6.0;
                level.playSound(null, p.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("particle.soul_escape"),
                        SoundSource.PLAYERS, 1.0F, 0.6F);
                MauEffects.add(new MauEffects.Active() {
                    int t = 0;
                    final int dur = 120; // 6s
                    @Override public boolean tick() {
                        t++;
                        if (!p.isAlive()) return false;
                        // Particulas densas (oscurecimiento visual del dominio).
                        for (int i = 0; i < 8; i++) {
                            double a = (t * 0.3 + i * (Math.PI / 4));
                            double x = center.x + Math.cos(a) * radius;
                            double z = center.z + Math.sin(a) * radius;
                            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, center.y + 0.2, z, 1, 0, 0.3, 0, 0.0);
                            level.sendParticles(ParticleTypes.WITCH, x, center.y + 1.0, z, 1, 0, 0, 0, 0.0);
                        }
                        if (t % 20 == 0) {
                            int inside = 0;
                            for (LivingEntity e : livingAround(p, center, radius)) {
                                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
                                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                                inside++;
                            }
                            if (inside > 0) p.heal(Math.min(4.0F, inside)); // se cura por cada entidad dentro
                        }
                        return t < dur;
                    }
                });
                return true;
            }
        });
    }

    // ══════════════ MAUs QUIMERA (1ª tanda · B) — el "default MEJORADO" de cada tipo ══════════════
    // Versión más potente del Mau base del tipo. Rareza RARA. Requiere el propio tipo. Fuente prevista:
    // Ciencia Quimera (de momento, desbloqueo provisional en MauUnlocks para poder probarlos).
    private static void registerQuimeraMaus() {
        // ENHANCER — Meteoro: salto mayor + al aterrizar, cráter y onda MÁS grandes que aturden en área.
        MauRegistry.register("enhancer_quimera", NenType.ENHANCER, MauRarity.RARA, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                p.push(0, 1.45, 0);
                p.hurtMarked = true;
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1, false, true));
                level.playSound(null, p.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("entity.generic.explode"),
                        SoundSource.PLAYERS, 0.8F, 1.5F);
                level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.5, p.getZ(), 30, 0.5, 0.1, 0.5, 0.05);
                MauEffects.add(new MauEffects.Active() {
                    int t = 0; boolean airborne = false;
                    @Override public boolean tick() {
                        t++;
                        if (!p.isAlive() || t > 200) return false;
                        if (!p.onGround()) { airborne = true; return true; }
                        if (airborne) { meteorImpact(p, level); return false; }
                        return true;
                    }
                });
                return true;
            }
        });

        // TRANSMUTER — Torrente elemental: doble impacto elemental (según afinidad) + área mayor.
        MauRegistry.register("transmuter_quimera", NenType.TRANSMUTER, MauRarity.RARA, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                Vec3 impact = blockRayEnd(p, 28.0);
                com.myhunterxh.nen.ElementAffinity ea = cap.getElementAffinity();
                line(level, trailParticle(ea), p.getEyePosition(), impact, 0.4);
                elementalStrike(p, level, impact, 6.0, ea);
                Vec3 mid = p.getEyePosition().add(impact.subtract(p.getEyePosition()).scale(0.6));
                elementalStrike(p, level, mid, 5.0, ea);
                for (LivingEntity e : livingAround(p, impact, 6.0)) {
                    e.hurtServer(level, p.damageSources().playerAttack(p), 2.0F);
                }
                return true;
            }
        });

        // EMITTER — Rayo perforante: rayo más largo (32) y sostenido (3s), más daño y pulso final mayor.
        MauRegistry.register("emitter_quimera", NenType.EMITTER, MauRarity.RARA, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                level.playSound(null, p.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("entity.evoker.cast_spell"),
                        SoundSource.PLAYERS, 1.0F, 1.2F);
                MauEffects.add(new MauEffects.Active() {
                    int t = 0; final int dur = 60;
                    @Override public boolean tick() {
                        t++;
                        if (!p.isAlive()) return false;
                        Vec3 eye = p.getEyePosition();
                        Vec3 end = blockRayEnd(p, 32.0);
                        line(level, ParticleTypes.END_ROD, eye, end, 0.3);
                        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class,
                                new net.minecraft.world.phys.AABB(eye, end).inflate(0.5),
                                x -> x != p && x.isAlive())) {
                            if (e.getBoundingBox().inflate(0.35).clip(eye, end).isPresent()) {
                                e.hurtServer(level, p.damageSources().playerAttack(p), 1.5F);
                            }
                        }
                        if (t >= dur) {
                            Vec3 fend = blockRayEnd(p, 32.0);
                            level.sendParticles(ParticleTypes.FLASH, fend.x, fend.y, fend.z, 1, 0, 0, 0, 0);
                            for (LivingEntity e : livingAround(p, fend, 4.0)) {
                                e.hurtServer(level, p.damageSources().playerAttack(p), 10.0F);
                                pushFrom(e, eye, 1.2, 0.4);
                            }
                            return false;
                        }
                        return true;
                    }
                });
                return true;
            }
        });

        // CONJURER — Revólver reforzado: la pistola de Nen + potencia temporal (fuerza/celeridad).
        MauRegistry.register("conjurer_quimera", NenType.CONJURER, MauRarity.RARA, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                for (ItemStack s : p.getInventory().items) {
                    if (s.getItem() instanceof ConjuredNenPistolItem) {
                        p.displayClientMessage(Component.literal("§7Ya tienes una pistola de Nen conjurada."), true);
                        return false;
                    }
                }
                ItemStack pistol = ConjuredNenPistolItem.createLoaded();
                if (!p.getInventory().add(pistol)) p.drop(pistol, false);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200, 1, false, true));
                p.serverLevel().sendParticles(ParticleTypes.WAX_ON,
                        p.getX(), p.getEyeY(), p.getZ(), 40, 0.5, 0.5, 0.5, 0.03);
                p.level().playSound(null, p.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("block.amethyst_block.chime"),
                        SoundSource.PLAYERS, 1.0F, 1.0F);
                p.displayClientMessage(Component.literal("§bRevólver reforzado: potencia aumentada."), true);
                return true;
            }
        });

        // MANIPULATOR — Marioneta mayor: levita a VARIOS objetivos del frente y los lanza con más fuerza.
        MauRegistry.register("manipulator_quimera", NenType.MANIPULATOR, MauRarity.RARA, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                final Vec3 launchDir = p.getLookAngle();
                Vec3 focus = blockRayEnd(p, 12.0);
                final List<LivingEntity> targets = livingAround(p, focus, 5.0);
                if (targets.isEmpty()) {
                    p.displayClientMessage(Component.literal("§7No hay objetivos para manipular."), true);
                    return false;
                }
                for (LivingEntity tgt : targets) {
                    tgt.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 1, false, true));
                    level.sendParticles(ParticleTypes.PORTAL,
                            tgt.getX(), tgt.getY() + 0.5, tgt.getZ(), 20, 0.3, 0.6, 0.3, 0.1);
                }
                MauEffects.add(new MauEffects.Active() {
                    int t = 0;
                    @Override public boolean tick() {
                        t++;
                        if (!p.isAlive()) return false;
                        if (t >= 40) {
                            for (LivingEntity tgt : targets) {
                                if (!tgt.isAlive()) continue;
                                tgt.push(launchDir.x * 2.6, 0.9, launchDir.z * 2.6);
                                tgt.hurtMarked = true;
                                tgt.hurtServer(level, p.damageSources().playerAttack(p), 4.0F);
                            }
                            return false;
                        }
                        return true;
                    }
                });
                return true;
            }
        });

        // SPECIALIST — Dominio absoluto: zona MAYOR (8) y más duradera (10s) con debilidad añadida.
        MauRegistry.register("specialist_quimera", NenType.SPECIALIST, MauRarity.RARA, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                final Vec3 center = p.position();
                final double radius = 8.0;
                level.playSound(null, p.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("particle.soul_escape"),
                        SoundSource.PLAYERS, 1.0F, 0.5F);
                MauEffects.add(new MauEffects.Active() {
                    int t = 0; final int dur = 200; // 10s
                    @Override public boolean tick() {
                        t++;
                        if (!p.isAlive()) return false;
                        for (int i = 0; i < 10; i++) {
                            double a = (t * 0.25 + i * (Math.PI / 5));
                            double x = center.x + Math.cos(a) * radius;
                            double z = center.z + Math.sin(a) * radius;
                            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, center.y + 0.2, z, 1, 0, 0.3, 0, 0.0);
                            level.sendParticles(ParticleTypes.WITCH, x, center.y + 1.0, z, 1, 0, 0, 0, 0.0);
                        }
                        if (t % 20 == 0) {
                            int inside = 0;
                            for (LivingEntity e : livingAround(p, center, radius)) {
                                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
                                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1));
                                inside++;
                            }
                            if (inside > 0) p.heal(Math.min(5.0F, inside));
                        }
                        return t < dur;
                    }
                });
                return true;
            }
        });
    }

    /** Onda de aterrizaje del Meteoro (Quimera Enhancer): cráter y AoE mayores que aturden. */
    private static void meteorImpact(ServerPlayer p, ServerLevel level) {
        Vec3 c = p.position();
        level.playSound(null, p.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.generic.explode"),
                SoundSource.PLAYERS, 1.4F, 0.6F);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 10, 2.0, 0.2, 2.0, 0.0);
        crater(level, p.blockPosition(), 3);
        for (LivingEntity e : MauTechnique.livingAround(p, c, 7.0)) {
            MauTechnique.pushFrom(e, c, 1.9, 1.1);
            e.hurtServer(level, p.damageSources().playerAttack(p), 6.0F);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2)); // aturde
        }
    }

    /** Impacto elemental unificado según la afinidad (reutilizado por el Torrente Quimera). */
    private static void elementalStrike(ServerPlayer p, ServerLevel level, Vec3 impact, double nearRadius,
                                        com.myhunterxh.nen.ElementAffinity ea) {
        BlockPos at = BlockPos.containing(impact);
        List<LivingEntity> near = MauTechnique.livingAround(p, impact, nearRadius);
        if (ea == null) ea = com.myhunterxh.nen.ElementAffinity.NONE;
        switch (ea) {
            case FUEGO  -> elementFire(p, level, at, near, impact);
            case AGUA   -> elementWater(p, level, at, near, impact);
            case HIELO  -> elementIce(p, level, at, near, impact);
            case RAYO   -> elementLightning(p, level, near, impact);
            case TIERRA -> elementEarth(p, level, at, impact);
            case VIENTO -> elementWind(p, level, impact);
            case VENENO -> elementPoison(p, level, impact);
            default     -> { for (LivingEntity e : near) e.hurtServer(level, p.damageSources().playerAttack(p), 4.0F); }
        }
    }

    // ── MAUs NUEVAS (diseñadas aparte, universales) ─────────────────────────────
    // Se registran por id y son equipables por cualquier tipo una vez desbloqueadas
    // (cap.unlockMau). El desbloqueo concreto (por evento) se cablea aparte.
    private static void registerExtraMaus() {
        // Paso de Vacío: retroceso brusco + breve resistencia, para zafarse de un aprieto.
        MauRegistry.register("vacuum_step", null, MauRarity.RARA, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                Vec3 back = p.getLookAngle().scale(-1.4);
                p.push(back.x, 0.45, back.z);
                p.hurtMarked = true;
                p.fallDistance = 0.0F;
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1, false, true));
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
                particles(level, ParticleTypes.CLOUD, p.position(), 24, 0.4, 0.05);
                level.playSound(null, p.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("entity.enderman.teleport"),
                        SoundSource.PLAYERS, 0.7F, 1.3F);
                return true;
            }
        });
        // Nova de Aura: onda radial que empuja y ralentiza a los seres cercanos.
        MauRegistry.register("aura_nova", null, MauRarity.RARA, new MauTechnique() {
            @Override public boolean execute(ServerPlayer p, INenCapability cap) {
                ServerLevel level = p.serverLevel();
                Vec3 c = p.position();
                for (LivingEntity t : livingAround(p, c, 5.0)) {
                    pushFrom(t, c, 1.2, 0.35);
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                }
                particles(level, ParticleTypes.EXPLOSION, c, 4, 1.2, 0.0);
                particles(level, ParticleTypes.CLOUD, c, 30, 2.0, 0.05);
                level.playSound(null, p.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("entity.generic.explode"),
                        SoundSource.PLAYERS, 0.8F, 1.2F);
                return true;
            }
        });
    }
}
