package com.myhunterxh.story.underworld;

import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.story.StoryEncounter;
import com.myhunterxh.story.StoryPlaces;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

import java.util.List;

/** Capítulo 3: un hombre vaciado de aura y el primer Forzado, con dos rasos que venían a recogerlo. */
final class EmptyBodyEncounter extends StoryEncounter {

    private static final double ROOM = 4.5;
    private boolean fighting;

    EmptyBodyEncounter(ServerPlayer p, BlockPos center) {
        super(p, center, "El cuerpo vacío", BossEvent.BossBarColor.PURPLE);
    }

    @Override
    protected void begin(ServerPlayer p) {
        var dante = ally(p, ModWorldNpcs.ALDEANO_CAZADOR.get(), StoryPlaces.around(center, 0, ROOM), "Dante");
        if (dante != null) freeze(dante, true);
        WorldNpcEntity forzado = foe(p, ModWorldNpcs.FORZADO.get(), StoryPlaces.around(center, 180, ROOM), "§5Forzado");
        if (forzado != null) freeze(forzado, true);

        scene(p, Retold.of(p, "cuerpo", List.of(
                Voices.scene("Un hombre contra la pared, vivo, con la mirada perdida."),
                Voices.corredor("Ese es Dante. Levantaba coches con una mano. Míralo ahora: no le queda aura ni para tener frío."),
                Voices.corredor("No le han robado. Lo han §ovaciado§f."),
                Voices.scene("Algo se mueve al fondo. Alguien tiembla, envuelto en un aura que se le escapa por todas partes."),
                Voices.forzado("Me dijeron... que no dolería..."))), () -> {
            if (forzado != null) freeze(forzado, false);
            ring(p, ModWorldNpcs.CARMESI_PURPURA.get(), center, ROOM, 60, 2);
            fighting = true;
        });
    }

    @Override
    protected void tick(ServerPlayer p) {
        if (fighting && foesLeft() == 0) win(p);
    }

    @Override
    protected void onWin(ServerPlayer p) {
        UnderworldStory.complete(p, UnderworldChapter.CUERPO_VACIO, Retold.of(p, "cuerpo_fin", List.of(
                Voices.corredor("Ese chico no tenía Nen ayer. Le abrieron los nodos a la fuerza y se ha quemado él solo."),
                Voices.corredor("Alguien fabrica soldados de usar y tirar. Conozco a quien sabe cómo. Llámame."))));
    }
}
