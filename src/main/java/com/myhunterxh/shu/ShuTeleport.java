package com.myhunterxh.shu;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Teletransporte de las apps de Shu (Flecha ancla, Gran viaje). <b>Nerf</b>: alcance limitado y
 * <b>coste de aura proporcional</b> a la distancia (cuanto más lejos aterrice el proyectil, más aura).
 */
public final class ShuTeleport {

    private ShuTeleport() {}

    /**
     * Teletransporta al jugador hacia {@code impact}, con tope de alcance {@code maxRange} (si el
     * impacto queda más lejos, se acorta hasta el tope) y coste de {@code auraPerBlock} por bloque de
     * distancia real recorrida. Devuelve {@code true} si se realizó (había aura suficiente).
     */
    public static boolean tryTeleport(ServerPlayer player, Vec3 impact, double maxRange, float auraPerBlock) {
        Vec3 from = player.position();
        Vec3 delta = impact.subtract(from);
        double dist = delta.length();
        if (dist < 0.1) return false;

        Vec3 dest = impact;
        if (dist > maxRange) {
            dest = from.add(delta.scale(maxRange / dist)); // acorta al tope de alcance
            dist = maxRange;
        }

        float cost = (float) (dist * auraPerBlock);
        INenCapability cap = NenCapabilityProvider.getOrNull(player);
        if (cap == null || !cap.consumeAura(cost, false)) {
            player.displayClientMessage(Component.translatable("shu.myhunterxh.teleport_no_aura"), true);
            return false;
        }

        player.teleportTo(dest.x, dest.y, dest.z);
        player.resetFallDistance();
        NenCapabilityProvider.sync(player);
        return true;
    }
}
