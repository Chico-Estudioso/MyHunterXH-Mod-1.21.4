package com.myhunterxh.block;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.prestige.Mineral;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/**
 * Mena de uno de los minerales del prestigio. Solo se la lleva quien ha renacido bastantes veces para reconocerla: a los demás les
 * sale la piedra de siempre, que es también lo que ven ({@code client/render/MineralVeil}).
 */
public class MineralOreBlock extends Block {

    private final Mineral mineral;

    public MineralOreBlock(Mineral mineral, Properties properties) {
        super(properties);
        this.mineral = mineral;
    }

    public Mineral mineral() { return mineral; }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof LivingEntity who) {
            INenCapability cap = NenCapabilityProvider.getOrNull(who);
            if (cap != null && mineral.isKnownWith(cap.innate().rebirths())) return super.getDrops(state, params);
        }
        return mineral.base().defaultBlockState().getDrops(params);
    }
}
