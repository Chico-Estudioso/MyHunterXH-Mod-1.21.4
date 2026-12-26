package com.myhunterxh.client;

import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.nen.in.Unseen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Lo que este jugador ve de lo que se esconde con In: a quiénes no engaña el suyo y de dónde le ha venido la última punzada. */
public final class InSight {

    /** Ticks que se queda el ojo en el borde. */
    public static final int SHOWN = 44;

    private static final Set<Integer> WATCHERS = new HashSet<>();
    private static double fromX, fromZ;
    private static long felt = Long.MIN_VALUE;

    private InSight() {}

    public static void watchers(List<Integer> ids) {
        WATCHERS.clear();
        WATCHERS.addAll(ids);
    }

    public static Set<Integer> watchers() { return WATCHERS; }

    public static void prick(double x, double z) {
        fromX = x;
        fromZ = z;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) felt = mc.level.getGameTime();
    }

    /** Ticks desde la última punzada, o -1 si ya no se enseña. */
    public static float since(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || felt == Long.MIN_VALUE) return -1;
        float age = mc.level.getGameTime() - felt + partial;
        return age < 0 || age > SHOWN ? -1 : age;
    }

    /** Hacia qué lado mira quien la ha provocado, respecto a donde mira el jugador, en radianes. */
    public static float bearing() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        double yaw = Math.toDegrees(Math.atan2(-(fromX - mc.player.getX()), fromZ - mc.player.getZ()));
        return (float) Math.toRadians(Mth.wrapDegrees(yaw - mc.player.getYRot()));
    }

    /** ¿Ve ahora mismo lo que esconden los demás? */
    public static boolean looks() { return Unseen.looks(Minecraft.getInstance().player); }

    /** ¿Ve lo que esconde este? Lo suyo lo ve siempre. */
    public static boolean sees(@Nullable Entity owner) { return owner == Minecraft.getInstance().player || looks(); }

    /** Lo que no se ve, de muy cerca, hace temblar un poco el aire. */
    public static void tremor(NenProjectile ball) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || sees(ball.getOwner()) || ball.distanceToSqr(mc.player) > 16) return;
        ball.level().addParticle(ParticleTypes.WHITE_ASH, ball.getX(), ball.getY(), ball.getZ(), 0, 0, 0);
    }
}
