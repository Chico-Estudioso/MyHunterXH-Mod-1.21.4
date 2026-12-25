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
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
        return null;
    }

    /**
     * Clic derecho, según el nivel del ítem:
     * <ul>
     *   <li>Semilla / Esencia: combina 9 del mismo mineral en 1 del siguiente nivel.</li>
     *   <li>Semilla de plantación: la "cultiva" y suelta 3 Fragmentos de ese mineral.</li>
     *   <li>Fragmento: 9 del mismo mineral → 1 lingote/resultado de ese mineral.</li>
     * </ul>
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        String ore = oreId(held);
        if (ore.isEmpty()) return InteractionResultHolder.pass(player.getItemInHand(hand));
        ResourceLocation rl = ResourceLocation.tryParse(ore);
        if (rl == null) return InteractionResultHolder.pass(player.getItemInHand(hand));

        // Semilla de plantación → cosecha 3 fragmentos.
        if (this == ModItems.PLANTING_SEED.get()) {
            if (!level.isClientSide()) {
                held.shrink(1);
                give(player, create(ModItems.ORE_FRAGMENT.get(), rl, 3));
                chime(level, player);
            }
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }

        // Fragmento → lingote/resultado (9→1).
        if (this == ModItems.ORE_FRAGMENT.get()) {
            if (held.getCount() < 9) return InteractionResultHolder.pass(player.getItemInHand(hand));
            Item result = fragmentResult(rl);
            if (!level.isClientSide()) {
                held.shrink(9);
                give(player, new ItemStack(result, 1));
                chime(level, player);
            }
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }

        // Semilla / Esencia → siguiente nivel (9→1).
        Item next = nextTier();
        if (next == null || held.getCount() < 9) return InteractionResultHolder.pass(player.getItemInHand(hand));
        if (!level.isClientSide()) {
            held.shrink(9);
            give(player, create(next, rl, 1));
            chime(level, player);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.addItem(stack)) player.drop(stack, false);
    }

    private static void chime(Level level, Player player) {
        level.playSound(null, player.blockPosition(),
                ModSounds.vanilla("block.amethyst_block.chime"), SoundSource.PLAYERS, 0.7F, 1.3F);
    }

    /** Mapea el bloque de mena a su lingote/resultado. Menas desconocidas devuelven el ítem del bloque. */
    private static Item fragmentResult(ResourceLocation oreId) {
        String path = oreId.getPath().replace("deepslate_", "").replace("nether_", "");
        Item mapped = switch (path) {
            case "iron_ore" -> Items.IRON_INGOT;
            case "gold_ore" -> Items.GOLD_INGOT;
            case "copper_ore" -> Items.COPPER_INGOT;
            case "coal_ore" -> Items.COAL;
            case "diamond_ore" -> Items.DIAMOND;
            case "emerald_ore" -> Items.EMERALD;
            case "redstone_ore" -> Items.REDSTONE;
            case "lapis_ore" -> Items.LAPIS_LAZULI;
            case "quartz_ore" -> Items.QUARTZ;
            case "ancient_debris" -> Items.NETHERITE_SCRAP;
            default -> null;
        };
        if (mapped != null) return mapped;
        Item block = BuiltInRegistries.BLOCK.getOptional(oreId).map(Block::asItem).orElse(null);
        return (block != null && block != Items.AIR) ? block : Items.RAW_IRON;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Component ore = oreName(stack);
        if (ore != null) {
            tooltip.add(Component.translatable("item.myhunterxh.ore_product.of", ore));
        }
        if (this == ModItems.PLANTING_SEED.get()) {
            tooltip.add(Component.translatable("item.myhunterxh.ore_product.harvest"));
        } else {
            tooltip.add(Component.translatable("item.myhunterxh.ore_product.combine"));
        }
    }
}
