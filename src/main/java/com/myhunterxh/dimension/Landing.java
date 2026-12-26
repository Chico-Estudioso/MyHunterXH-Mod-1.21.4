package com.myhunterxh.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.Set;

/**
 * Llevar a alguien lejos. La 1.21.1 no espera a que llegue el terreno, como sí hacen las versiones de después: quien aparece donde todavía
 * no hay suelo se cae del mundo. Aquí se carga primero lo que va a pisar, y con eso el servidor ya no le deja bajar.
 *
 * <p>Y se sostiene un rato: Minecraft lo suelta a los cinco ticks, y si aún está generando el sitio del que se viene, el jugador puede tardar más
 * en sostenerlo por su cuenta. Mientras el terreno no llega a su pantalla, quien espera es el cliente ({@code client/GroundWait}).
 */
public final class Landing {

    /** Diez segundos. Al cerrar la partida se suelta como los demás. */
    private static final TicketType<Integer> GROUND = TicketType.create("myhunterxh_landing", Comparator.<Integer>naturalOrder(), 200);

    private Landing() {}

    public static void to(ServerPlayer p, ServerLevel level, Vec3 at, float yaw, float pitch) { to(p, level, at.x, at.y, at.z, yaw, pitch); }

    public static void to(ServerPlayer p, ServerLevel level, double x, double y, double z, float yaw, float pitch) {
        prepare(p, level, x, z);
        p.teleportTo(level, x, y, z, Set.of(), yaw, pitch);
        // Se llega quieto. La 1.21.1 conserva la velocidad y lo que se llevaba caído.
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    /** Carga el suelo de un sitio al que alguien va a llegar por su cuenta, y lo sostiene hasta que llegue. */
    public static void prepare(ServerPlayer p, ServerLevel level, double x, double z) {
        level.getChunkSource().addRegionTicket(GROUND, new ChunkPos(BlockPos.containing(x, 0, z)), 1, p.getId());
        // En un borde se pisa más de un trozo.
        double half = p.getBbWidth() / 2;
        for (int cx = Mth.floor(x - half) >> 4; cx <= Mth.floor(x + half) >> 4; cx++) {
            for (int cz = Mth.floor(z - half) >> 4; cz <= Mth.floor(z + half) >> 4; cz++) level.getChunk(cx, cz);
        }
    }
}
