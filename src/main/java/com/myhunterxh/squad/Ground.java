package com.myhunterxh.squad;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Un sitio grande con alguien dentro: gente ({@link Garrison}) o bestias ({@link Herd}). Lo lleva {@link Grounds}. */
public interface Ground {

    /** Cómo es y dónde está cada cosa. */
    Layout layout();

    /** ¿Ya no queda nadie que lo guarde? */
    boolean isWon();

    /** False cuando ya no hay nadie cerca y se puede olvidar. */
    boolean tick();

    /** Alguien va a abrir o a romper algo ahí. True si no le dejan. */
    boolean opens(ServerPlayer p, BlockPos pos);

    /** Se recoge a quien haya, sin tocar el edificio. */
    void clean();
}
