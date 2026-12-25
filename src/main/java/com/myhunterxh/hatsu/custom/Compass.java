package com.myhunterxh.hatsu.custom;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.mau.MauEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * El compás que enseña Nana: un Hatsu que lo jura solo sale con toda su fuerza si se lanza justo al acabar de recargarse, cuando suena la
 * campanilla. El primero de una pelea va siempre a destiempo.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Compass {

    /** Ticks que hay para entrar, sin contar lo que tarde en prepararse, y con qué parte de la fuerza sale fuera de tiempo. */
    public static final int WINDOW = 40;
    public static final float LATE = 0.5F;

    /** Hasta qué tick va a tiempo cada técnica de cada jugador. */
    private static final Map<UUID, Map<String, Integer>> BEATS = new HashMap<>();

    private Compass() {}

    /** Lanza una que lo ha jurado, que tarda {@code windUp} en prepararse: con cuánta fuerza sale. */
    static float strike(ServerPlayer p, String id, int windUp) {
        Integer until = BEATS.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).remove(id);
        boolean onTime = until != null && until >= p.server.getTickCount();
        p.displayClientMessage(Component.translatable("hatsu.myhunterxh.custom.compass." + (onTime ? "right" : "late")).withColor(onTime ? 0xB9F28A : 0xFFB07A), true);
        listen(p, id, windUp);
        return onTime ? 1 : LATE;
    }

    /** Avisa en cuanto se recargue. */
    private static void listen(ServerPlayer p, String id, int windUp) {
        int[] ticks = {0};
        MauEffects.add(() -> {
            if (p.isRemoved() || !p.isAlive()) return false;
            INenCapability cap = NenCapabilityProvider.get(p);
            // La recarga se pone después de lanzarla: los primeros ticks aún no está.
            if (ticks[0]++ < 2 || cap.getHatsuCooldown(id) > 0) return true;
            BEATS.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put(id, p.server.getTickCount() + WINDOW + windUp);
            p.playNotifySound(ModSounds.vanilla("block.note_block.bell"), SoundSource.PLAYERS, 0.9F, 1.5F);
            return false;
        });
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) { BEATS.clear(); }
}
