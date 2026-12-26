package com.myhunterxh.company;

import com.myhunterxh.block.ClanBannerEntity;
import com.myhunterxh.common.config.NenConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Las obras: los constructores ponen el plano bloque a bloque. El trabajo cuenta aunque no haya nadie; los bloques esperan a que lo haya. */
public final class Works {

    /** Los que se pueden poner de golpe al volver. */
    private static final int MOST = 48;
    /** Hasta dónde se rellena el suelo cuando hay un hueco debajo. */
    private static final int FOOTING = 6;
    private static final int FLAGS = Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS;

    /** Un bloque de la obra. {@code ground}: solo si ahí no hay suelo firme. */
    private record Step(int x, int y, int z, BlockState state, boolean ground) {}

    private static final Map<String, List<Step>> STEPS = new HashMap<>();

    private Works() {}

    /** Los pasos, en orden: despejar de arriba abajo, cimientos, el resto capa a capa y, al final, lo que se cuelga o se apoya. */
    private static synchronized List<Step> steps(BuildingKind kind, int level) {
        return STEPS.computeIfAbsent(kind.id + level, k -> {
            Plan plan = Plans.of(kind, level);
            List<Step> clear = new ArrayList<>(), solid = new ArrayList<>(), last = new ArrayList<>();
            for (int y = 0; y < plan.height; y++) for (int z = 0; z < plan.depth; z++) for (int x = 0; x < plan.width; x++) {
                BlockState s = plan.get(x, y, z);
                if (s == null && y == 0) solid.add(new Step(x, y, z, Blocks.GRASS_BLOCK.defaultBlockState(), true));
                else if (s == null || s.isAir()) clear.add(new Step(x, y, z, Blocks.AIR.defaultBlockState(), false));
                else (leans(s) ? last : solid).add(new Step(x, y, z, s, false));
            }
            clear.sort(Comparator.comparingInt(s -> -s.y()));
            List<Step> all = new ArrayList<>(clear);
            for (int y = -FOOTING; y < 0; y++) for (int z = 0; z < plan.depth; z++) for (int x = 0; x < plan.width; x++) {
                all.add(new Step(x, y, z, Blocks.DIRT.defaultBlockState(), true));
            }
            all.addAll(solid);
            all.addAll(last);
            return all;
        });
    }

    /** Lo que se cae si no tiene ya a su lado aquello en lo que se apoya. */
    private static boolean leans(BlockState s) {
        return !s.blocksMotion() || !s.getFluidState().isEmpty() || s.is(Blocks.LANTERN) || s.is(Blocks.CHAIN) || s.is(Blocks.CAKE) || s.is(Blocks.ANVIL)
                || s.getBlock() instanceof BedBlock || s.is(net.minecraft.tags.BlockTags.FLOWER_POTS);
    }

    /** Media cama o media puerta: sola, Minecraft la quitaría antes de que llegue la otra mitad. */
    private static boolean isHalf(BlockState s) {
        return s.getBlock() instanceof BedBlock || s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF);
    }

    /** De 0 a 1, por dónde va la obra. */
    public static float progress(Building b) { return b.works ? Math.min(1, b.step / (float) steps(b.kind, b.target).size()) : 1; }

    /** Un segundo de obra. */
    static void second(ServerLevel level, Clan clan) {
        double hands = Staff.hands(clan);
        for (Building b : clan.buildings) {
            if (!b.works) continue;
            b.due = Math.min(b.due + hands * NenConfig.COMMON.clanBuildRate.get(), steps(b.kind, b.target).size());
            if (build(level, b, MOST)) {
                boolean fixed = b.target == b.level;
                b.finish();
                hang(level, clan, b);
                Staff.place(clan);
                Roads.redo(clan);
                if (!fixed) clan.addFame(15 * (1 << b.level - 1));
                clan.report(1, fixed ? "fixed" : "built", "@clan.myhunterxh.building." + b.kind.id, "" + b.level);
                level.playSound(null, b.middle(), net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8F, 1.2F);
            }
            break; // de una en una: la siguiente espera
        }
        if (clan.clock % 5 != 0) return;
        for (Building b : clan.buildings) if (!b.works && b.level > 0) inspect(level, clan, b);
        fly(level, clan);
        camp(level, clan);
    }

    /** El estandarte del clan, en todas partes: el del suelo y los de cada edificio que lo tenga viejo o no lo tenga. */
    static void fly(ServerLevel level, Clan clan) {
        ClanBannerEntity.refresh(level, clan);
        for (Building b : clan.buildings) hang(level, clan, b);
    }

    /** Lo cuelga en los sitios que dice el plano, si no hay nada puesto. Lo que cuelgue alguien por su cuenta no se toca. */
    static void hang(ServerLevel level, Clan clan, Building b) {
        if (b.works || b.level == 0 || b.hung == clan.flagId() + 1) return;
        List<Plan.Spot> spots = Plans.of(b.kind, b.level).flags;
        for (Plan.Spot s : spots) if (!level.isLoaded(b.at(s.x(), s.y(), s.z()))) return;
        Flag flag = Flag.open(clan.flag(), level.registryAccess());
        for (Plan.Spot s : spots) {
            BlockPos at = b.at(s.x(), s.y(), s.z());
            BlockState now = level.getBlockState(at), want = flag.wall().defaultBlockState().setValue(WallBannerBlock.FACING, b.turn.rotate(s.face()));
            if (!now.isAir() && !(now.getBlock() instanceof WallBannerBlock) || !want.canSurvive(level, at)) continue;
            level.setBlock(at, want, FLAGS);
            if (!(level.getBlockEntity(at) instanceof BannerBlockEntity cloth)) continue;
            cloth.applyComponentsFromItemStack(flag.stack());
            cloth.setChanged();
            level.sendBlockUpdated(at, want, want, Block.UPDATE_ALL);
        }
        b.hung = clan.flagId() + 1;
    }

    /** La hoguera, a unos pasos del estandarte: es lo primero que hay, y si se quita se vuelve a encender. */
    static void camp(ServerLevel level, Clan clan) {
        if (clan.fire != null && (!level.isLoaded(clan.fire) || level.getBlockState(clan.fire).is(Blocks.CAMPFIRE))) return;
        for (int r = 3; r <= 14; r++) for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, clan.banner.offset((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r)));
            BlockState on = level.getBlockState(at.below()), now = level.getBlockState(at);
            boolean busy = clan.buildings.stream().anyMatch(b -> b.covers(at.getX(), at.getZ(), 1));
            if (busy || !level.isLoaded(at) || Math.abs(at.getY() - clan.banner.getY()) > 3 || !(now.isAir() || now.canBeReplaced()) || !now.getFluidState().isEmpty() || !Plots.isWild(on)
                    || !on.isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) continue;
            level.setBlock(at, Blocks.CAMPFIRE.defaultBlockState(), Block.UPDATE_ALL);
            clan.fire = at;
            return;
        }
    }

    /** Pone lo que toque. True si ha terminado. */
    private static boolean build(ServerLevel level, Building b, int most) {
        List<Step> steps = steps(b.kind, b.target);
        int put = 0;
        while (b.step < steps.size()) {
            Step s = steps.get(b.step);
            BlockPos at = b.at(s.x(), s.y(), s.z());
            if (level.isOutsideBuildHeight(at)) { // en un mundo plano los cimientos llegan al fondo
                b.step++;
                continue;
            }
            if (!level.isLoaded(at)) return false;
            BlockState now = level.getBlockState(at), want = s.state().rotate(b.turn);
            boolean done = s.ground() ? now.isFaceSturdy(level, at, net.minecraft.core.Direction.UP) : now.is(want.getBlock()) && sameWay(now, want);
            if (!done) {
                if (most != Integer.MAX_VALUE && (b.due < 1 || put >= most)) return false;
                b.due--;
                put++;
                level.setBlock(at, isHalf(want) ? want : Block.updateFromNeighbourShapes(want, level, at), FLAGS);
                if (put == 1) {
                    BlockState heard = want.isAir() ? now : want;
                    SoundType sound = heard.getSoundType();
                    level.playSound(null, at, want.isAir() ? sound.getBreakSound() : sound.getPlaceSound(), SoundSource.BLOCKS, 0.7F, sound.getPitch() * 0.9F);
                }
            }
            b.step++;
        }
        return true;
    }

    /** Mismo bloque y mirando igual: lo que cambia solo por sus vecinos no cuenta. */
    private static boolean sameWay(BlockState now, BlockState want) {
        for (var p : new net.minecraft.world.level.block.state.properties.Property<?>[] {
                net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,
                net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS,
                net.minecraft.world.level.block.state.properties.BlockStateProperties.SLAB_TYPE,
                net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART}) {
            if (want.hasProperty(p) && now.hasProperty(p) && !want.getValue(p).equals(now.getValue(p))) return false;
        }
        return true;
    }

    /** ¿Sigue ahí su puesto de trabajo? */
    private static void inspect(ServerLevel level, Clan clan, Building b) {
        Plan plan = Plans.of(b.kind, b.level);
        BlockPos at = b.at(plan.coreX, plan.coreY, plan.coreZ);
        if (!level.isLoaded(at)) return;
        BlockState there = level.getBlockState(at);
        boolean gone = !there.is(plan.core().getBlock());
        // A los treinta segundos lo reponen, si nadie ha puesto otra cosa en su sitio.
        if (gone && b.broken && (there.isAir() || there.canBeReplaced()) && ++b.mend >= 6) {
            level.setBlock(at, plan.core().rotate(b.turn), FLAGS);
            gone = false;
        }
        if (gone == b.broken) return;
        b.mend = 0;
        b.broken = gone;
        clan.settle();
        clan.report(gone ? -1 : 0, gone ? "broken" : "fixed", "@clan.myhunterxh.building." + b.kind.id);
    }

    /** Todo de golpe, para las pruebas y los comandos. */
    static void rush(ServerLevel level, Clan clan, Building b) {
        for (int i = 0; i < 400 && !build(level, b, Integer.MAX_VALUE); i++) { }
        b.finish();
        hang(level, clan, b);
        clan.settle();
    }
}
