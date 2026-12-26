package com.myhunterxh.client;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.QuickUse;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.ActivateMauPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * La Mau (触): agachado y clic derecho con las manos vacías. Si va a salir, el clic es suyo y no llega a nadie más: ni al cofre de
 * delante ni a otro mod. Si no va a salir (apagada, recargando), el clic pasa como si no estuviera.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class MauInput {

    /** Ha salido con este clic: hasta que suelte el botón, no hace nada más. */
    private static boolean held;
    private static long ticks;
    /** La recarga que dijo el servidor por última vez, y cuándo se cumple contando desde entonces: solo la manda cada segundo. */
    private static int told;
    private static long readyAt;

    private MauInput() {}

    @SubscribeEvent
    public static void onClientTick(final ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused()) return;
        ticks++;
        if (!mc.options.keyUse.isDown()) held = false;
        int left = ClientNenData.localPlayer() == null ? 0 : ClientNenData.localPlayer().getHatsuCooldown(ActivateMauPacket.MAU_COOLDOWN_KEY);
        if (left == told) return;
        told = left;
        readyAt = ticks + left;
    }

    /** Va antes que nada: lo que se corta aquí no sale hacia el servidor. */
    @SubscribeEvent
    public static void onClick(final InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.isCanceled() || !fires(Minecraft.getInstance())) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    private static boolean fires(Minecraft mc) {
        if (held) return true;
        LocalPlayer p = mc.player;
        INenCapability cap = ClientNenData.localPlayer();
        if (p == null || cap == null || !p.isShiftKeyDown() || !p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty()) return false;
        if (!cap.isNenUnlocked() || QuickUse.MAU.isOff(cap)) return false;
        boolean air = mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS;
        boolean ready = cap.getNenType() != NenType.UNKNOWN && ticks >= readyAt;
        // Al aire no se le quita el clic a nadie: que conteste el servidor, que es quien lleva la cuenta.
        if (ready || air) PacketDistributor.sendToServer(new ActivateMauPacket());
        held = ready;
        return ready;
    }
}
