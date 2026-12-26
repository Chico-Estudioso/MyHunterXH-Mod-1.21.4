package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.network.GroupAuraPacket;
import com.myhunterxh.network.GroupAuraPacket.Group;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * El aura de un grupo. Con el Gyo encendido, varios enemigos juntos se sienten como uno solo, del color de lo que te espera si los atacas a
 * todos. Vale para cualquier grupo del mod: un campamento, una guarida o cuatro que pasaban por ahí.
 */
public final class GroupAuras {

    /** A menos de esto uno de otro, van juntos. */
    private static final double TOGETHER = 12;

    private GroupAuras() {}

    /** Los grupos que tiene alrededor, del más cercano al más lejano. */
    public static List<Group> around(ServerPlayer me) {
        double far = NenConfig.COMMON.auraGroupSee.get();
        List<WorldNpcEntity> all = far <= 0 ? List.of() : me.serverLevel().getEntitiesOfClass(WorldNpcEntity.class, me.getBoundingBox().inflate(far, 64, far),
                e -> e.isAlive() && e.echo() == 0 && (e.isHostile() || e.squad() != null));
        List<Group> out = new ArrayList<>();
        Set<WorldNpcEntity> seen = new HashSet<>();
        for (WorldNpcEntity first : all) {
            if (!seen.add(first)) continue;
            List<WorldNpcEntity> group = new ArrayList<>();
            ArrayDeque<WorldNpcEntity> next = new ArrayDeque<>(List.of(first));
            while (!next.isEmpty()) {
                WorldNpcEntity e = next.poll();
                group.add(e);
                for (WorldNpcEntity o : all) if (!seen.contains(o) && (e.squad() != null ? o.squad() == e.squad() : o.squad() == null && o.distanceToSqr(e) < TOGETHER * TOGETHER)) {
                    seen.add(o);
                    next.add(o);
                }
            }
            if (group.size() >= NenConfig.COMMON.auraGroupLeast.get()) out.add(read(me, group));
        }
        out.sort(java.util.Comparator.comparingDouble(g -> me.distanceToSqr(g.x(), g.y(), g.z())));
        return out;
    }

    private static Group read(ServerPlayer me, List<WorldNpcEntity> group) {
        Vec3 mid = Vec3.ZERO;
        double low = Double.MAX_VALUE, wide = 0;
        for (WorldNpcEntity e : group) {
            FoeGrowth.meet(e, me); // se lee como va a pelear
            mid = mid.add(e.position().scale(1.0 / group.size()));
            low = Math.min(low, e.getY());
        }
        for (WorldNpcEntity e : group) wide = Math.max(wide, Math.hypot(e.getX() - mid.x, e.getZ() - mid.z));
        return new Group((float) mid.x, (float) low, (float) mid.z, (float) Math.max(2.5, wide + 1), group.size(),
                group.stream().mapToInt(RivalSheets::levelOf).max().orElse(0), RivalSheets.group(me, group));
    }

    /** Con el Gyo encendido, una vez por segundo. */
    public static void send(ServerPlayer me) { PacketDistributor.sendToPlayer(me, new GroupAuraPacket(around(me))); }
}
