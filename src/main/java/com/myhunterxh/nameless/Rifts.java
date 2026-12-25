package com.myhunterxh.nameless;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.BossTerms;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.card.CardRarity;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.nameless.NamelessShape;
import com.myhunterxh.dimension.nameless.NamelessShape.Rift;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.List;
import java.util.Locale;

/** Las grietas: cuál tiene cada prueba, tocarla y cerrarla. */
public final class Rifts {

    public enum Trial {
        WAVES, HUNT, CIRCLE, MEMORY;

        public final String id = name().toLowerCase(Locale.ROOT);

        public Component label() { return Component.translatable("nameless.myhunterxh.trial." + id); }
        public Component text() { return Component.translatable("nameless.myhunterxh.trial." + id + ".text"); }
    }

    private Rifts() {}

    /** La prueba de una grieta: siempre la misma. */
    public static Trial trial(Rift rift) {
        long n = Math.floorMod((rift.id() ^ Nameless.shape().salt()) * 0x9E3779B97F4A7C15L >>> 40, 100L);
        return n < 35 ? Trial.WAVES : n < 55 ? Trial.HUNT : n < 80 ? Trial.CIRCLE : Trial.MEMORY;
    }

    /** La grieta abierta más cercana de este jugador, o null. */
    static Rift nearest(NamelessState state, double x, double z) {
        int cx = (int) Math.floor(x / NamelessShape.GRID), cz = (int) Math.floor(z / NamelessShape.GRID);
        Rift best = null;
        double least = Double.MAX_VALUE;
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                Rift r = Nameless.shape().rift(cx + i, cz + j);
                if (r == null || state.isClosed(r.id())) continue;
                double d = Math.hypot(r.x() - x, r.z() - z);
                if (d < least) {
                    least = d;
                    best = r;
                }
            }
        }
        return best;
    }

    /** Poner la mano en una grieta. */
    static void touch(ServerPlayer p, Rift rift) {
        if (StoryEncounters.isFighting(p) || BossArena.isInFight(p.getUUID()) || !p.isAlive()) return;
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        if (state.isClosed(rift.id())) NamelessTrip.sync(p, "compass");
        else if (!StoryEncounters.recentlyLost(p)) start(p, rift, trial(rift));
    }

    static boolean start(ServerPlayer p, Rift rift, Trial trial) {
        if (trial != Trial.MEMORY) return StoryEncounters.start(p, new RiftEncounter(p, rift, trial));
        List<BossDef> bosses = Bosses.ordered();
        BossDef def = bosses.get((int) Math.floorMod(rift.id() * 17 + 3, (long) bosses.size()));
        if (!BossArena.start(p, def, BossMode.EMPOWERED, new Memory(rift))) return false;
        NamelessTrip.title(p, trial.label().copy().withColor(0xB95AFF), def.type().get().getDescription());
        return true;
    }

    /** Cerrada: ceniza, una carta y un ancla. */
    static void close(ServerPlayer p, Rift rift) {
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        if (state.isClosed(rift.id())) return;
        boolean further = state.close(rift);
        int counts = state.reach(rift.depth());
        Ashes.give(p, Ashes.withStreak(Ashes.ofRift(counts), state.streak()));
        Component card = Ashes.card(p, counts >= 20 ? CardRarity.B : counts >= 8 ? CardRarity.C : CardRarity.E);
        NamelessTrip.title(p, NamelessTrip.tr("rift.closed").copy().withColor(0xF2EAD0), NamelessTrip.tr("rift.anchor"));
        p.sendSystemMessage(NamelessTrip.tr("bought", card));
        if (further) p.sendSystemMessage(NamelessTrip.tr("rift.further", state.gate()));
        p.playNotifySound(ModSounds.vanilla("block.end_portal_frame.fill"), SoundSource.PLAYERS, 1.0F, 0.6F);
        Honors.check(p);
        NamelessTrip.sync(p, "");
    }

    /** El recuerdo: un jefe a la hondura de la grieta. */
    private static final class Memory extends BossTerms {
        private final Rift rift;

        Memory(Rift rift) { this.rift = rift; }

        @Override public double health() { return NenConfig.COMMON.rowHealth.get() * (1 + NenConfig.COMMON.riftBossHealth.get() * rift.depth()); }
        @Override public double attack() { return NenConfig.COMMON.rowAttack.get() * (1 + NenConfig.COMMON.riftBossAttack.get() * Math.min(rift.depth(), NenConfig.COMMON.echoAttackCap.get())); }

        @Override
        public void won(ServerPlayer p, int ticks, int cards) {
            BossArena.goBack(p);
            close(p, rift);
        }

        @Override
        public void lost(ServerPlayer p) { NenCapabilityProvider.get(p).nameless().setStreak(0); }
    }
}
