package com.myhunterxh.client.render;

import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.Innate;
import com.myhunterxh.nen.innate.InnateAbility;
import com.myhunterxh.particle.GlowParticleOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;

/** Ojos encendidos: dos brasas en la cara, que dejan rastro al mover la cabeza. */
public final class LitEyes {

    private LitEyes() {}

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.isPaused()) return;
        for (AbstractClientPlayer p : mc.level.players()) {
            if (NenCapabilityProvider.get(p).getHatsuCooldown(Innate.EYES) <= 0 || p.isInvisible() || p.isSpectator()) continue;
            // A quien los lleva, en primera persona, le taparían la vista.
            if (p == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) continue;
            Vec3 look = Vec3.directionFromRotation(p.getXRot(), p.getYHeadRot());
            Vec3 side = Vec3.directionFromRotation(0, p.getYHeadRot() + 90).scale(0.12), face = p.getEyePosition().add(look.scale(0.27));
            for (int s = -1; s <= 1; s += 2) {
                Vec3 at = face.add(side.scale(s));
                mc.level.addParticle(new GlowParticleOptions(InnateAbility.OJOS.color() & 0xFFFFFF, 0.09F), at.x, at.y, at.z, 0, 0, 0);
            }
        }
    }
}
