package com.myhunterxh.items;

import com.myhunterxh.common.registry.ContinentBlocks;
import com.myhunterxh.expedition.BreathSeed;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.AuraEye;
import com.myhunterxh.story.StoryEncounters;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** La semilla del tercer acto. Se planta en cualquier suelo firme; en el capítulo 9 abre los nodos en la mano. */
public class BreathSeedItem extends Item {

    public BreathSeedItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer p)) return InteractionResultHolder.success(player.getItemInHand(hand));
        INenCapability cap = NenCapabilityProvider.get(p);
        if (UnderworldStory.canCrackSeed(p) && !AuraEye.isOpen(cap)) {
            AuraEye.open(p, cap);
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        p.displayClientMessage(Component.translatable("item.myhunterxh.breath_seed.hint"), true);
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos at = level.getBlockState(context.getClickedPos()).canBeReplaced() ? context.getClickedPos() : context.getClickedPos().relative(context.getClickedFace());
        BlockState sapling = ContinentBlocks.BREATH_SAPLING.get().defaultBlockState();
        // En un combate la semilla no se suelta: se usa.
        if (!(context.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (StoryEncounters.isFighting(p)) return use(level, p, context.getHand()).getResult();
        if (context.getClickedFace() != Direction.UP && at != context.getClickedPos() || !level.getBlockState(at).canBeReplaced()
                || !level.getFluidState(at).isEmpty() || !sapling.canSurvive(level, at) || !p.mayUseItemAt(at, Direction.UP, context.getItemInHand())
                || com.myhunterxh.dimension.ArenaProtection.isProtected(level, at)) {
            p.displayClientMessage(Component.translatable("item.myhunterxh.breath_seed.no_place"), true);
            return InteractionResult.FAIL;
        }
        if (NenCapabilityProvider.get(p).expedition().isSeedArc() && !NenCapabilityProvider.get(p).expedition().isSeedFound()) {
            p.displayClientMessage(Component.translatable("item.myhunterxh.breath_seed.not_yet"), true);
            return InteractionResult.FAIL;
        }
        level.setBlockAndUpdate(at, sapling);
        context.getItemInHand().consume(1, p);
        BreathSeed.planted(p, at);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Lore.add(tooltip, Component.translatable("item.myhunterxh.breath_seed.desc"));
    }
}
