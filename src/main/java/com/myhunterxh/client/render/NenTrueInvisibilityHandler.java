package com.myhunterxh.client.render;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModEffects;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * Invisibilidad verdadera: cuando un jugador tiene el efecto {@link ModEffects#TRUE_INVISIBILITY},
 * se cancela por completo su render en tercera persona (para el resto de observadores y para uno
 * mismo en tercera persona). La invisibilidad vanilla solo oculta el cuerpo; al cancelar el render
 * del jugador se ocultan también <b>armadura y objetos equipados</b>, logrando el ocultamiento total.
 *
 * <p>La mano en primera persona se dibuja con otro evento distinto, así que el propio jugador sigue
 * viendo su mano/arma con normalidad.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class NenTrueInvisibilityHandler {

    private NenTrueInvisibilityHandler() {}

    @SubscribeEvent
    public static void onRenderPlayerPre(final RenderPlayerEvent.Pre event) {
        if (event.getEntity().hasEffect(ModEffects.TRUE_INVISIBILITY)) {
            event.setCanceled(true);
        }
    }
}
