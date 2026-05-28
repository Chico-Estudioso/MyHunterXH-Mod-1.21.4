package com.myhunterxh.client.hud;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Emite particulas de aura del color del tipo alrededor de entidades con Ten/Ren activo.
 * Solo se ven con Gyo desbloqueado (nivel 15+); en Zetsu no se muestra nada. La densidad
 * es proporcional al aura actual del objetivo.
 */
public final class AuraParticleHandler {

    private static final int GYO_LEVEL = 15;

    private AuraParticleHandler() {}

    /** Llamado en el tick de cliente para cada entidad cercana visible. */
    public static void emitFor(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        INenCapability viewer = mc.player.getData(ModCapabilities.NEN);
        if (viewer == null || !viewer.isNenUnlocked() || viewer.getHunterLevel() < GYO_LEVEL) {
            return; // sin Gyo no se percibe nada
        }

        INenCapability cap = entity.getData(ModCapabilities.NEN);
        if (cap == null || !cap.isNenUnlocked()) return;

        NenTechnique tech = cap.getActiveTechnique();
        if (tech == NenTechnique.ZETSU || !cap.isNenActivated()) return;
        if (tech != NenTechnique.TEN && tech != NenTechnique.REN) return;

        NenType type = cap.getNenType();
        float ratio = cap.getMaxAura() > 0 ? cap.getCurrentAura() / cap.getMaxAura() : 0.0F;
        int count = tech == NenTechnique.REN ? 6 : 2;
        count = Math.max(1, (int) (count * Math.max(0.2F, ratio)));

        Vector3f rgb = new Vector3f(
                ((type.getColor() >> 16) & 0xFF) / 255.0F,
                ((type.getColor() >> 8) & 0xFF) / 255.0F,
                (type.getColor() & 0xFF) / 255.0F);
        DustParticleOptions dust = new DustParticleOptions(rgb, 1.0F);

        var random = entity.getRandom();
        for (int i = 0; i < count; i++) {
            double ox = (random.nextDouble() - 0.5) * entity.getBbWidth() * 1.4;
            double oy = random.nextDouble() * entity.getBbHeight();
            double oz = (random.nextDouble() - 0.5) * entity.getBbWidth() * 1.4;
            Vec3 pos = entity.position().add(ox, oy, oz);
            mc.level.addParticle(dust, pos.x, pos.y, pos.z, 0.0, 0.02, 0.0);
        }
    }
}
