package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.items.AuraVialItem;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: extrae aura propia hacia un vial del tipo indicado (en la Mesa de Alquimia).
 * Coste: tu tipo, {@link #BASE_COST}; tus 2 afinidades (tipos adyacentes), el doble. Los tipos no
 * adyacentes no se pueden autoextraer (requieren transfusión).
 */
public record ExtractAuraPacket(String typeName) implements CustomPacketPayload {

    public static final Type<ExtractAuraPacket> TYPE = new Type<>(MyHunterXH.id("extract_aura"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ExtractAuraPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeUtf(p.typeName),
                    buf -> new ExtractAuraPacket(buf.readUtf()));

    /** Coste base de aura por vial (tipo propio). Las afinidades cuestan el doble. */
    public static final float BASE_COST = 60.0F;

    /** Coste de extraer un vial del tipo {@code target} para un usuario de tipo {@code self}. */
    public static float costFor(NenType self, NenType target) {
        int dist = self.hexDistance(target);
        return BASE_COST * (dist == 0 ? 1.0F : 2.0F);
    }

    /** True si {@code self} puede autoextraer aura del tipo {@code target} (tipo propio o afinidad). */
    public static boolean canSelfExtract(NenType self, NenType target) {
        return self != NenType.UNKNOWN && target != NenType.UNKNOWN && self.hexDistance(target) <= 1;
    }

    public static void handleServer(ExtractAuraPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;

            NenType self = cap.getNenType();
            if (self == NenType.UNKNOWN) {
                player.displayClientMessage(Component.translatable("quimera.myhunterxh.reveal_type"), true);
                return;
            }
            NenType target = NenType.byName(payload.typeName);
            if (target == NenType.UNKNOWN) return;

            if (!canSelfExtract(self, target)) {
                player.displayClientMessage(Component.translatable("quimera.myhunterxh.needs_transfusion"), true);
                return;
            }
            float cost = costFor(self, target);
            if (cap.getCurrentAura() < cost || !cap.consumeAura(cost, false)) {
                player.displayClientMessage(Component.translatable("quimera.myhunterxh.no_aura"), true);
                return;
            }

            ItemStack vial = AuraVialItem.create(target, 1);
            if (!player.getInventory().add(vial)) player.drop(vial, false);
            NenCapabilityProvider.sync(player);
            player.displayClientMessage(Component.translatable("quimera.myhunterxh.extracted",
                    Component.translatable("nen.myhunterxh.type." + target.getSerialName())), true);
        });
    }

    @Override
    public Type<ExtractAuraPacket> type() {
        return TYPE;
    }
}
