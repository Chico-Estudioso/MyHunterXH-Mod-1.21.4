package com.myhunterxh.nameless;

import com.myhunterxh.boss.Bosses;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.nameless.NamelessShape;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.prestige.Pouch;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/** Atajos para probar el Sin Nombre: {@code /hxh sinnombre}. */
public final class NamelessDebug {

    private NamelessDebug() {}

    /** Le da la Brújula y el nivel que hace falta. */
    public static void ready(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setHunterXP(Math.max(cap.getHunterXP(), NenProgression.xpForLevel(100)));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        p.setLastHurtByMob(null); // recién golpeado no se puede viajar
        if (!cap.nameless().hasCompass()) {
            cap.nameless().giveCompass();
            Pouch.give(p, new ItemStack(ModItems.NAMELESS_COMPASS.get()));
        }
        NenCapabilityProvider.sync(p);
        NamelessTrip.sync(p, "");
    }

    /** Coordenada x, con z a cero, donde se deja a quien pide una hondura: tierra firme si la hay, que un lago no sirve para probar nada. */
    public static int spot(int depth) {
        int x = depth * NamelessShape.STEP + 60;
        for (int i = 0; i < 16; i++) if (isDry(x + i * 20)) return x + i * 20;
        return x;
    }

    private static boolean isDry(int x) {
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI / 4, far = i == 8 ? 0 : 34;
            if (Nameless.shape().height(x + Math.cos(a) * far, Math.sin(a) * far) <= ContinentShape.SEA + 1) return false;
        }
        return true;
    }

    /** Lo deja a esa hondura, en el suelo. */
    public static void go(ServerPlayer p, int depth) {
        ready(p);
        if (!Nameless.isHere(p.level())) NamelessTrip.enter(p);
        ServerLevel level = p.server.getLevel(Nameless.DIM);
        if (level == null) return;
        if (depth <= 0) {
            NamelessTrip.arrive(p, null);
            return;
        }
        int x = spot(depth), z = 0;
        level.getChunk(x >> 4, z >> 4);
        p.teleportTo(level, x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, Set.<Relative>of(), 90, 0, true);
        p.resetFallDistance();
    }

    /** Junto a la grieta abierta más cercana; con una prueba puesta, la empieza. */
    public static boolean rift(ServerPlayer p, String trial) {
        ready(p);
        if (!Nameless.isHere(p.level())) NamelessTrip.enter(p);
        NamelessShape.Rift rift = Rifts.nearest(NenCapabilityProvider.get(p).nameless(), p.getX(), p.getZ());
        if (rift == null) return false;
        NamelessTrip.arrive(p, new NamelessState.Anchor(rift.id(), rift.x(), rift.z(), rift.floor(), rift.realm()));
        for (Rifts.Trial t : Rifts.Trial.values()) if (t.id.equals(trial)) return Rifts.start(p, rift, t);
        return trial.isEmpty();
    }

    /** La grieta abierta más cercana, o null. */
    public static NamelessShape.Rift nearest(ServerPlayer p) { return Rifts.nearest(NenCapabilityProvider.get(p).nameless(), p.getX(), p.getZ()); }

    /** Hacia dónde pide ir la prueba en la que está, o null. */
    public static Vec3 goal(ServerPlayer p) { return StoryEncounters.current(p) instanceof RiftEncounter r ? r.goal() : null; }

    /** Empieza la Fila en ese modo aunque no haya hecho la primera. */
    public static boolean row(ServerPlayer p, Row.Mode mode) {
        ready(p);
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        if (state.medal(Row.Mode.LINE) == 0) state.score(Row.Mode.LINE, 30_000, Row.BRONZE);
        return Row.start(p, mode) == null;
    }

    /** Todo lo que se puede tener, para ver la Brújula llena. */
    public static void riches(ServerPlayer p) {
        ready(p);
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        state.addAsh(1_840);
        state.reach(17);
        Bosses.ordered().stream().limit(5).forEach(b -> state.addTrophy(b.id()));
        state.own(Honor.HONDO.id);
        state.own(Honor.EN_LA_FILA.id);
        state.own(Tint.CENIZA.id);
        state.setTitle(Honor.HONDO.id);
        state.score(Row.Mode.LINE, 13_260, Row.SILVER);
        state.score(Row.Mode.ENDLESS, 9, Row.BRONZE);
        int n = 0;
        for (int i = -3; i <= 3 && n < 6; i += 2) {
            for (int j = -3; j <= 3 && n < 6; j += 2) {
                NamelessShape.Rift r = Nameless.shape().rift(i, j);
                if (r == null) continue;
                state.close(r);
                n++;
            }
        }
        NamelessTrip.sync(p, "");
    }
}
