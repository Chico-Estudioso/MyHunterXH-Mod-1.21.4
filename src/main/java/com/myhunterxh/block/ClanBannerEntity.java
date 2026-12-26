package com.myhunterxh.block;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.company.Clan;
import com.myhunterxh.company.Flag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** El dibujo que lleva el Estandarte del Clan plantado en el suelo. La tela la mueve {@code client/render/ClanBannerRenderer}. */
public class ClanBannerEntity extends BlockEntity {

    private CompoundTag design = Flag.NONE;
    /** Ya abierto, para no hacerlo en cada imagen. */
    private Flag opened;

    public ClanBannerEntity(BlockPos pos, BlockState state) { super(ModBlocks.CLAN_BANNER_ENTITY.get(), pos, state); }

    public Flag flag(HolderLookup.Provider registries) {
        if (opened == null) opened = Flag.open(design, registries);
        return opened;
    }

    /** El estandarte de ese clan lleva su dibujo. Los que se plantaron antes de que hubiera dibujos se enteran aquí. */
    public static void refresh(ServerLevel level, Clan clan) {
        BlockPos at = clan.banner;
        if (at == null || !level.isLoaded(at) || !level.getBlockState(at).is(ModBlocks.CLAN_BANNER.get())) return;
        boolean old = !level.getChunkAt(at).getBlockEntities().containsKey(at);
        if (!(level.getBlockEntity(at) instanceof ClanBannerEntity e) || !old && e.design.equals(clan.flag())) return;
        e.design = clan.flag();
        e.opened = null;
        e.setChanged();
        level.sendBlockUpdated(at, e.getBlockState(), e.getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("design", design);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        design = tag.getCompound("design");
        opened = null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    /** Si el cliente no sabía que aquí hubiera nada que dibujar, tiene que volver a mirar este trozo de mundo. */
    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        super.onDataPacket(net, packet, registries);
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
    }
}
