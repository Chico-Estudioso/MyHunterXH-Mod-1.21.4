package com.myhunterxh.client;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.SyncNenDataPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/**
 * Cache de datos de Nen en el lado cliente. Aplica los paquetes de sincronizacion
 * sobre la capability de la entidad correspondiente para que HUD y particulas
 * puedan leerla sin logica de servidor.
 */
public final class ClientNenData {

    private ClientNenData() {}

    public static void apply(SyncNenDataPacket payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(payload.entityId());
        if (entity instanceof LivingEntity living) {
            INenCapability cap = living.getData(ModCapabilities.NEN);
            payload.applyTo(cap);
        }
    }

    /** Capability de Nen del jugador local, o null si aun no hay mundo/jugador. */
    @Nullable
    public static INenCapability localPlayer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        return mc.player.getData(ModCapabilities.NEN);
    }

    // --- GPS del Teléfono de Cazador (Fase 10.4): objetivo activo de la brújula del HUD ---
    @Nullable
    private static net.minecraft.core.BlockPos gpsTarget;
    private static String gpsLabel = "";

    public static void setGpsTarget(net.minecraft.core.BlockPos pos, String label) {
        gpsTarget = pos;
        gpsLabel = label == null ? "" : label;
    }

    public static void clearGpsTarget() {
        gpsTarget = null;
        gpsLabel = "";
    }

    @Nullable
    public static net.minecraft.core.BlockPos gpsTarget() { return gpsTarget; }

    public static String gpsLabel() { return gpsLabel; }
}
