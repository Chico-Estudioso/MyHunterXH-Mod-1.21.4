package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Aplicaciones de Shu (周) para el <b>hacha</b> basadas en combate/uso:
 * <ul>
 *   <li><b>Línea de Corte</b> — en un golpe crítico, traza una línea de corte en el suelo hacia donde
 *       miras: todo lo que esté en esa zona recibe daño.</li>
 *   <li><b>Despellejar</b> — clic derecho (sin agacharse) con el hacha impregnada: mecánica nueva,
 *       de momento un <i>placeholder</i>.</li>
 * </ul>
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ShuAxe {

    /** Alcance de la línea de corte (bloques hacia delante). */
    private static final double LINE_LENGTH = 4.0;

    private ShuAxe() {}

    @SubscribeEvent
    public static void onCrit(final CriticalHitEvent event) {
        if (!event.isVanillaCritical()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ItemStack held = player.getMainHandItem();
        if (ShuEffects.active(player, held) != ShuApp.CUT_LINE) return;
        com.myhunterxh.shu.ShuMastery.record(player, com.myhunterxh.shu.ShuCategory.AXE);

        ServerLevel level = player.serverLevel();
        Entity primary = event.getTarget();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 dir = new Vec3(look.x, 0, look.z);
        if (dir.lengthSqr() < 1.0e-4) return;
        dir = dir.normalize();

        Vec3 origin = player.position();
        float damage = (float) player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.5F;
        DamageSource src = player.damageSources().playerAttack(player);

        // Partículas de barrido a lo largo de la línea, a ras de suelo.
        for (double d = 0.5; d <= LINE_LENGTH; d += 0.5) {
            Vec3 p = origin.add(dir.scale(d));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, origin.y + 0.1, p.z, 1, 0.1, 0.05, 0.1, 0.0);
            level.sendParticles(ParticleTypes.CRIT, p.x, origin.y + 0.3, p.z, 4, 0.2, 0.1, 0.2, 0.02);
        }

        // Daño a todo lo que esté en la franja delantera (salvo tú y el objetivo directo del golpe).
        Vec3 center = origin.add(dir.scale(LINE_LENGTH * 0.5));
        AABB box = new AABB(center, center).inflate(LINE_LENGTH * 0.5, 1.0, LINE_LENGTH * 0.5);
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != player && e != primary)) {
            // Restringe a la franja frontal: proyección positiva y poca desviación lateral.
            Vec3 rel = t.position().subtract(origin);
            double forward = rel.dot(dir);
            if (forward <= 0 || forward > LINE_LENGTH) continue;
            double lateral = rel.subtract(dir.scale(forward)).horizontalDistance();
            if (lateral > 1.5) continue;
            t.hurtServer(level, src, damage);
        }
    }

    @SubscribeEvent
    public static void onSkin(final PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getEntity().isShiftKeyDown()) return; // Shift+clic derecho es impregnar (Shu)
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ItemStack held = event.getItemStack();
        if (ShuEffects.active(player, held) != ShuApp.SKINNING) return;

        // Placeholder: la mecánica de despellejar se implementará más adelante.
        com.myhunterxh.shu.ShuMastery.record(player, com.myhunterxh.shu.ShuCategory.AXE);
        player.displayClientMessage(Component.translatable("shu.myhunterxh.skinning_soon"), true);
    }
}
