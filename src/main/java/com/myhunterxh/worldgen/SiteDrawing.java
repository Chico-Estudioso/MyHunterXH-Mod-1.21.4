package com.myhunterxh.worldgen;

import com.myhunterxh.worldgen.island.IslandSitePiece;
import com.myhunterxh.worldgen.site.Site;
import com.myhunterxh.worldgen.site.SitePen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.ref.SoftReference;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Un plano ya dibujado. Un edificio grande pisa treinta trozos de terreno, y cada uno necesita el plano entero para poner su parte: aquí se
 * dibuja una vez y se guarda mientras haya memoria.
 */
public final class SiteDrawing {

    /** Alguien del plano. {@code who}: su nombre de registro o, en los sitios con guarnición, su puesto. */
    public record Person(int x, int y, int z, String who, String name, int yaw) {}

    public record Chest(int x, int y, int z, String facing, SitePen.Loot loot) {}

    /** {@code half} y {@code water} solo cuentan en el puente. */
    private record Key(Site site, int half, int water) {}

    private static final Map<Key, SoftReference<SiteDrawing>> DRAWN = new ConcurrentHashMap<>();

    /** De tres en tres. */
    final int[] at;
    final BlockState[] states;
    public final List<Person> people = new ArrayList<>();
    public final List<Chest> chests = new ArrayList<>();

    private SiteDrawing(Key key) {
        Map<Long, BlockState> plan = new LinkedHashMap<>();
        key.site.draw(new SitePen(new SitePen.Canvas() {
            @Override
            public void set(int x, int y, int z, String block) { plan.put(BlockPos.asLong(x, y, z), IslandSitePiece.state(block)); }

            @Override
            public void npc(int x, int y, int z, String entity, String name, int yaw) { people.add(new Person(x, y, z, entity, name, yaw)); }

            @Override
            public void chest(int x, int y, int z, String facing, SitePen.Loot loot) { chests.add(new Chest(x, y, z, facing, loot)); }
        }), key.half, key.water);
        at = new int[plan.size() * 3];
        states = new BlockState[plan.size()];
        int i = 0;
        for (Map.Entry<Long, BlockState> e : plan.entrySet()) {
            long pos = e.getKey();
            at[i * 3] = BlockPos.getX(pos);
            at[i * 3 + 1] = BlockPos.getY(pos);
            at[i * 3 + 2] = BlockPos.getZ(pos);
            states[i++] = e.getValue();
        }
    }

    public static SiteDrawing of(Site site, int half, int water) {
        Key key = new Key(site, half, water);
        SoftReference<SiteDrawing> had = DRAWN.get(key);
        SiteDrawing drawing = had == null ? null : had.get();
        if (drawing == null) DRAWN.put(key, new SoftReference<>(drawing = new SiteDrawing(key)));
        return drawing;
    }
}
