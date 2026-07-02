package com.myhunterxh.shu;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Registro transitorio de las <b>tumbas</b> del Sepulturero (app de Shu de la pala). Cada jugador
 * puede tener <b>una</b> tumba activa a la vez; caduca sola (~10 s, lo que dura el Shu). Se guarda en
 * memoria del servidor: es efímero por diseño, no se persiste.
 */
public final class GraveManager {

    /** Una tumba: esquina inferior noroeste de la zona 2×2 y tick de caducidad. */
    public record Grave(BlockPos center, long expiry) {}

    private static final Map<UUID, Grave> GRAVES = new HashMap<>();

    private GraveManager() {}

    public static void place(UUID owner, BlockPos center, long expiry) {
        GRAVES.put(owner, new Grave(center, expiry));
    }

    public static Grave get(UUID owner) { return GRAVES.get(owner); }

    public static void remove(UUID owner) { GRAVES.remove(owner); }

    /** Zona 2×2 en horizontal y 3 de alto desde el centro. */
    public static boolean inZone(Grave g, BlockPos p) {
        BlockPos c = g.center();
        return p.getX() >= c.getX() && p.getX() <= c.getX() + 1
                && p.getZ() >= c.getZ() && p.getZ() <= c.getZ() + 1
                && p.getY() >= c.getY() && p.getY() <= c.getY() + 2;
    }

    /** Caja de la zona para buscar entidades dentro. */
    public static AABB box(Grave g) {
        BlockPos c = g.center();
        return new AABB(c.getX(), c.getY(), c.getZ(), c.getX() + 2, c.getY() + 3, c.getZ() + 2);
    }
}
