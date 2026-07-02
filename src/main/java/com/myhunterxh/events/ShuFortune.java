package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

import java.util.List;

/**
 * Aplicación de Shu (周) del pico: <b>+2 Fortuna en la próxima mena</b>. Mientras el Shu está activo
 * sobre el pico con esta app, al romper una <b>mena</b> se regeneran sus drops como si el pico tuviera
 * <b>Fortuna +2</b> sobre su nivel actual, reutilizando la tabla de botín vanilla (comportamiento
 * exacto, incluidos los bloques que ignoran Fortuna).
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ShuFortune {

    private ShuFortune() {}

    @SubscribeEvent
    public static void onDrops(final BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;

        ItemStack tool = event.getTool();
        if (ShuEffects.active(player, tool) != ShuApp.FORTUNE_PLUS) return;

        BlockState state = event.getState();
        if (!state.is(Tags.Blocks.ORES)) return;

        ServerLevel level = event.getLevel();
        Holder<Enchantment> fortune = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        int current = EnchantmentHelper.getItemEnchantmentLevel(fortune, tool);

        ItemStack fortuneTool = tool.copy();
        fortuneTool.enchant(fortune, current + 2);

        BlockPos pos = event.getPos();
        List<ItemStack> drops = Block.getDrops(state, level, pos, event.getBlockEntity(), player, fortuneTool);

        event.getDrops().clear();
        for (ItemStack st : drops) {
            if (st.isEmpty()) continue;
            ItemEntity ie = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, st);
            ie.setDefaultPickUpDelay();
            event.getDrops().add(ie);
        }
    }
}
