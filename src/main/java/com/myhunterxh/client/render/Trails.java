package com.myhunterxh.client.render;

import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.particle.GlowParticleOptions;
import com.myhunterxh.prestige.Keepsake;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

/** La estela del espejo: lo que deja detrás quien corre. Escondido, no deja nada. */
public final class Trails {

    private Trails() {}

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.isPaused()) return;
        for (AbstractClientPlayer p : mc.level.players()) {
            if (!p.isSprinting() || p.isInvisible() || p.isSpectator() || p.isSwimming()) continue;
            INenCapability cap = NenCapabilityProvider.get(p);
            Keepsake trail = cap.prestige().worn(Keepsake.Slot.TRAIL);
            if (trail == null || cap.getActiveTechnique() == NenTechnique.ZETSU) continue;
            leave(mc, p, trail, cap.auraColor());
        }
    }

    /** Lo que suelta en un tick. */
    public static void leave(Minecraft mc, AbstractClientPlayer p, Keepsake trail, int color) {
        RandomSource rnd = p.getRandom();
        double back = p.yBodyRot * Math.PI / 180.0, x = p.getX() + Math.sin(back) * 0.35, z = p.getZ() - Math.cos(back) * 0.35;
        if (trail == Keepsake.RELAMPAGO) {
            // Un quiebro de luz de la cintura al suelo, y las chispas.
            double dx = 0, dz = 0;
            for (int i = 0; i < 4; i++) {
                mc.level.addParticle(new GlowParticleOptions(color, 0.16F), x + dx, p.getY() + 0.9 - i * 0.25, z + dz, 0, 0, 0);
                dx += (rnd.nextDouble() - 0.5) * 0.35;
                dz += (rnd.nextDouble() - 0.5) * 0.35;
            }
            mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + dx, p.getY() + 0.1, z + dz, dx, 0.05, dz);
        } else {
            for (int i = 0; i < 2; i++) {
                mc.level.addParticle(new GlowParticleOptions(color, 0.14F + rnd.nextFloat() * 0.14F), x + (rnd.nextDouble() - 0.5) * 0.4,
                        p.getY() + 0.05 + rnd.nextDouble() * 0.5, z + (rnd.nextDouble() - 0.5) * 0.4, 0, 0.03 + rnd.nextDouble() * 0.03, 0);
            }
        }
    }
}
