package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.QuickUse;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.mau.MauRegistry;
import com.myhunterxh.nen.mau.MauTechnique;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquete cliente -> servidor: el jugador activa su tecnica Mau (Shift + clic derecho con
 * la mano vacia). El servidor valida tipo, cooldown y aura, ejecuta la Mau del tipo y
 * aplica coste + cooldown. Sin payload: el tipo se deduce de la capability del jugador.
 */
public record ActivateMauPacket() implements CustomPacketPayload {

    public static final Type<ActivateMauPacket> TYPE =
            new Type<>(MyHunterXH.id("activate_mau"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActivateMauPacket> CODEC =
            StreamCodec.unit(new ActivateMauPacket());

    /** Clave reservada en el mapa de cooldowns de Hatsu (que ya tickea cada tick). */
    public static final String MAU_COOLDOWN_KEY = "mau";

    /** Aura que gasta un Mau, según su rareza. */
    public static float cost(String mau) {
        float mult = switch (MauRegistry.rarityOf(mau)) {
            case COMUN -> 1.0F;
            case RARA -> NenConfig.COMMON.mauAuraCostRareMult.get().floatValue();
            case EPICA -> NenConfig.COMMON.mauAuraCostEpicMult.get().floatValue();
        };
        return NenConfig.COMMON.mauAuraCost.get().floatValue() * mult;
    }

    /** Ticks hasta poder usar otro Mau, según su rareza. */
    public static int cooldown(String mau) {
        double mult = switch (MauRegistry.rarityOf(mau)) {
            case COMUN -> 1.0;
            case RARA -> NenConfig.COMMON.mauCooldownRareMult.get();
            case EPICA -> NenConfig.COMMON.mauCooldownEpicMult.get();
        };
        return Math.max(1, (int) Math.round(NenConfig.COMMON.mauCooldownTicks.get() * mult));
    }

    public static void handleServer(ActivateMauPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && !com.myhunterxh.hatsu.clash.Clashes.holds(player)) fire(player);
        });
    }

    /** Lanza la Mau equipada, si puede. */
    public static void fire(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);

        if (!cap.isNenUnlocked() || QuickUse.MAU.isOff(cap)) return;
        NenType type = cap.getNenType();
        if (type == NenType.UNKNOWN) {
            player.displayClientMessage(
                    Component.translatable("mau.myhunterxh.no_type"), true);
            return;
        }
        if (cap.getHatsuCooldown(MAU_COOLDOWN_KEY) > 0) return;

        // Resuelve la Mau equipada. La Mau por defecto de tu tipo siempre es válida; cualquier
        // otra debe estar desbloqueada. Si el valor equipado no vale, cae a la de tu tipo.
        String defaultId = MauRegistry.defaultIdFor(type);
        String equippedId = cap.getEquippedMau();
        boolean valid = equippedId != null && !equippedId.isEmpty() && MauRegistry.exists(equippedId)
                && (equippedId.equals(defaultId) || cap.getUnlockedMaus().contains(equippedId));
        if (!valid) equippedId = defaultId;

        MauTechnique mau = MauRegistry.byId(equippedId);
        if (mau == null) mau = MauRegistry.forType(type);
        if (mau == null) return;

        // Balance por rareza: cuanto más potente (rara/épica) la Mau, MÁS coste y MÁS cooldown. El
        // base (común) es barato y de cooldown corto: útil, pero SIN sustituir a los Hatsus (que
        // siguen siendo más efectivos, con más alcance/daño, por su mayor coste de aura).
        float cost = cost(equippedId);
        if (cap.getCurrentAura() < cost) {
            player.displayClientMessage(Component.translatable("mau.myhunterxh.no_aura"), true);
            return;
        }

        if (!mau.execute(player, cap)) return;
        com.myhunterxh.hatsu.CastAnim.release(player, com.myhunterxh.hatsu.CastFocus.ofMau(equippedId, type));

        cap.consumeAura(cost, false);
        int cd = cooldown(equippedId);
        cap.setHatsuCooldown(MAU_COOLDOWN_KEY, cd);
        cap.incrementAbilityUsage("mau");
        NenCapabilityProvider.sync(player);
    }

    @Override
    public Type<ActivateMauPacket> type() {
        return TYPE;
    }
}
