package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.phone.UnderworldStory;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Enganche de combate del <b>arco del Inframundo</b>: derrotar a los jefes del Corazón Carmesí hace
 * avanzar la historia (la Arteria Carmesí abre el clímax; el Corazón Escarlata cierra el arco). El
 * estado vive en {@code storyStage}, así que no hace falta contador persistente.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class UnderworldEvents {

    private UnderworldEvents() {}

    @SubscribeEvent
    public static void onDeath(final LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        var type = event.getEntity().getType();
        if (type == ModWorldNpcs.CARMESI_ARTERIA.get()) {
            UnderworldStory.onArteriaDefeated(killer);
        } else if (type == ModWorldNpcs.CARMESI_CORAZON.get()) {
            UnderworldStory.onCorazonDefeated(killer);
        }
    }
}
