package com.myhunterxh.hatsu;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.ElementAffinity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Efectos de impacto destructivo y ambiental compartidos por los Hatsus (Fase X, parte 1).
 * Crateres, ondas de choque visuales y alteraciones elementales del terreno. Estos
 * helpers NO aplican ni modifican el dano: solo anaden impacto fisico y visual al mundo.
 * Toda magnitud sale de {@link NenConfig} (nada hardcodeado) y el interruptor maestro
 * {@code impact.block_damage} permite desactivar la destruccion de bloques (anti-griefing).
 */
public final class HatsuImpact {

    private HatsuImpact() {}

    /** True si la destruccion/alteracion de bloques esta habilitada por config. */
    public static boolean blockDamageEnabled() {
        return NenConfig.COMMON.impactBlockDamage.get();
    }

    /** Punto de impacto: primer bloque solido en la linea de mira (o el punto final). */
    public static Vec3 lookImpact(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(range));
        BlockHitResult hit = p.level().clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == BlockHitResult.Type.MISS ? end : hit.getLocation();
    }

    /**
     * Cratere pequeno alrededor del centro: rompe bloques (con drops) respetando el techo
     * de dureza de config (no toca obsidiana/bedrock). Radio de config {@code crater_radius}.
     */
    public static void crater(ServerLevel level, BlockPos center) {
        crater(level, center, NenConfig.COMMON.impactCraterRadius.get());
    }

    /** Cratere de explosion grande. Radio de config {@code explosion_radius}. */
    public static void blast(ServerLevel level, Vec3 center) {
        BlockPos at = BlockPos.containing(center);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 6, 1.5, 0.4, 1.5, 0.0);
        level.playSound(null, at, ModSounds.vanilla("entity.generic.explode"),
                SoundSource.PLAYERS, 1.2F, 0.8F);
        crater(level, at, NenConfig.COMMON.impactExplosionRadius.get());
    }

    /** Onda de choque visual (sin daño): partículas de nube + cratere fisico. */
    public static void shockwave(ServerLevel level, Vec3 center) {
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 4, 1.2, 0.2, 1.2, 0.0);
        level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 0.1, center.z, 30, 2.0, 0.1, 2.0, 0.05);
        level.playSound(null, BlockPos.containing(center), ModSounds.vanilla("entity.generic.explode"),
                SoundSource.PLAYERS, 1.0F, 1.1F);
        crater(level, BlockPos.containing(center), NenConfig.COMMON.impactCraterRadius.get());
    }

    /** Cratere fisico de radio explicito (usado por el casteo cargado para agrandarlo). */
    public static void crater(ServerLevel level, BlockPos center, int radius) {
        if (!blockDamageEnabled() || radius <= 0) return;
        if (com.myhunterxh.dimension.ArenaProtection.isProtected(level, center)) return;
        double maxHardness = NenConfig.COMMON.impactMaxBlockHardness.get();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -1; dy <= 0; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (center.distSqr(pos) > (radius + 0.5) * (radius + 0.5)) continue;
                    BlockState st = level.getBlockState(pos);
                    if (st.isAir()) continue;
                    float hardness = st.getDestroySpeed(level, pos);
                    if (hardness < 0 || hardness > maxHardness) continue; // respeta indestructibles
                    level.destroyBlock(pos, true);
                }
            }
        }
    }

    /**
     * Cráter masivo con profundidad para técnicas devastadoras (Big Bang, etc.). Cilindro de
     * radio {@code radius} y profundidad {@code depth}. Respeta arenas e indestructibles.
     */
    public static void bigCrater(ServerLevel level, BlockPos center, int radius, int depth) {
        if (!blockDamageEnabled() || radius <= 0) return;
        if (com.myhunterxh.dimension.ArenaProtection.isProtected(level, center)) return;
        double maxHardness = NenConfig.COMMON.impactMaxBlockHardness.get();
        int r2 = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > r2) continue;
                for (int dy = -depth; dy <= 1; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(pos);
                    if (st.isAir()) continue;
                    float hardness = st.getDestroySpeed(level, pos);
                    if (hardness < 0 || hardness > maxHardness) continue;
                    level.destroyBlock(pos, true);
                }
            }
        }
    }

    /**
     * Alteracion elemental del terreno en el punto de impacto, segun la afinidad del
     * Transmutador. No aplica daño; solo deja huella ambiental temática. Respeta el
     * interruptor de config {@code impact.elemental_terrain}.
     */
    public static void elementalGround(ServerLevel level, Vec3 impact, ElementAffinity affinity) {
        if (!NenConfig.COMMON.impactElementalTerrain.get()) return;
        BlockPos at = BlockPos.containing(impact);
        switch (affinity) {
            case FUEGO -> {
                level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 30, 1.2, 0.8, 1.2, 0.02);
                if (!blockDamageEnabled()) return;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    BlockPos col = at.offset(dx, 0, dz);
                    if (level.getBlockState(col).isSolidRender(level, col) && level.getBlockState(col.above()).isAir()) {
                        level.setBlockAndUpdate(col.above(), Blocks.FIRE.defaultBlockState());
                    }
                }
            }
            case AGUA -> {
                level.sendParticles(ParticleTypes.SPLASH, impact.x, impact.y, impact.z, 30, 1.2, 0.6, 1.2, 0.1);
                if (!blockDamageEnabled()) return;
                for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                    BlockPos pos = at.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(pos);
                    if (st.is(Blocks.FIRE)) level.removeBlock(pos, false);
                    else if (st.getFluidState().is(Fluids.LAVA)) {
                        level.setBlockAndUpdate(pos, st.getFluidState().isSource()
                                ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
                    }
                }
            }
            case HIELO -> {
                level.sendParticles(ParticleTypes.SNOWFLAKE, impact.x, impact.y, impact.z, 40, 1.5, 0.8, 1.5, 0.02);
                if (!blockDamageEnabled()) return;
                for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                    BlockPos pos = at.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(pos);
                    if (st.getFluidState().is(Fluids.WATER) && st.getFluidState().isSource()) {
                        level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
                    } else if (st.isSolidRender(level, pos) && level.getBlockState(pos.above()).isAir()) {
                        level.setBlockAndUpdate(pos.above(), Blocks.SNOW.defaultBlockState());
                    }
                }
            }
            case RAYO -> level.sendParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z, 30, 1.0, 0.8, 1.0, 0.2);
            case TIERRA -> {
                level.sendParticles(ParticleTypes.CRIT, impact.x, impact.y, impact.z, 20, 1.0, 0.5, 1.0, 0.0);
                if (!blockDamageEnabled() || com.myhunterxh.dimension.ArenaProtection.isProtected(level, at)) return;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    BlockPos base = at.offset(dx, 0, dz);
                    if (level.getBlockState(base.above()).isAir()) {
                        level.setBlockAndUpdate(base.above(), Blocks.STONE.defaultBlockState());
                    }
                }
            }
            case VIENTO -> {
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, impact.x, impact.y, impact.z, 8, 2.0, 1.0, 2.0, 0.0);
                if (!blockDamageEnabled() || com.myhunterxh.dimension.ArenaProtection.isProtected(level, at)) return;
                for (int dx = -2; dx <= 2; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -2; dz <= 2; dz++) {
                    BlockPos pos = at.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(pos);
                    if (!st.isAir() && st.getDestroySpeed(level, pos) == 0.0F) {
                        level.destroyBlock(pos, true); // instabreak: plantas/hojas/hierba
                    }
                }
            }
            case VENENO -> level.sendParticles(ParticleTypes.SNEEZE, impact.x, impact.y, impact.z, 30, 1.5, 0.8, 1.5, 0.02);
            default -> { /* NONE: sin huella elemental */ }
        }
    }
}
