package com.myhunterxh.hatsu;

import com.myhunterxh.entity.ClanMemberEntity;
import com.myhunterxh.entity.NenBeastEntity;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.entity.SmokeSoldierEntity;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.party.Parties;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A quién y adónde va un Hatsu. Todas las técnicas apuntan por aquí: no atraviesan paredes, no tocan a los que pelean de tu
 * lado y, si apuntas a alguien, lo que se lanza a un sitio cae a sus pies y no en el bloque que tenga detrás. Un Hatsu dominado
 * llega más lejos ({@link HatsuMastery#FAR}): también se cuenta aquí.
 */
public final class Aim {

    private Aim() {}

    /** Está de tu lado: tú, tu montura, tus mascotas, tu bestia de Nen, lo que hayas invocado y todo lo mismo de quien vaya en tu grupo. */
    public static boolean friend(@Nullable Entity caster, Entity e) {
        if (caster == null) return false;
        if (mine(caster, e)) return true;
        if (caster instanceof ServerPlayer p) for (ServerPlayer o : Parties.friendsOf(p)) if (mine(o, e)) return true;
        return false;
    }

    private static boolean mine(Entity caster, Entity e) {
        if (e == caster || e == caster.getVehicle() || e.getVehicle() == caster) return true;
        if (e instanceof OwnableEntity pet) return caster.getUUID().equals(pet.getOwnerUUID());
        if (e instanceof NenBeastEntity beast) return beast.getOwner() == caster;
        if (e instanceof ClanMemberEntity || e instanceof WorldNpcEntity npc && npc.isCivilian()) return true; // a la gente que no pelea no se le apunta, sea de quien sea
        return e instanceof SmokeSoldierEntity smoke && smoke.belongsTo(caster);
    }

    /** Va a por alguien, o iría si lo viera. Un neutral solo cuenta cuando ya está enfadado. */
    public static boolean hostile(LivingEntity e) {
        if (e instanceof Player) return true;
        if (!(e instanceof Mob mob)) return false;
        if (mob.getTarget() != null) return true;
        if (mob instanceof NeutralMob) return false;
        return mob instanceof Enemy || mob instanceof WorldNpcEntity npc && npc.isHostile()
                || mob instanceof NenMentor mentor && mentor.isBoss();
    }

    /** A quien miras, si no hay una pared en medio. */
    @Nullable
    public static LivingEntity target(ServerPlayer p, double range) { return aimed(p, range * HatsuMastery.reach(p)); }

    @Nullable
    private static LivingEntity aimed(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = blockInSight(p, range).getLocation();
        // Un poco más allá del bloque: quien se asoma por una esquina también cuenta.
        double wall = eye.distanceTo(end) + 0.5;
        Vec3 reach = eye.add(p.getLookAngle().scale(range));
        LivingEntity best = null;
        double bestDist = Math.min(range, wall);
        for (Entity e : p.level().getEntities(p, p.getBoundingBox().expandTowards(p.getLookAngle().scale(range)).inflate(1.0),
                x -> x instanceof LivingEntity && x.isAlive() && !x.isSpectator() && !friend(p, x))) {
            AABB box = e.getBoundingBox().inflate(0.3);
            double d = box.contains(eye) ? 0.0 : box.clip(eye, reach).map(eye::distanceTo).orElse(Double.MAX_VALUE);
            if (d <= bestDist) {
                bestDist = d;
                best = (LivingEntity) e;
            }
        }
        return best;
    }

    /** Donde da lo que lanzas: en quien miras o, si no hay nadie, en el primer bloque. */
    public static Vec3 point(ServerPlayer p, double range) {
        range *= HatsuMastery.reach(p);
        LivingEntity t = aimed(p, range);
        return t != null ? t.getBoundingBox().getCenter() : blockInSight(p, range).getLocation();
    }

    /** Como {@link #point}, pero en el suelo: para lo que se queda en un sitio. Apuntar al aire no lo deja flotando. */
    public static Vec3 ground(ServerPlayer p, double range) {
        range *= HatsuMastery.reach(p);
        LivingEntity t = aimed(p, range);
        // Un paso atrás respecto al bloque, para no buscar el suelo dentro de la pared.
        Vec3 at = t != null ? t.position().add(0, 0.5, 0) : blockInSight(p, range).getLocation().subtract(p.getLookAngle().scale(0.3));
        BlockHitResult floor = p.level().clip(new ClipContext(at.add(0, 0.2, 0), at.subtract(0, 24, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return floor.getType() == HitResult.Type.MISS ? at : floor.getLocation();
    }

    private static BlockHitResult blockInSight(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        return p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
    }

    /** Todos los que tienes alrededor y no están de tu lado. */
    public static List<LivingEntity> near(ServerPlayer p, double range) {
        return inside(p.serverLevel(), p.getBoundingBox().inflate(range * HatsuMastery.reach(p)), p);
    }

    /** Todos los que hay alrededor de un punto y no están del lado de {@code caster}. */
    public static List<LivingEntity> near(ServerLevel level, Vec3 at, double radius, @Nullable Entity caster) {
        return inside(level, new AABB(at, at).inflate(radius), caster);
    }

    private static List<LivingEntity> inside(ServerLevel level, AABB box, @Nullable Entity caster) {
        return level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && !e.isSpectator() && !friend(caster, e));
    }
}
