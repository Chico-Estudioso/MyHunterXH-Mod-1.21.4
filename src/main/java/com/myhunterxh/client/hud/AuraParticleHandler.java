package com.myhunterxh.client.hud;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.particle.AuraParticleOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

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

        // El jugador siempre ve su propia aura; para percibir la de otros hace falta Gyo (nivel 15+).
        boolean isSelf = entity == mc.player;
        if (!isSelf) {
            INenCapability viewer = mc.player.getData(ModCapabilities.NEN);
            if (viewer == null || !viewer.isNenUnlocked() || viewer.getHunterLevel() < GYO_LEVEL) {
                return;
            }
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

        // Aura Ki ascendente del color del tipo (estilo Ki de Dragon Ball).
        AuraParticleOptions aura = new AuraParticleOptions(type.getColor());

        var random = entity.getRandom();
        for (int i = 0; i < count; i++) {
            // Las llamas nacen cerca del contorno del cuerpo y suben.
            double ox = (random.nextDouble() - 0.5) * entity.getBbWidth() * 1.2;
            double oy = random.nextDouble() * entity.getBbHeight() * 0.9;
            double oz = (random.nextDouble() - 0.5) * entity.getBbWidth() * 1.2;
            Vec3 pos = entity.position().add(ox, oy, oz);
            mc.level.addParticle(aura, pos.x, pos.y, pos.z, 0.0, 0.0, 0.0);
        }
    }

    /**
     * Resaltado sutil de percepcion de En: una particula tenue del color del tipo
     * alrededor del contorno de una entidad con aura activa (no Zetsu). Lo invoca solo
     * el cliente del jugador que tiene En activo.
     */
    public static void emitEnHighlight(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        INenCapability cap = entity.getData(ModCapabilities.NEN);
        if (cap == null || !cap.isNenUnlocked()) return;
        if (!cap.isNenActivated() || cap.getActiveTechnique() == NenTechnique.ZETSU) return;

        DustParticleOptions dust = new DustParticleOptions(cap.getNenType().getColor(), 0.8F);
        var random = entity.getRandom();
        double angle = random.nextDouble() * Math.PI * 2.0;
        double r = entity.getBbWidth() * 0.8;
        double ox = Math.cos(angle) * r;
        double oz = Math.sin(angle) * r;
        double oy = entity.getBbHeight() * (0.3 + random.nextDouble() * 0.7);
        mc.level.addParticle(dust, entity.getX() + ox, entity.getY() + oy, entity.getZ() + oz, 0.0, 0.01, 0.0);
    }

    /**
     * Revelado de Gyo: muestra el color del tipo de cualquier entidad con Nen, incluso
     * si esta en Zetsu o con el aura apagada (revela auras ocultas). Solo lo invoca el
     * cliente del jugador con Gyo activo.
     */
    public static void emitGyoReveal(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        INenCapability cap = entity.getData(ModCapabilities.NEN);
        if (cap == null || !cap.isNenUnlocked()) return;

        DustParticleOptions dust = new DustParticleOptions(cap.getNenType().getColor(), 1.0F);
        var random = entity.getRandom();
        for (int i = 0; i < 2; i++) {
            double ox = (random.nextDouble() - 0.5) * entity.getBbWidth() * 1.4;
            double oy = random.nextDouble() * entity.getBbHeight();
            double oz = (random.nextDouble() - 0.5) * entity.getBbWidth() * 1.4;
            mc.level.addParticle(dust, entity.getX() + ox, entity.getY() + oy, entity.getZ() + oz, 0.0, 0.01, 0.0);
        }
    }
}
