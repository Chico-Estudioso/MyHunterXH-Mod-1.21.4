package com.myhunterxh.nen.capability;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.network.SyncNenDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;

/**
 * Acceso centralizado a la capability de Nen de cualquier entidad y utilidades de
 * sincronizacion cliente-servidor. Toda mutacion del estado de Nen del servidor
 * deberia ir seguida de una llamada a {@link #sync} para mantener el cliente al dia.
 */
public final class NenCapabilityProvider {

    private NenCapabilityProvider() {}

    /** Devuelve (creando si hace falta) la capability de Nen de la entidad. Nunca null. */
    public static INenCapability get(LivingEntity entity) {
        return entity.getData(ModCapabilities.NEN);
    }

    @Nullable
    public static INenCapability getOrNull(@Nullable LivingEntity entity) {
        if (entity == null) return null;
        return entity.hasData(ModCapabilities.NEN) ? entity.getData(ModCapabilities.NEN) : null;
    }

    /** Marca la entidad como modificada (persistencia) tras mutar la capability. */
    public static void setDirty(LivingEntity entity, INenCapability cap) {
        if (cap instanceof NenCapability nc) {
            entity.setData(ModCapabilities.NEN, nc);
        }
    }

    /** Envia el estado de Nen del jugador a su propio cliente. */
    public static void sync(ServerPlayer player) {
        INenCapability cap = get(player);
        PacketDistributor.sendToPlayer(player, SyncNenDataPacket.of(player.getId(), cap));
        PacketDistributor.sendToPlayer(player, com.myhunterxh.network.SyncCustomHatsusPacket.of(cap));
        com.myhunterxh.advancement.ModAdvancements.evaluate(player, cap);
    }

    /** Sincroniza el estado de una entidad a todos los clientes que la siguen. */
    public static void syncToTracking(LivingEntity entity) {
        if (entity.level().isClientSide()) return;
        INenCapability cap = get(entity);
        PacketDistributor.sendToPlayersTrackingEntity(entity, SyncNenDataPacket.of(entity.getId(), cap));
    }
}
