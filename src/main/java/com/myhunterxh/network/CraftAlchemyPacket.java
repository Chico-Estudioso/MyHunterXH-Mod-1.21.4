package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.quimera.AlchemyRecipe;
import com.myhunterxh.quimera.AlchemyRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: intenta crear una receta de la Mesa de Alquimia. El servidor comprueba que
 * el jugador tenga los ingredientes en su inventario, los consume y entrega la salida.
 */
public record CraftAlchemyPacket(String recipeId) implements CustomPacketPayload {

    public static final Type<CraftAlchemyPacket> TYPE = new Type<>(MyHunterXH.id("craft_alchemy"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CraftAlchemyPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeUtf(p.recipeId),
                    buf -> new CraftAlchemyPacket(buf.readUtf()));

    public static void handleServer(CraftAlchemyPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            AlchemyRecipe recipe = AlchemyRecipes.byId(payload.recipeId);
            if (recipe == null) return;
            if (!AlchemyRecipes.isKnown(com.myhunterxh.nen.capability.NenCapabilityProvider.get(player), recipe)) return;

            if (!AlchemyRecipes.hasIngredients(player, recipe)) {
                player.displayClientMessage(Component.translatable("quimera.myhunterxh.missing_ingredients"), true);
                return;
            }

            // Receta especial: la Ciencia Quimera desbloquea el Mau QUIMERA de TU tipo (no da un ítem).
            if (recipe.id().equals("quimera_mau")) {
                com.myhunterxh.nen.capability.INenCapability cap =
                        com.myhunterxh.nen.capability.NenCapabilityProvider.get(player);
                String q = cap.getNenType().getSerialName() + "_quimera";
                if (!com.myhunterxh.nen.mau.MauRegistry.exists(q)) {
                    player.displayClientMessage(Component.literal("§7Tu tipo de Nen no tiene Mau Quimera."), true);
                    return;
                }
                if (cap.getUnlockedMaus().contains(q)) {
                    player.displayClientMessage(Component.literal("§7Ya dominas tu Mau Quimera."), true);
                    return;
                }
                AlchemyRecipes.consume(player, recipe);
                cap.unlockMau(q);
                com.myhunterxh.nen.capability.NenCapabilityProvider.sync(player);
                player.displayClientMessage(Component.translatable("mau.myhunterxh.unlocked",
                        Component.translatable("mau.myhunterxh." + q)), true);
                return;
            }

            AlchemyRecipes.consume(player, recipe);
            ItemStack output = recipe.outputStack();
            if (!player.getInventory().add(output)) player.drop(output, false);
            player.displayClientMessage(
                    Component.translatable("quimera.myhunterxh.crafted", output.getHoverName()), true);
        });
    }

    @Override
    public Type<CraftAlchemyPacket> type() {
        return TYPE;
    }
}
