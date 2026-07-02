package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuCategory;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: elige la aplicación de Shu de una categoría de ítem. Cambiar la app de una
 * categoría tiene un cooldown ({@link #CHANGE_COOLDOWN_TICKS}), gestionado con el mapa de cooldowns.
 */
public record SelectShuAppPacket(String category, String appId) implements CustomPacketPayload {

    public static final Type<SelectShuAppPacket> TYPE = new Type<>(MyHunterXH.id("select_shu_app"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectShuAppPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> { buf.writeUtf(p.category); buf.writeUtf(p.appId); },
                    buf -> new SelectShuAppPacket(buf.readUtf(), buf.readUtf()));

    /** Cooldown para cambiar la app de una categoría (~3 min). */
    public static final int CHANGE_COOLDOWN_TICKS = 3600;

    public static String cooldownKey(ShuCategory cat) { return "shu_" + cat.key(); }

    public static void handleServer(SelectShuAppPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;

            ShuCategory cat = ShuCategory.byKey(payload.category);
            ShuApp app = ShuApp.byId(payload.appId);
            if (cat == null || app == null || app.category() != cat) return;
            // Solo se puede elegir una app ya implementada (las "próximamente" no se equipan).
            if (!app.isImplemented()) return;

            String cdKey = cooldownKey(cat);
            int cd = cap.getHatsuCooldown(cdKey);
            if (cd > 0) {
                player.displayClientMessage(Component.translatable("shu.myhunterxh.change_cooldown",
                        (cd + 19) / 20), true);
                return;
            }

            cap.setShuApp(cat.key(), app.id());
            cap.setHatsuCooldown(cdKey, CHANGE_COOLDOWN_TICKS);
            NenCapabilityProvider.sync(player);
            player.displayClientMessage(Component.translatable("shu.myhunterxh.app_selected",
                    Component.translatable(cat.displayKey()), Component.translatable(app.displayKey())), true);
        });
    }

    @Override
    public Type<SelectShuAppPacket> type() { return TYPE; }
}
