package com.myhunterxh.island;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.expedition.ExpeditionAccess;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.underworld.UnderworldChapter;
import com.myhunterxh.story.underworld.UnderworldEnding;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Quién entra en Pórpora y hasta dónde puede llegar: cada zona se abre al vencer a un jefe. */
public final class IslandAccess {

    /** Último sitio permitido de cada jugador. */
    private static final Map<UUID, Vec3> LAST = new HashMap<>();

    private IslandAccess() {}

    /** Se entra al acabar el arco 2; quien ya hubiera vencido a algún jefe antes de este cambio, también. */
    public static boolean canEnter(INenCapability cap) {
        return cap.isNenUnlocked() && (UnderworldChapter.of(cap) == UnderworldChapter.FIN && UnderworldEnding.of(cap) != null
                || Bosses.ordered().stream().anyMatch(b -> cap.hasDefeatedBoss(b.id())));
    }

    public static boolean isOpen(INenCapability cap, IslandZone zone) {
        return zone.boss.isEmpty() || cap.hasDefeatedBoss(zone.boss);
    }

    /** Entrega la llave si no la lleva. */
    public static boolean giveKey(ServerPlayer p) {
        ItemStack key = new ItemStack(ModItems.PORPORA_KEY.get());
        if (p.getInventory().contains(key)) return false;
        if (!p.getInventory().add(key)) p.drop(key, false);
        return true;
    }

    /** Vigila a un jugador que está en la isla. Se llama cada medio segundo. */
    static void check(ServerPlayer p) {
        if (BossArena.isInFight(p.getUUID()) || !p.isAlive()) return;
        double x = p.getX(), z = p.getZ();
        if (p.getY() < -60) {
            goHome(p);
            LAST.remove(p.getUUID());
            return;
        }
        if (p.isCreative() || p.isSpectator()) return;
        if (!IslandShape.isNear(x, z)) { // mar adentro, o ya en el Continente
            Component no = ExpeditionAccess.refusal(p);
            if (no == null) LAST.put(p.getUUID(), p.position());
            else turnBack(p, no);
            return;
        }
        IslandZone zone = IslandShape.zoneAt(x, z);
        INenCapability cap = NenCapabilityProvider.get(p);
        // Al renacer, los jefes vuelven a estar en pie y el centro se cierra: quien aún está despertando no se mueve.
        if (isOpen(cap, zone) || zone == IslandZone.CENTRO && cap.innate().mustChoose()) {
            LAST.put(p.getUUID(), p.position());
            return;
        }
        turnBack(p, lockedMessage(zone));
    }

    /** Lo devuelve al último sitio donde podía estar, o al santuario si no se sabe cuál fue. */
    private static void turnBack(ServerPlayer p, Component why) {
        Vec3 back = LAST.get(p.getUUID());
        wall(p, back);
        p.stopRiding();
        if (back == null) {
            goHome(p);
        } else {
            p.teleportTo(p.serverLevel(), back.x, back.y, back.z, Set.<Relative>of(), p.getYRot(), p.getXRot(), true);
            p.resetFallDistance();
        }
        p.displayClientMessage(why, true);
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    /** Al santuario o, si estaba en el Continente, a su último faro. */
    private static void goHome(ServerPlayer p) {
        ContinentSite beacon = ExpeditionAccess.shelter(p);
        if (beacon == null) Porpora.travel(p, IslandSite.SANTUARIO);
        else ExpeditionAccess.travel(p, beacon);
    }

    public static Component lockedMessage(IslandZone zone) {
        return Component.translatable("island.myhunterxh.zone_locked", Component.translatable(zone.key()),
                Component.translatable("entity.myhunterxh." + zone.boss));
    }

    /** Muro de aura entre donde estaba y donde ha querido pasar. */
    private static void wall(ServerPlayer p, Vec3 back) {
        ServerLevel level = p.serverLevel();
        Vec3 out = back == null ? p.getLookAngle() : p.position().subtract(back);
        out = new Vec3(out.x, 0, out.z);
        if (out.lengthSqr() < 1.0E-4) return;
        out = out.normalize();
        for (int side = -4; side <= 4; side++) {
            for (int up = 0; up < 4; up++) {
                level.sendParticles(ParticleTypes.PORTAL, p.getX() - out.z * side * 0.6, p.getY() + up * 0.8,
                        p.getZ() + out.x * side * 0.6, 3, 0.1, 0.2, 0.1, 0.05);
            }
        }
    }

    static void forget(ServerPlayer p) {
        LAST.remove(p.getUUID());
        ExpeditionAccess.forget(p);
    }

    static void forgetAll() {
        LAST.clear();
    }
}
