package com.myhunterxh.boss.fight;

import com.myhunterxh.boss.fight.Move.Pose;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.world.phys.Vec3;

/**
 * Meruem: tres fases. Primero pega; luego mueve las casillas del suelo como en su Gungi, blancas y negras; al final suelta
 * toda su aura y el único sitio seguro es a su lado.
 */
final class MeruemKit extends BossKit {

    private int parity;

    MeruemKit() {
        super(2, 7, 0.35, 0xB8F25A);
        move("meruem_strike", 13, 12, 30).range(0, 4.2)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 4.0, 100)))
                .strike(b -> b.hitMarks(1.0, false));
        move("tail_sweep", 21, 22, 90).range(0, 6.5).pose(Pose.GATHER).weight(13)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 6.0, 240)))
                .strike(b -> {
                    b.wave(b.self(), 6.5F);
                    b.sound("entity.player.attack.sweep", 1.4F, 0.6F);
                    if (b.hitMarks(1.7, true)) b.push(1.5, 0.4);
                });
        move("royal_dash", 13, 16, 80).range(0, 18).back(6).pose(Pose.CROUCH)
                .cue(b -> b.mark(CueArea.line(b.self(), b.aim(), Math.min(18, b.distance() + 3), 2.4)))
                .strike(b -> parity = 0)
                .active((b, t) -> {
                    if (parity == 0 && b.distance() < 1.8) {
                        parity = 1;
                        if (b.hit(1.5, false)) b.push(0.8, 0.3);
                    }
                    b.sparks(b.boss.position().add(0, 1, 0), 2, 0.3);
                    return t * 1.6 < b.marks().getFirst().a() && b.dash(BossBrain.forward(b.aim()), 1.6);
                });
        move("aura_beam", 28, 26, 150).range(0, 32).back(8).pose(Pose.AIM).weight(14).clash(2.3)
                .cue(b -> b.mark(CueArea.line(b.self(), b.aim(), 30, 2.6)))
                .during(b -> b.burst(b.boss.position().add(BossBrain.forward(b.aim()).scale(0.9)).add(0, 1.3, 0), 2, 0.12))
                .strike(b -> b.sound("entity.warden.sonic_boom", 1.2F, 1.2F))
                .active((b, t) -> {
                    Vec3 from = b.boss.position().add(0, 1.3, 0), dir = BossBrain.forward(b.aim());
                    for (int i = 1; i < 15; i++) b.burst(from.add(dir.scale(i * 2)), 2, 0.25);
                    if (t == 1 || t == 8) {
                        if (b.inMarks() && b.sees() && b.hit(t == 1 ? 2.3 : 0.8, true)) b.push(1.2, 0.3);
                    }
                    return t < 10;
                });
        move("drain", 30, 22, 300).range(0, 8).pose(Pose.GATHER)
                .cue(b -> b.mark(CueArea.circle(b.self(), 5.5)))
                .during(b -> {
                    if (b.inMarks()) b.burst(b.player().getBoundingBox().getCenter(), 1, 0.4);
                })
                .strike(b -> {
                    if (!b.hitMarks(0.7, true)) return;
                    INenCapability cap = b.playerNen();
                    // Te deja sin fuelle, pero nunca a cero: el colapso te lo buscas tú, no él.
                    float left = cap.getMaxAura() * 0.10F, now = cap.getCurrentAura();
                    if (now > left) cap.setCurrentAura(Math.max(left, now - cap.getMaxAura() * 0.12F));
                    NenCapabilityProvider.sync(b.player());
                    b.boss.heal(b.boss.getMaxHealth() * 0.02F);
                    b.player().displayClientMessage(net.minecraft.network.chat.Component.translatable("boss.myhunterxh.drained"), true);
                });
        move("gungi", 32, 24, 240).from(2).range(0, 40).pose(Pose.SLAM).weight(18)
                .cue(b -> {
                    parity = b.random().nextInt(2);
                    for (CueArea a : board(b, parity)) b.mark(a);
                })
                .strike(b -> {
                    tiles(b, b.marks());
                    b.hitMarks(1.9, true);
                    for (CueArea a : board(b, 1 - parity)) b.cue(a, b.ticks(19), BossBrain.DANGER, false);
                    b.later(b.ticks(19), () -> {
                        var other = board(b, 1 - parity);
                        tiles(b, other);
                        for (CueArea a : other) {
                            if (a.contains(b.player().position())) {
                                b.hit(1.9, true);
                                break;
                            }
                        }
                    });
                })
                .active((b, t) -> t < b.ticks(19) + 1);
        move("supernova", 42, 40, 340).from(3).range(0, 40).pose(Pose.GATHER).weight(24).clash(2.4)
                .cue(b -> {
                    b.mark(CueArea.ring(b.self(), 4.2, 26));
                    b.sound("block.beacon.power_select", 1.5F, 0.6F);
                })
                .during(b -> b.burst(b.boss.position().add(0, 1.4, 0), 3, 0.6))
                .strike(b -> {
                    b.wave(b.self(), 14.0F);
                    b.wave(b.self().add(0, 1.0, 0), 12.0F);
                    b.burst(b.boss.position().add(0, 1.4, 0), 80, 5.0);
                    b.sound("entity.generic.explode", 1.6F, 0.6F);
                    if (b.hitMarks(2.4, true)) b.push(1.6, 0.6);
                });
    }

    /** Las casillas de un color, como zonas. */
    private static java.util.List<CueArea> board(BossBrain b, int color) {
        java.util.List<CueArea> out = new java.util.ArrayList<>();
        Vec3 c = b.arena.center();
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                if ((i + j & 1) == color) {
                    out.add(CueArea.square(c.add(ArenaPlan.cellCenter(i), 0, ArenaPlan.cellCenter(j)), ArenaPlan.cellHalf() - 0.05));
                }
            }
        }
        return out;
    }

    private static void tiles(BossBrain b, java.util.List<CueArea> tiles) {
        for (CueArea a : tiles) b.sparks(new Vec3(a.x(), a.y() + 0.3, a.z()), 10, 1.4);
        b.sound("entity.generic.explode", 1.0F, 1.2F);
    }

    @Override
    public float[] phases() {
        return new float[]{0.66F, 0.33F};
    }

    @Override
    protected void onPhase(BossBrain b, int phase) {
        if (phase == 3) b.rage(1.08, 0.88);
    }
}
