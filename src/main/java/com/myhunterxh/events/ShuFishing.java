package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Aplicaciones de Shu (周) de la <b>caña de pescar</b> (inventadas, no vanilla):
 * <ul>
 *   <li><b>Arpón de aura</b> — arrastra con fuerza hacia ti a la entidad enganchada por el flotador.</li>
 *   <li><b>Aura del tesoro</b> — a veces duplica el botín de una pesca.</li>
 *   <li><b>Imán de pesca</b> — al pescar, atrae hacia ti los objetos sueltos cercanos.</li>
 * </ul>
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ShuFishing {

    private static final double MAGNET_RADIUS = 8.0;

    private ShuFishing() {}

    // ── Arpón de aura: tira de la entidad enganchada cada tick ────────────
    @SubscribeEvent
    public static void onTick(final PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.fishing == null) return;
        if (!ShuEffects.has(player, player.getMainHandItem(), ShuApp.REEL_ENTITY)) return;

        Entity hooked = player.fishing.getHookedIn();
        if (hooked == null) return;
        Vec3 pull = player.position().subtract(hooked.position());
        double d = pull.length();
        if (d > 1.0) {
            Vec3 v = pull.scale(0.5 / d);
            hooked.setDeltaMovement(v.x, v.y + 0.1, v.z);
            hooked.hurtMarked = true;
        }
    }

    // ── Aura del tesoro / Imán de pesca: al completar una pesca ────────────
    @SubscribeEvent
    public static void onFished(final ItemFishedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        List<ShuApp> apps = ShuEffects.all(player, player.getMainHandItem());
        if (apps.isEmpty()) return;
        com.myhunterxh.shu.ShuMastery.record(player, com.myhunterxh.shu.ShuCategory.FISHING_ROD);

        if (apps.contains(ShuApp.TREASURE_AURA)) {
            RandomSource rng = player.level().getRandom();
            if (rng.nextFloat() < 0.5F) {
                List<ItemStack> extra = new ArrayList<>();
                for (ItemStack s : event.getDrops()) extra.add(s.copy());
                event.getDrops().addAll(extra);
            }
        }
        if (apps.contains(ShuApp.ITEM_MAGNET)) {
            Vec3 c = player.position();
            for (ItemEntity ie : player.level().getEntitiesOfClass(ItemEntity.class,
                    new AABB(c, c).inflate(MAGNET_RADIUS), e -> e.isAlive())) {
                Vec3 pull = c.subtract(ie.position());
                double d = pull.length();
                if (d > 0.5) {
                    ie.setDeltaMovement(pull.scale(0.35 / d));
                    ie.setPickUpDelay(0);
                }
            }
        }
    }
}
