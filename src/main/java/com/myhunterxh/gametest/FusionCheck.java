package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.fusion.Fusion;
import com.myhunterxh.fusion.Fusions;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Las nueve parejas contra los jefes de verdad. Cada una pelea una fusión entera en seis de los catorce combates, de forma que
 * entre todas los tocan todos, y lo que quita se compara con lo que quitó {@link BossCheck} en el mismo rato solo con la espada.
 * Deja una línea {@code FUSION} por combate.
 */
final class FusionCheck {

    /** Combates por pareja. */
    private static final int EACH = 6;
    /**
     * Veces lo que hace la espada sola. Con las dos mejores técnicas serían casi 1,4 ({@code PAREJA ninguna}). Un jefe no pelea dos veces igual, y la misma pareja baila un
     * 15 % de una tanda a otra: por eso lo de salir a cuenta se le pide a la media de todas, y a cada una, un suelo y un techo.
     */
    private static final double LEAST = 0.8, MOST = 1.5, MOST_ONCE = 2.0;

    private static Supplier<ServerPlayer> who;
    private static BossCheck.Expect expect;
    private static FusionTests.Hands hands;
    private static int ticks, since, near, failures;
    private static final Map<Pair, double[]> SUMS = new TreeMap<>();

    private FusionCheck() {}

    private static ServerPlayer p() { return who.get(); }

    static void plan(List<BooleanSupplier> steps, Supplier<ServerPlayer> player, BossCheck.Expect check) {
        who = player;
        expect = check;
        List<BossDef> defs = Bosses.ordered();
        for (Pair pair : Pair.values()) {
            for (int i = 0; i < EACH; i++) {
                int fight = (pair.ordinal() + i * 5) % (2 * defs.size());
                BossDef def = defs.get(fight % defs.size());
                BossMode mode = fight < defs.size() ? BossMode.NORMAL : BossMode.EMPOWERED;
                steps.add(BossCheck.once(() -> begin(pair, def, mode)));
                steps.add(BossCheck::ready);
                steps.add(() -> fight(pair, def, mode));
                steps.add(BossCheck.wait(6));
                steps.add(() -> {
                    BossCheck.settle();
                    return !BossArena.isInFight(p().getUUID());
                });
            }
        }
        steps.add(BossCheck.once(FusionCheck::sums));
    }

    private static void begin(Pair pair, BossDef def, BossMode mode) {
        BossCheck.dress(BossCheck.level(def, mode), mode == BossMode.EMPOWERED);
        INenCapability cap = NenCapabilityProvider.get(p());
        Fusions.separate(p());
        cap.fusion().setPair(pair);
        cap.fusion().setHarmony(pair, 100);
        cap.fusion().setWait(0);
        BossCheck.begin(def, mode);
        hands = null;
        ticks = since = near = 0;
        failures = Fusions.failures();
    }

    private static boolean fight(Pair pair, BossDef def, BossMode mode) {
        ServerPlayer p = p();
        BossBrain b = BossArena.brainOf(p.getUUID());
        ticks++;
        if (b != null && b.boss.isAlive() && hands == null) {
            // Primero se deja que el jefe se presente; luego, a fundirse.
            BossCheck.dodge(p, b);
            if (b.state() == BossBrain.State.INTRO) return false;
            String why = Fusions.refusal(p);
            expect.that(why == null, pair.id + " contra " + def.id() + ": no se puede fundir (" + why + ")");
            Fusions.toggle(p);
            hands = new FusionTests.Hands(p, true);
            return why != null;
        }
        Fusion f = Fusions.of(p);
        if (b == null || !b.boss.isAlive() || f == null || ticks > 2_000) {
            conclude(pair, def, mode, b);
            return true;
        }
        since++;
        if (b.distance() <= 4.2) near++;
        hands.credit(b.damageTaken());
        BossCheck.dodge(p, b);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, b.boss.getBoundingBox().getCenter());
        if (!ball(p, b)) hands.play(b.distance());
        return false;
    }

    /** Un balón de Razor que llega: se devuelve de un golpe, igual que con la espada. */
    private static boolean ball(ServerPlayer p, BossBrain b) {
        for (Entity e : b.spawned()) {
            if (!(e instanceof NenProjectile shot) || !shot.isReturnable() || shot.getOwner() != b.boss || shot.distanceTo(p) >= 3.2) continue;
            p.lookAt(EntityAnchorArgument.Anchor.EYES, shot.getBoundingBox().getCenter());
            Fusions.handle(p, Fusions.STRIKE, true);
            return true;
        }
        return false;
    }

    private static void conclude(Pair pair, BossDef def, BossMode mode, BossBrain b) {
        String name = pair.id + " contra " + def.id() + " " + mode;
        double took = b == null ? 1 : Math.min(1, b.damageTaken()), sword = since / (double) Math.max(1, BossCheck.swordTicks(def, mode));
        MyHunterXH.LOGGER.info("FUSION {}: {} s fundido, le quita {} % (solo con la espada, {} %)", name, since / 20,
                String.format(Locale.ROOT, "%.0f", 100 * took), String.format(Locale.ROOT, "%.0f", 100 * sword));
        MyHunterXH.LOGGER.info("FUSION {}: a su alcance el {} % del tiempo; por partes: {}", name, 100 * near / Math.max(1, since), hands == null ? "" : hands.sources());
        expect.that(ticks <= 2_000, name + ": la fusión no se acaba");
        expect.that(Fusions.failures() == failures, name + ": la fusión falla, mira el registro");
        expect.that(took < MOST_ONCE * sword, name + ": le quita " + Math.round(100 * took) + " %, demasiado para lo que hace la espada (" + Math.round(100 * sword) + " %)");
        double[] sum = SUMS.computeIfAbsent(pair, k -> new double[2]);
        sum[0] += took;
        sum[1] += sword;
        Fusions.separate(p());
        NenCapabilityProvider.get(p()).fusion().setPair(null);
        if (b != null) BossArena.forfeit(p());
    }

    private static void sums() {
        List<String> weak = new ArrayList<>(), strong = new ArrayList<>();
        double[] all = new double[1];
        SUMS.forEach((pair, n) -> {
            double times = n[0] / n[1];
            MyHunterXH.LOGGER.info("FUSION {}: {} veces lo que hace la espada", pair.id, String.format(Locale.ROOT, "%.2f", times));
            all[0] += times / SUMS.size();
            if (times < LEAST) weak.add(pair.id);
            if (times > MOST) strong.add(pair.id);
        });
        MyHunterXH.LOGGER.info("FUSION de media: {} veces lo que hace la espada", String.format(Locale.ROOT, "%.2f", all[0]));
        expect.that(all[0] >= 1, "Contra un jefe, fundirse no sale a cuenta: de media quita menos que pegar con la espada");
        expect.that(weak.isEmpty(), "Contra un jefe, fundirse con " + weak + " quita mucho menos que pegar con la espada");
        expect.that(strong.isEmpty(), "Contra un jefe, fundirse con " + strong + " quita más que la espada y las dos mejores técnicas juntas");
    }
}
