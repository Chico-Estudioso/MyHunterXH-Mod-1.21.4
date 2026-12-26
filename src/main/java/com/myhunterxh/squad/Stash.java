package com.myhunterxh.squad;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.in.Unseen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;
import java.util.function.ToDoubleFunction;

/** Los dos cofres de un sitio: el que se ve, que se llena al abrirlo, y el escondido con In, que ni está hasta que alguien lo encuentra. */
final class Stash {

    private final ServerLevel level;
    @Nullable BlockPos chest, veiled;
    boolean taken, shown;

    Stash(ServerLevel level) { this.level = level; }

    /** ¿Es ese, y todavía sin abrir? */
    boolean isWaiting(BlockPos pos) { return !taken && pos.equals(chest) && level.getBlockEntity(pos) instanceof ChestBlockEntity box && box.isEmpty(); }

    /** ¿Es el escondido, ya encontrado y con algo dentro? */
    boolean isFound(BlockPos pos) { return shown && pos.equals(veiled) && level.getBlockEntity(pos) instanceof ChestBlockEntity box && !box.isEmpty(); }

    void fill(ServerPlayer p, Spoil spoil, double worth) {
        if (chest == null || !(level.getBlockEntity(chest) instanceof ChestBlockEntity box)) return;
        taken = true;
        Spoils.fill(box, spoil, worth, NenCapabilityProvider.get(p), level.random);
    }

    /** Si se lo ha llevado un golpe, vuelve: lo ganado no se pierde. */
    void mend(BlockState state) {
        if (chest != null && !taken && !level.getBlockState(chest).is(Blocks.CHEST) && level.getBlockState(chest).canBeReplaced()) level.setBlockAndUpdate(chest, state);
    }

    /** El escondido solo le brilla a quien mira con Gyo o con En, y aparece al acercarse a tocarlo. Devuelve a quien lo acaba de encontrar. */
    @Nullable ServerPlayer shimmer(BiConsumer<BlockPos, BlockState> put, ToDoubleFunction<ServerPlayer> worth) {
        if (veiled == null || shown) return null;
        Vec3 c = Vec3.atCenterOf(veiled);
        for (ServerPlayer p : level.players()) {
            double far = p.getEyePosition().distanceTo(c);
            if (far > 16 || !Unseen.looks(p)) continue;
            level.sendParticles(p, ParticleTypes.WITCH, false, c.x, c.y, c.z, 6, 0.35, 0.3, 0.35, 0);
            level.sendParticles(p, ParticleTypes.END_ROD, false, c.x, c.y, c.z, 1, 0.3, 0.3, 0.3, 0.01);
            if (far > 3.5) continue;
            shown = true;
            put.accept(veiled, Blocks.CHEST.defaultBlockState());
            if (level.getBlockEntity(veiled) instanceof ChestBlockEntity box) Spoils.fill(box, Spoil.VEILED, worth.applyAsDouble(p), NenCapabilityProvider.get(p), level.random);
            level.playSound(null, veiled, ModSounds.vanilla("block.amethyst_block.chime"), SoundSource.PLAYERS, 1.0F, 0.8F);
            p.displayClientMessage(Band.tr("veiled"), true);
            return p;
        }
        return null;
    }
}
