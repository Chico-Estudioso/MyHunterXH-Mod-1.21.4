package com.myhunterxh.coliseum;

import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.entity.AbstractNenNpc.Posture;
import com.myhunterxh.entity.ClanMemberEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Quien atiende el mostrador y el público. Solo están mientras hay alguien para verlos, y en una pista solo mientras se pelea. */
public final class ColiseumCrowd {

    private static final int SEATS = 14;

    /** Un sitio: dónde, hacia dónde mira y si está sentado. */
    private record Post(Vec3 at, float yaw, boolean sits) {}

    private static final List<Post> POSTS = new ArrayList<>();

    static {
        POSTS.add(new Post(ColiseumPlan.DESK, 0, false));
        POSTS.add(new Post(new Vec3(7.5, 1, 5.5), 115, false));
        POSTS.add(new Post(new Vec3(5.5, 1, 6.5), -65, false));
        POSTS.add(new Post(new Vec3(-7.5, 1, -2.5), 20, false));
        POSTS.add(new Post(new Vec3(-5.5, 1, 9.5), 200, false));
        for (int ring = 0; ring < ColiseumPlan.RINGS; ring++) {
            for (int i = 0; i < SEATS; i++) {
                double a = Math.PI * 2 * (i + 0.35 * (i % 3)) / SEATS, d = i % 3 == 1 ? 13.7 : 12.4;
                Vec3 at = Vec3.atBottomCenterOf(BlockPos.containing(Math.cos(a) * d, 0, Math.sin(a) * d));
                double r = Math.sqrt(Math.floor(at.x) * Math.floor(at.x) + Math.floor(at.z) * Math.floor(at.z));
                float yaw = (float) Math.toDegrees(Math.atan2(at.x, -at.z)); // hacia el centro
                POSTS.add(new Post(at.add(0, ColiseumPlan.ringY(ring) + ColiseumPlan.seat(r), 0), yaw, i % 2 == 0));
            }
        }
    }

    private ColiseumCrowd() {}

    /** En qué pista está ese puesto, o -1 si es del vestíbulo. */
    private static int ringOf(int post) { return post < POSTS.size() - ColiseumPlan.RINGS * SEATS ? -1 : (post - (POSTS.size() - ColiseumPlan.RINGS * SEATS)) / SEATS; }

    public static boolean stays(ClanMemberEntity who) { return who.level() instanceof ServerLevel level && isSeen(level, ringOf(who.post())); }

    private static boolean isSeen(ServerLevel level, int ring) {
        BlockPos site = Coliseum.of(level.getServer()).site();
        if (site == null) return false;
        return level.players().stream().anyMatch(p -> ring < 0 ? p.getY() < site.getY() + ColiseumPlan.STOREY && p.blockPosition().closerThan(site, 64)
                : ColiseumTravel.ringOf(p) == ring);
    }

    /** Pone a quien falte. */
    static void fill(ServerLevel level, BlockPos site) {
        Set<Integer> there = new HashSet<>();
        AABB tower = AABB.encapsulatingFullBlocks(site.offset(-ColiseumPlan.RADIUS, 0, -ColiseumPlan.RADIUS), site.offset(ColiseumPlan.RADIUS, ColiseumPlan.STOREY * 5, ColiseumPlan.RADIUS));
        for (ClanMemberEntity e : level.getEntitiesOfClass(ClanMemberEntity.class, tower)) there.add(e.post());
        for (int ring = -1; ring < ColiseumPlan.RINGS; ring++) {
            if (!isSeen(level, ring)) continue;
            for (int i = 0; i < POSTS.size(); i++) if (ringOf(i) == ring && !there.contains(i)) add(level, site, i);
        }
    }

    private static void add(ServerLevel level, BlockPos site, int i) {
        ClanMemberEntity e = ModEntities.CLAN_MEMBER.get().create(level, EntitySpawnReason.EVENT);
        if (e == null) return;
        Post post = POSTS.get(i);
        Vec3 at = Coliseum.at(site, post.at);
        e.moveTo(at.x, at.y, at.z, post.yaw, 0);
        e.setYHeadRot(post.yaw);
        e.yBodyRot = post.yaw;
        e.postAt(i, site.asLong() * 31 + i * 7919L, i == 0 ? Component.translatable("coliseum.myhunterxh.desk") : null, post.sits ? Posture.SIT : Posture.NONE);
        level.addFreshEntity(e);
    }
}
