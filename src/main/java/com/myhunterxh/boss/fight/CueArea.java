package com.myhunterxh.boss.fight;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Una zona del suelo que va a recibir un golpe. La misma figura se pinta en pantalla y decide si te ha dado, así que lo que
 * se ve es exactamente lo que hace daño: cuenta dónde tienes los pies.
 *
 * @param x x del centro (en LINE, del punto de partida)
 * @param y altura del suelo
 * @param z z del centro (en LINE, del punto de partida)
 * @param yaw hacia dónde mira, en grados de Minecraft (CONE y LINE)
 * @param a radio (CIRCLE, CONE), radio interior (RING), largo (LINE) o medio lado (SQUARE)
 * @param b radio exterior (RING), apertura en grados (CONE) o ancho (LINE)
 */
public record CueArea(Shape shape, double x, double y, double z, float yaw, float a, float b) {

    public enum Shape { CIRCLE, RING, CONE, LINE, SQUARE }

    /** Más arriba de esto ya no te alcanza un golpe al suelo. Saltar no basta. */
    private static final double HEIGHT = 3.0;

    public static CueArea circle(Vec3 c, double radius) {
        return new CueArea(Shape.CIRCLE, c.x, c.y, c.z, 0, (float) radius, 0);
    }

    public static CueArea ring(Vec3 c, double inner, double outer) {
        return new CueArea(Shape.RING, c.x, c.y, c.z, 0, (float) inner, (float) outer);
    }

    public static CueArea cone(Vec3 c, float yaw, double radius, double degrees) {
        return new CueArea(Shape.CONE, c.x, c.y, c.z, yaw, (float) radius, (float) degrees);
    }

    public static CueArea line(Vec3 from, float yaw, double length, double width) {
        return new CueArea(Shape.LINE, from.x, from.y, from.z, yaw, (float) length, (float) width);
    }

    public static CueArea square(Vec3 c, double half) {
        return new CueArea(Shape.SQUARE, c.x, c.y, c.z, 0, (float) half, 0);
    }

    public boolean contains(Vec3 p) {
        if (p.y < y - 1.5 || p.y > y + HEIGHT) return false;
        double dx = p.x - x, dz = p.z - z, dist = Math.sqrt(dx * dx + dz * dz);
        return switch (shape) {
            case CIRCLE -> dist <= a;
            case RING -> dist >= a && dist <= b;
            case CONE -> dist <= a && (dist < 0.6
                    || Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw)) <= b / 2);
            case LINE -> {
                double rad = Math.toRadians(yaw), sin = Math.sin(rad), cos = Math.cos(rad);
                double ahead = dz * cos - dx * sin, side = dx * cos + dz * sin;
                yield ahead >= -0.3 && ahead <= a && Math.abs(side) <= b / 2;
            }
            case SQUARE -> Math.abs(dx) <= a && Math.abs(dz) <= a;
        };
    }
}
