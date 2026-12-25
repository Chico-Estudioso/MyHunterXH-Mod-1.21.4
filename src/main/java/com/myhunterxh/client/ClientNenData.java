package com.myhunterxh.client;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.SyncNenDataPacket;
import com.myhunterxh.nen.innate.Innate;
import com.myhunterxh.prestige.Keepsake;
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

    /** Lo que se ve de otro jugador: si lleva el aura encendida, en qué postura, de qué color y con qué título. */
    public static void applyLook(com.myhunterxh.network.AuraLookPacket look) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(look.entityId()) instanceof net.minecraft.world.entity.player.Player other) || other == mc.player) return;
        INenCapability cap = other.getData(ModCapabilities.NEN);
        cap.setNenUnlocked(look.on());
        cap.setNenActivated(look.on());
        cap.setNenType(com.myhunterxh.nen.NenType.byName(look.nenType()));
        cap.setActiveTechnique(com.myhunterxh.nen.NenTechnique.byName(look.technique()));
        cap.nameless().setTint(look.tint());
        cap.nameless().setTitle(look.title());
        cap.prestige().show(Keepsake.Slot.REST, Keepsake.byId(look.rest()));
        cap.prestige().show(Keepsake.Slot.TRAIL, Keepsake.byId(look.trail()));
        cap.setHatsuCooldown(Innate.EYES, look.litEyes() ? Integer.MAX_VALUE : 0);
        other.refreshDisplayName();
    }

    /** El cuaderno de caza del jugador local. */
    public static void applyHunt(net.minecraft.nbt.CompoundTag data) {
        INenCapability cap = localPlayer();
        if (cap != null) cap.hunt().load(data);
    }

    /** El Equipo del Cazador del jugador local. */
    public static void applyPrestige(net.minecraft.nbt.CompoundTag data) {
        INenCapability cap = localPlayer();
        if (cap != null) cap.prestige().load(data, Minecraft.getInstance().player.registryAccess());
    }

    /** Lo que lleva hecho de la expedición el jugador local. */
    public static void applyExpedition(net.minecraft.nbt.CompoundTag data) {
        INenCapability cap = localPlayer();
        if (cap != null) cap.expedition().load(data);
    }

    /** Lo que el servidor cuenta aparte del Sin Nombre: la grieta más cercana y cómo va la Fila. */
    private static net.minecraft.nbt.CompoundTag nameless = new net.minecraft.nbt.CompoundTag();

    public static void applyNameless(net.minecraft.nbt.CompoundTag data) {
        INenCapability cap = localPlayer();
        if (cap != null) cap.nameless().load(data);
        nameless = data;
    }

    public static net.minecraft.nbt.CompoundTag nameless() { return nameless; }

    @Nullable
    private static com.myhunterxh.network.PressurePacket pressure;
    private static long pressureUntil;

    public static void applyPressure(com.myhunterxh.network.PressurePacket now) {
        pressure = now;
        pressureUntil = net.minecraft.Util.getMillis() + 1500; // el servidor lo repite dos veces por segundo
    }

    /** La presión del distrito en el que está, o null si no está en ninguno. */
    @Nullable
    public static com.myhunterxh.network.PressurePacket pressure() { return net.minecraft.Util.getMillis() > pressureUntil ? null : pressure; }

    /** Capability de Nen del jugador local, o null si aun no hay mundo/jugador. */
    @Nullable
    public static INenCapability localPlayer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        return mc.player.getData(ModCapabilities.NEN);
    }

    // --- Fichas de rivales (Tarjeta y Gyo) ---
    private static java.util.List<com.myhunterxh.nen.RivalSheet> rivals = java.util.List.of();
    @Nullable
    private static com.myhunterxh.nen.RivalSheet reading;
    private static int readingEntity = -1;
    private static long readingUntil;

    public static void applyRivals(com.myhunterxh.network.RivalSheetsPacket payload) {
        if (payload.entityId() == com.myhunterxh.network.RivalSheetsPacket.BOOK) {
            rivals = payload.sheets();
        } else if (!payload.sheets().isEmpty() && Minecraft.getInstance().level != null) {
            reading = payload.sheets().get(0);
            readingEntity = payload.entityId();
            readingUntil = Minecraft.getInstance().level.getGameTime() + 25; // el servidor refresca cada 10
        }
    }

    public static java.util.List<com.myhunterxh.nen.RivalSheet> rivals() { return rivals; }

    /** Rival que Gyo está leyendo ahora mismo, o null. */
    @Nullable
    public static com.myhunterxh.nen.RivalSheet reading() {
        Minecraft mc = Minecraft.getInstance();
        if (reading == null || mc.level == null || mc.level.getGameTime() > readingUntil) return null;
        return mc.level.getEntity(readingEntity) == null ? null : reading;
    }

    // --- Ojo rastreador ---
    @Nullable
    private static com.myhunterxh.network.TrackerPacket tracked;
    private static long trackedUntil;

    public static void track(com.myhunterxh.network.TrackerPacket seen) {
        tracked = seen;
        trackedUntil = net.minecraft.Util.getMillis() + 2000; // el servidor lo repite dos veces por segundo
    }

    /** Lo último que ha visto el Ojo rastreador, o null. */
    @Nullable
    public static com.myhunterxh.network.TrackerPacket tracked() { return net.minecraft.Util.getMillis() > trackedUntil ? null : tracked; }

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
