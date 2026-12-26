package com.myhunterxh.hatsu;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hatsu.custom.CustomHatsuTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.in.InHandler;
import com.myhunterxh.nen.in.Unseen;
import com.myhunterxh.network.CastPosePacket;
import com.myhunterxh.network.CastPosePacket.Phase;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Avisa a quien pueda ver a un jugador de que está juntando, sosteniendo o soltando energía, y lleva la cuenta de
 * desde cuándo carga: la carga vale lo que diga este reloj, no lo que diga el cliente.
 */
public final class CastAnim {

    private record Charge(String techniqueId, long since) {}

    private static final Map<UUID, Charge> CHARGING = new HashMap<>();
    /** Margen por el retraso de la red. */
    private static final int LAG_TICKS = 6;

    private CastAnim() {}

    // ── Carga ─────────────────────────────────────────────────────────────────

    public static void beginCharge(ServerPlayer player, HatsuTechnique tech) {
        CHARGING.put(player.getUUID(), new Charge(tech.id(), player.serverLevel().getGameTime()));
        send(player, Phase.CHARGE, tech, tech.maxChargeTicks());
    }

    /** Los ticks de carga que de verdad han pasado, como mucho {@code claimed}. Termina la carga. */
    public static int endCharge(ServerPlayer player, String techniqueId, int claimed) {
        Charge c = CHARGING.remove(player.getUUID());
        if (c == null || !c.techniqueId.equals(techniqueId)) return 0;
        long real = player.serverLevel().getGameTime() - c.since + LAG_TICKS;
        return (int) Math.max(0, Math.min(claimed, real));
    }

    /** La técnica que está cargando, o vacío. */
    public static String charging(ServerPlayer player) {
        Charge c = CHARGING.get(player.getUUID());
        return c == null ? "" : c.techniqueId;
    }

    /** Ticks que lleva cargando, o 0. */
    public static int chargedFor(ServerPlayer player) {
        Charge c = CHARGING.get(player.getUUID());
        return c == null ? 0 : (int) (player.serverLevel().getGameTime() - c.since);
    }

    /** Deja la carga sin lanzar nada. */
    public static void cancelCharge(ServerPlayer player) {
        if (CHARGING.remove(player.getUUID()) != null) stop(player);
    }

    public static void forget(ServerPlayer player) { CHARGING.remove(player.getUUID()); }

    // ── Avisos ────────────────────────────────────────────────────────────────

    public static void cast(ServerPlayer player, HatsuTechnique tech, int ticks) {
        send(player, Phase.CHARGE, tech, ticks);
    }

    public static void channel(ServerPlayer player, HatsuTechnique tech) {
        send(player, Phase.CHANNEL, tech, 20);
        voice(player, tech);
    }

    public static void release(ServerPlayer player, HatsuTechnique tech) {
        send(player, Phase.RELEASE, tech, 0);
    }

    /** La voz de su tipo, cuando la técnica ha salido de verdad: al aire se ve el gesto, pero no suena. */
    public static void voice(ServerPlayer player, HatsuTechnique tech) {
        float pitch = 0.95F + player.getRandom().nextFloat() * 0.1F;
        // Escondido con In solo lo oye quien lo lanza.
        if (Unseen.owner() == player) player.playNotifySound(ModSounds.cast(tech.type()), SoundSource.PLAYERS, 0.4F, pitch * 0.9F);
        else player.level().playSound(null, player.blockPosition(), ModSounds.cast(tech.type()), SoundSource.PLAYERS, 0.7F, pitch);
    }

    /** Suelta energía sin que haya un Hatsu detrás (Mau, Ren). */
    public static void release(ServerPlayer player, CastFocus focus) {
        NenType type = NenCapabilityProvider.get(player).getNenType();
        send(player, new CastPosePacket(player.getId(), Phase.RELEASE, focus, type, type.getColor(), 0));
    }

    /** Ko: la energía se queda en el puño hasta {@code armed = false}. */
    public static void arm(ServerPlayer player, boolean armed) {
        NenType type = NenCapabilityProvider.get(player).getNenType();
        send(player, new CastPosePacket(player.getId(), armed ? Phase.ARM : Phase.DISARM, CastFocus.FIST, type,
                type.getColor(), 0));
    }

    public static void stop(ServerPlayer player) {
        send(player, new CastPosePacket(player.getId(), Phase.STOP, CastFocus.BODY, NenType.UNKNOWN, 0, 0));
    }

    private static void send(ServerPlayer player, Phase phase, HatsuTechnique tech, int ticks) {
        // El color es el del aura de quien la lanza; un Hatsu propio lleva el que eligió su autor.
        NenType type = NenCapabilityProvider.get(player).getNenType();
        int color = tech instanceof CustomHatsuTechnique custom ? custom.data().accentColor() : type.getColor();
        send(player, new CastPosePacket(player.getId(), phase, CastFocus.of(tech), type, color, ticks));
    }

    private static void send(ServerPlayer player, CastPosePacket packet) {
        if (!NenConfig.COMMON.castAnimations.get()) return;
        // La energía de las manos tampoco se ve, ni mientras se junta: a los demás no se les cuenta.
        boolean hidden = Unseen.owner() == player || InHandler.isReady(NenCapabilityProvider.get(player)) && packet.phase() != Phase.STOP;
        if (hidden) PacketDistributor.sendToPlayer(player, packet);
        else PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, packet);
    }
}
