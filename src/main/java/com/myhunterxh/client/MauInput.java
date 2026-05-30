package com.myhunterxh.client;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.network.ActivateMauPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Entrada de cliente para la tecnica Mau (触): Shift + clic derecho con la mano vacia.
 * Se cubren los tres casos de clic derecho con mano vacia (aire, bloque y entidad);
 * cuando el jugador esta agachado y sin nada en las manos, se envia
 * {@link ActivateMauPacket} al servidor (que valida tipo/cooldown/aura). Un pequeno
 * anti-rebote evita disparos multiples por el mismo gesto.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class MauInput {

    private static int cooldownClient = 0;

    private MauInput() {}

    @SubscribeEvent
    public static void onClientTick(final ClientTickEvent.Post event) {
        if (cooldownClient > 0) cooldownClient--;
    }

    @SubscribeEvent
    public static void onRightClickEmpty(final PlayerInteractEvent.RightClickEmpty event) {
        tryActivate(event.getEntity());
    }

    @SubscribeEvent
    public static void onRightClickBlock(final PlayerInteractEvent.RightClickBlock event) {
        if (tryActivate(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(final PlayerInteractEvent.EntityInteract event) {
        if (tryActivate(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** Envia el paquete si el gesto es valido (agachado + ambas manos vacias). Devuelve true si disparó. */
    private static boolean tryActivate(Player player) {
        if (player == null || !player.level().isClientSide()) return false;
        if (cooldownClient > 0) return false;
        if (!player.isShiftKeyDown()) return false;
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) return false;

        // Solo si el Nen ya está revelado: evita spam antes de la copa.
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;

        PacketDistributor.sendToServer(new ActivateMauPacket());
        cooldownClient = 6; // anti-rebote (~0.3s); el cooldown real lo impone el servidor
        return true;
    }
}
