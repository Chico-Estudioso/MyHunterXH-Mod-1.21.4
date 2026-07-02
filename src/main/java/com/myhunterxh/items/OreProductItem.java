package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Ítem genérico de la cadena <b>OreRuti</b> (cultivo de menas). Un mismo tipo de ítem (semilla de
 * mena, esencia, semilla de plantación, fragmento) guarda en su componente de datos el <b>mineral de
 * destino</b> (id del bloque de mena). El nivel de la cadena lo da el propio ítem; el mineral, el
 * tooltip. Así 4 ítems cubren todos los minerales.
 */
public class OreProductItem extends Item {

    private static final String TAG_ORE = "Ore";

    public OreProductItem(Properties properties) {
        super(properties);
    }

    /** Crea {@code count} unidades de {@code item} para el mineral {@code oreId}. */
    public static ItemStack create(ItemLike item, ResourceLocation oreId, int count) {
        ItemStack stack = new ItemStack(item, count);
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_ORE, oreId.toString());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** Id del mineral guardado, o cadena vacía si no lo tiene. */
    public static String oreId(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString(TAG_ORE);
    }

    /** Nombre legible del mineral guardado, o {@code null} si no lo tiene. */
    public static Component oreName(ItemStack stack) {
        String id = oreId(stack);
        if (id.isEmpty()) return null;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return null;
        return BuiltInRegistries.BLOCK.getOptional(rl)
                .map(Block::getName)
                .map(c -> (Component) c)
                .orElse(Component.literal(id));
    }

    /** Siguiente eslabón de la cadena al combinar 9→1 (mismo mineral), o {@code null} si no combina. */
    private Item nextTier() {
        if (this == ModItems.ORE_SEED.get()) return ModItems.SEED_ESSENCE.get();
        if (this == ModItems.SEED_ESSENCE.get()) return ModItems.PLANTING_SEED.get();
        return null; // planting_seed se planta; ore_fragment → lingote (fase posterior)
    }

    /** Clic derecho: combina 9 unidades del mismo mineral en 1 del siguiente nivel. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        Item next = nextTier();
        String ore = oreId(held);
        if (next == null || ore.isEmpty() || held.getCount() < 9) return InteractionResult.PASS;
        ResourceLocation rl = ResourceLocation.tryParse(ore);
        if (rl == null) return InteractionResult.PASS;

        if (!level.isClientSide()) {
            held.shrink(9);
            ItemStack result = create(next, rl, 1);
            if (!player.addItem(result)) player.drop(result, false);
            level.playSound(null, player.blockPosition(),
                    ModSounds.vanilla("block.amethyst_block.chime"), SoundSource.PLAYERS, 0.7F, 1.3F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Component ore = oreName(stack);
        if (ore != null) {
            tooltip.add(Component.translatable("item.myhunterxh.ore_product.of", ore));
        }
        if (this == ModItems.ORE_SEED.get() || this == ModItems.SEED_ESSENCE.get()) {
            tooltip.add(Component.translatable("item.myhunterxh.ore_product.combine"));
        }
    }
}
