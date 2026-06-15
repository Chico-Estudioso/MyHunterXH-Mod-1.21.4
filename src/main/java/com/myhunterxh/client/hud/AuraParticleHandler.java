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
        // El Ren lo emite el servidor (carga de Ki visible para todos, ver NenAuraVfx); aquí solo Ten.
        if (tech != NenTechnique.TEN) return;

        NenType type = cap.getNenType();
        float ratio = cap.getMaxAura() > 0 ? cap.getCurrentAura() / cap.getMaxAura() : 0.0F;

        // Intensidad del aura: con Ren sube la densidad y la altura del cilindro.
        boolean ren = tech == NenTechnique.REN;
        int ringPoints = ren ? 10 : 5;          // puntos alrededor del cilindro por tick
        float intensity = ren ? renIntensity(cap) : 0.5f;
        intensity *= Math.max(0.2f, ratio);     // el aura baja merma el efecto

        emitAuraColumn(mc, entity, type, ringPoints, intensity, ren);
    }

    /**
     * Zona cilindrica de particulas de aura alrededor de la entidad. El radio es el del
     * cuerpo; la altura sube con la intensidad (Ren). Las particulas nacen en el anillo y
     * ascienden, dando una columna de aura visible. Color = tipo de Nen.
     */
    private static void emitAuraColumn(Minecraft mc, LivingEntity entity, NenType type,
                                       int ringPoints, float intensity, boolean ren) {
        // Aura Ki ascendente del color del tipo (estilo Ki de Dragon Ball), dispuesta como
        // columna cilindrica alrededor del cuerpo.
        AuraParticleOptions aura = new AuraParticleOptions(type.getColor());
        var random = entity.getRandom();

        double radius = entity.getBbWidth() * 0.6 + 0.15;
        double height = entity.getBbHeight() * (0.9 + 0.6 * intensity); // mas alto con Ren
        double rise = 0.04 + 0.06 * intensity;

        for (int i = 0; i < ringPoints; i++) {
            // Distribucion en anillo con jitter, a una altura aleatoria del cilindro.
            double angle = (Math.PI * 2.0 / ringPoints) * i + random.nextDouble() * 0.4;
            double r = radius * (0.85 + random.nextDouble() * 0.3);
            double ox = Math.cos(angle) * r;
            double oz = Math.sin(angle) * r;
            double oy = random.nextDouble() * height;
            Vec3 pos = entity.position().add(ox, oy, oz);
            // Ligera componente hacia dentro + ascenso (la llama envuelve el cuerpo y sube).
            mc.level.addParticle(aura, pos.x, pos.y, pos.z, -ox * 0.02, rise, -oz * 0.02);
        }

        // Nucleo ascendente extra con Ren (columna central mas densa).
        if (ren) {
            int core = Math.max(1, (int) (3 * intensity));
            for (int i = 0; i < core; i++) {
                double ox = (random.nextDouble() - 0.5) * radius * 0.5;
                double oz = (random.nextDouble() - 0.5) * radius * 0.5;
                double oy = random.nextDouble() * height;
                Vec3 pos = entity.position().add(ox, oy, oz);
                mc.level.addParticle(aura, pos.x, pos.y, pos.z, 0.0, rise * 1.5, 0.0);
            }
        }
    }

    /**
     * Intensidad [0.4..1.0] del aura segun el nivel de Ren activo. Como el mod modela Ren
     * por ticks restantes (no por nivel discreto), se deriva del nivel de Cazador: a mayor
     * nivel, el Ren es mas intenso (cilindro mas denso y alto).
     */
    private static float renIntensity(INenCapability cap) {
        int level = cap.getHunterLevel();
        return 0.4f + Math.min(0.6f, level / 100.0f * 0.6f);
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
