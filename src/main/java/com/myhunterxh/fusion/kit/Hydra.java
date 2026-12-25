package com.myhunterxh.fusion.kit;

import com.myhunterxh.entity.SmokeSoldierEntity;
import com.myhunterxh.fusion.Ailment;
import com.myhunterxh.fusion.Fusion;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.fusion.PairKit;
import com.myhunterxh.fusion.Shot;
import com.myhunterxh.hatsu.Aim;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Hidra: dardos, ácido y una cabeza que va y vuelve; y cada golpe que le dan, lo guarda para devolverlo. */
public final class Hydra extends PairKit {

    private static final int MOST_STORED = 5, ACID_TICKS = 130, ACID_CELLS = 44, HEAD_SPIN = 40;

    private int stored, storedAt = -100;
    /** La cabeza que anda suelta. */
    @Nullable private Shot head;
    private int spinning;

    public Hydra(Fusion f) { super(f); }

    @Override
    protected boolean press(int slot) {
        return switch (slot) {
            case 0 -> fangs();
            case 1 -> acid();
            case 2 -> loose();
            default -> giveBack();
        };
    }

    private boolean fangs() {
        f.repeat(9, t -> {
            if (t % 4 != 0) return;
            boolean third = t == 8;
            LivingEntity goal = f.someone(20);
            Shot.ahead(f, 1.9).look("dart", third ? 1.4F : 1.0F).life(20).toward(() -> Phoenix.aimAt(goal), 0.15).onHit((e, n) -> {
                f.hurt(e, 1.4);
                if (third) Ailment.EXPOSED.add(e);
            }).fire();
            f.sound("entity.llama.spit", 0.8F, 0.8F + t * 0.05F);
        });
        return true;
    }

    // ── Reguero ───────────────────────────────────────────────────────────────

    /** Se extiende bloque a bloque por donde haya algo a lo que agarrarse, también por las paredes. No gasta nada. */
    private boolean acid() {
        BlockPos start = BlockPos.containing(Aim.ground(p, 14).add(0, 0.2, 0));
        Set<BlockPos> cells = new LinkedHashSet<>(Set.of(start));
        List<BlockPos> edge = new ArrayList<>(cells);
        Map<UUID, Integer> burnt = new HashMap<>();
        f.sound("block.brewing_stand.brew", 1.2F, 0.6F);
        f.repeat(ACID_TICKS, t -> {
            if (t % 3 == 0 && cells.size() < ACID_CELLS && !edge.isEmpty()) {
                BlockPos from = edge.remove(f.random().nextInt(Math.min(6, edge.size())));
                for (Direction d : Direction.values()) {
                    BlockPos next = from.relative(d);
                    if (cells.size() < ACID_CELLS && clings(next) && cells.add(next)) edge.add(next);
                }
            }
            int i = 0;
            for (BlockPos at : cells) {
                if ((i++ + t) % 9 == 0) show(ParticleTypes.ITEM_SLIME, Vec3.atCenterOf(at).add(0, -0.35, 0), 2, 0.35, 0.01);
                if ((i + t) % 14 == 0) f.glow(Vec3.atCenterOf(at).add(0, -0.4, 0), 0.4F);
            }
            if (t % 10 != 0) return;
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(start).inflate(12), x -> x.isAlive() && !x.isSpectator() && !Aim.friend(p, x))) {
                if (!cells.contains(e.blockPosition()) || burnt.merge(e.getUUID(), 1, Integer::sum) > 12) continue;
                f.hurt(e, 0.5);
                Ailment.MELTING.add(e);
            }
        });
        return true;
    }

    private boolean clings(BlockPos at) {
        if (!level().getBlockState(at).getCollisionShape(level(), at).isEmpty()) return false;
        for (Direction d : Direction.values()) if (level().getBlockState(at.relative(d)).isFaceSturdy(level(), at.relative(d), d.getOpposite())) return true;
        return false;
    }

    // ── Cabeza suelta ─────────────────────────────────────────────────────────

    private boolean loose() {
        if (head != null) {
            if (spinning == 0) {
                spinning = 1;
                f.sound("entity.evoker_fangs.attack", head.at(), 0.8F, 1.4F);
            }
            return false;
        }
        spinning = 0;
        boolean[] back = {false};
        Vec3[] way = {look()};
        head = Shot.ahead(f, 1.15).look("star", 2.0F).life(90).radius(0.9).piercing();
        Shot h = head;
        h.onHit((e, t) -> {
            f.hurt(e, spinning > 0 ? 0.65 : 2.6);
            if (spinning == 0) Ailment.MELTING.add(e);
        });
        h.each(t -> {
            if (spinning > 0) {
                h.turnTo(h.velocity().normalize().scale(0.02));
                if (spinning % 5 == 0) h.forget();
                f.ring(h.at().add(0, -0.4, 0), 1.0, 8, 0.4F);
                if (++spinning > HEAD_SPIN) h.finish();
                return;
            }
            // Vuelve al llegar lejos o en cuanto choca con algo.
            boolean turned = h.velocity().normalize().dot(way[0]) < 0.99;
            if (!back[0] && (t >= 14 || turned)) {
                back[0] = true;
                h.forget();
            }
            if (!back[0]) return;
            Vec3 home = p.getEyePosition().add(0, -0.5, 0).subtract(h.at());
            if (home.length() < 1.6) h.finish();
            else h.turnTo(home.normalize().scale(1.25));
        });
        h.onEnd(at -> {
            head = null;
            spinning = 0;
            f.rest(2);
        });
        h.bouncing(6);
        h.fire();
        f.sound("entity.evoker_fangs.attack", 1.0F, 0.6F);
        f.refresh();
        return false;
    }

    // ── Otra cabeza ───────────────────────────────────────────────────────────

    /** Cada golpe que le dan le da uno. Varios seguidos de lo mismo cuentan como uno. */
    @Override
    protected void hurt(DamageSource source, float amount) {
        if (f.age() - storedAt < 10 || stored >= MOST_STORED) return;
        storedAt = f.age();
        stored++;
        f.sound("block.slime_block.place", 0.8F, 0.8F + stored * 0.1F);
        f.refresh();
    }

    private boolean giveBack() {
        LivingEntity e = f.someone(12);
        if (stored == 0 || e == null) {
            f.say(stored == 0 ? "stored" : "nobody");
            return false;
        }
        stored--;
        snap(e, 1.4);
        return true;
    }

    /** Una cabeza que muerde y desaparece. */
    private void snap(LivingEntity e, double base) {
        Vec3 from = p.position().add(ahead().yRot((float) ((f.random().nextDouble() - 0.5) * 3)).scale(-0.4)).add(0, 1.8, 0);
        f.line(from, e.getBoundingBox().getCenter(), 0.7F);
        f.sparks(e.getBoundingBox().getCenter(), 8, 0.3);
        f.sound("entity.evoker_fangs.attack", e.position(), 0.9F, 0.7F + f.random().nextFloat() * 0.3F);
        f.hurt(e, base);
    }

    /** Deja una piel atrás: van a por ella. */
    @Override
    protected void leap() {
        f.restLeap(120);
        SmokeSoldierEntity.dismiss(p);
        SmokeSoldierEntity skin = SmokeSoldierEntity.summon(p, p.position(), color(), 40, 0, 100);
        f.setUntouchable(10);
        f.launch(look().scale(1.3).add(0, 0.3, 0));
        f.sound("block.honey_block.break", 1.0F, 0.7F);
        if (skin == null) return;
        for (LivingEntity e : f.near(p.position(), 16)) if (e instanceof Mob mob && mob.getTarget() == p && !Fusion.isBoss(e)) mob.setTarget(skin);
    }

    // ── Remate: todas las cabezas ─────────────────────────────────────────────

    @Override
    protected int finish() {
        LivingEntity e = f.someone(14);
        if (e == null) {
            f.say("nobody");
            return 0;
        }
        int bites = 4 + stored;
        stored = 0;
        f.sound("entity.ravager.roar", 1.0F, 1.2F);
        for (int i = 0; i < bites; i++) {
            f.after(10 + i * 4, () -> {
                LivingEntity x = e.isAlive() ? e : f.someone(14);
                if (x != null && x.distanceTo(p) < 20) snap(x, 2.5);
            });
        }
        return 14 + bites * 4;
    }

    @Override
    protected void end() { SmokeSoldierEntity.dismiss(p); }

    @Override
    protected float open(int slot) { return slot == 2 && head != null ? spinning == 0 ? 1 : 1 - spinning / (float) HEAD_SPIN : 0; }

    @Override
    protected int count(int slot) { return slot == Pair.POWER || slot == Pair.FINISH ? stored : 0; }
}
