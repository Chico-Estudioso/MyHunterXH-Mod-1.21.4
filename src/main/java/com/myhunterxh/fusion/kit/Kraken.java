package com.myhunterxh.fusion.kit;

import com.myhunterxh.fusion.Ailment;
import com.myhunterxh.fusion.Fusion;
import com.myhunterxh.fusion.Job;
import com.myhunterxh.fusion.PairKit;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.NenControl;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Kraken: brazos que traen, que salen del suelo, que esperan escondidos y que quitan lo que llevas en la mano. */
public final class Kraken extends PairKit {

    private static final int TRAP_TICKS = 600, TRAPS = 2, ROW = 11, DISARM = 200;

    private final List<Job> traps = new ArrayList<>();

    public Kraken(Fusion f) { super(f); }

    @Override
    protected boolean press(int slot) {
        return switch (slot) {
            case 0 -> harpoon();
            case 1 -> underSand();
            case 2 -> ambush();
            default -> eightHands();
        };
    }

    private boolean harpoon() {
        Vec3 eye = p.getEyePosition();
        LivingEntity e = f.target(18);
        HitResult wall = p.pick(18, 1, false);
        if (e == null && wall.getType() == HitResult.Type.MISS) {
            f.say("nobody");
            return false;
        }
        Vec3 end = e != null ? e.getBoundingBox().getCenter() : wall.getLocation();
        f.sound("entity.fishing_bobber.throw", 1.0F, 0.6F);
        f.repeat(5, t -> f.line(eye.add(0, -0.4, 0), eye.lerp(end, (t + 1) / 5.0), 0.4F));
        f.after(4, () -> {
            if (e != null && e.isAlive()) {
                f.hurt(e, 4.0);
                // A quien no hay quien lo mueva, se acerca uno.
                if (Fusion.isBoss(e)) reel(p, e.position(), 0.22);
                else reel(e, p.position().add(ahead().scale(1.6)), 0.24);
            } else if (e == null) {
                reel(p, end, 0.2);
            }
            f.sound("entity.fishing_bobber.retrieve", 1.0F, 0.6F);
        });
        return true;
    }

    /** Tira de alguien hacia un sitio, más fuerte cuanto más lejos. */
    private void reel(LivingEntity who, Vec3 to, double pull) {
        Vec3 d = to.subtract(who.position());
        double far = d.length();
        if (far < 1) return;
        Vec3 v = d.scale(Math.min(2.6, far * pull) / far).add(0, 0.25 + Math.min(0.35, far * 0.02), 0);
        if (who == p) f.launch(v);
        else f.push(who, v);
    }

    /** Una columna que sale del suelo. */
    private void burst(Vec3 at, double height) {
        for (double y = 0; y < height; y += 0.35) f.glow(at.add(Math.sin(y * 2.5) * 0.2, y, Math.cos(y * 2.5) * 0.2), 0.75F);
        show(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, p.serverLevel().getBlockState(net.minecraft.core.BlockPos.containing(at).below())), at, 10, 0.4, 0.1);
    }

    private boolean underSand() {
        Vec3 from = p.position(), way = ahead();
        Set<UUID> hit = new HashSet<>();
        f.sound("block.sand.break", 1.0F, 0.5F);
        // Primero corre la tierra levantada; dos ticks después, el brazo.
        f.repeat(ROW * 2 + 4, t -> {
            if (t % 2 != 0) return;
            int i = t / 2;
            if (i < ROW) show(ParticleTypes.POOF, floor(from.add(way.scale(1.8 + i * 1.2))), 3, 0.3, 0.01);
            if (i < 2) return;
            Vec3 at = floor(from.add(way.scale(1.8 + (i - 2) * 1.2)));
            burst(at, 2.4);
            f.sound("entity.squid.squirt", at, 0.5F, 0.6F);
            for (LivingEntity e : f.near(at.add(0, 0.8, 0), 1.7)) {
                if (!hit.add(e.getUUID())) continue;
                f.hurt(e, 5.5);
                f.push(e, new Vec3(way.x * 0.15, 0.75, way.z * 0.15));
            }
        });
        return true;
    }

    private Vec3 floor(Vec3 at) {
        BlockHitResult hit = level().clip(new ClipContext(at.add(0, 2, 0), at.add(0, -5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
    }

    private boolean ambush() {
        if (!(p.pick(14, 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) {
            f.say("no_block");
            return false;
        }
        Vec3 at = hit.getLocation(), out = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i());
        if (traps.size() >= TRAPS) f.stop(traps.getFirst());
        Job trap = new Job() {
            @Override
            public boolean tick(int t) {
                if (t % 12 == 0) f.glow(at.add(out.scale(0.1)), 0.35F);
                if (t < 10) return true;
                List<LivingEntity> near = f.near(at.add(out), 2.1).stream().filter(Aim::hostile).toList();
                if (near.isEmpty()) return t < TRAP_TICKS;
                for (LivingEntity e : near) {
                    f.hurt(e, 6.0);
                    NenControl.bind(e, 45);
                    f.line(at, e.getBoundingBox().getCenter(), 0.6F);
                }
                f.sound("entity.squid.squirt", at, 1.0F, 0.5F);
                f.wave(at, 2.5F);
                return false;
            }

            @Override
            public void close() {
                traps.remove(this);
                f.refresh();
            }
        };
        traps.add(trap);
        f.run(trap);
        f.sparks(at, 8, 0.2);
        f.sound("block.slime_block.place", at, 0.8F, 0.6F);
        return true;
    }

    // ── Ocho manos ────────────────────────────────────────────────────────────

    /** Les quita lo que llevan en la mano un rato y les pega con ello. A otro jugador no se le quita nada. */
    private boolean eightHands() {
        List<LivingEntity> near = f.near(p.position(), 9).stream().filter(Aim::hostile).limit(8).toList();
        if (near.isEmpty()) {
            f.say("nobody");
            return false;
        }
        f.sound("entity.evoker.prepare_attack", 0.8F, 0.8F);
        // Los brazos salen antes de llegar: quien se aparta en medio segundo, se libra.
        f.repeat(10, t -> near.forEach(e -> f.line(p.position().add(0, 1.2, 0), p.position().add(0, 1.2, 0).lerp(e.getBoundingBox().getCenter(), (t + 1) / 10.0), 0.3F)));
        f.after(10, () -> near.stream().filter(e -> e.isAlive() && e.distanceTo(p) < 10).forEach(this::disarm));
        return true;
    }

    private void disarm(LivingEntity e) {
        f.hurt(e, 2.5);
        Ailment.EXPOSED.add(e);
        if (!(e instanceof Mob mob) || mob.getMainHandItem().isEmpty()) {
            NenControl.bind(e, e instanceof Player ? 10 : 30);
            return;
        }
        ItemStack taken = mob.getMainHandItem().copy();
        mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        f.sound("item.armor.equip_chain", 0.8F, 0.7F);
        int ticks = Fusion.lasting(mob, DISARM);
        f.run(new Job() {
            @Override
            public boolean tick(int t) {
                double a = f.age() * 0.12 + mob.getId();
                if (t % 3 == 0) show(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, taken), p.position().add(Math.cos(a) * 1.4, 1.4, Math.sin(a) * 1.4), 2, 0.05, 0);
                // Con su propia arma, cada segundo y medio y solo tres veces.
                if (t % 30 == 29 && t < 90 && mob.isAlive() && mob.distanceTo(p) < 12) {
                    f.line(p.position().add(0, 1.4, 0), mob.getBoundingBox().getCenter(), 0.4F);
                    f.hurt(mob, 1.2);
                }
                return t < ticks && mob.isAlive();
            }

            @Override
            public void close() {
                if (mob.isAlive() && mob.getMainHandItem().isEmpty()) mob.setItemSlot(EquipmentSlot.MAINHAND, taken);
            }
        });
    }

    // ── Remate: las ocho a la vez ─────────────────────────────────────────────

    @Override
    protected int finish() {
        LivingEntity e = f.someone(12);
        if (e == null) {
            f.say("nobody");
            return 0;
        }
        f.sound("entity.elder_guardian.curse", 0.6F, 1.4F);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            int turn = i;
            f.repeat(12, t -> f.glow(e.position().add(Math.cos(a) * 3, t * 0.3, Math.sin(a) * 3), 0.6F));
            f.after(14 + i * 4, () -> {
                if (!e.isAlive() || e.distanceTo(p) > 20) return;
                if (turn == 0) NenControl.bind(e, 40);
                f.line(e.position().add(Math.cos(a) * 3, 3, Math.sin(a) * 3), e.getBoundingBox().getCenter(), 0.8F);
                f.hurt(e, turn == 7 ? 4.1 : 2.5);
                f.sound("entity.player.attack.strong", e.position(), 1.0F, 0.6F + turn * 0.06F);
                if (turn == 7) f.push(e, new Vec3(0, 0.9, 0));
            });
        }
        return 50;
    }

    @Override
    protected int count(int slot) { return slot == 2 ? traps.size() : 0; }
}
