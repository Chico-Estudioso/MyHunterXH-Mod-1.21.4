package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.worldgen.OldPiece;
import com.myhunterxh.worldgen.SitePiece;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import com.myhunterxh.worldgen.site.Site;
import com.myhunterxh.worldgen.site.SitePen;
import com.myhunterxh.worldgen.site.SiteWalk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Los edificios del mundo: que sus planos se puedan construir, recorrer y pelear dentro. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SiteTests {

    private static final String FLOOR = "test_floor";

    private SiteTests() {}

    /** Cada plano usa bloques y gente que existen, cabe en lo que dice ocupar, y se llega andando a todo lo que importa. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void plansAreSound(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Site site : Site.values()) {
            Map<Long, String> plan = new HashMap<>();
            List<int[]> people = new ArrayList<>();
            site.draw(new SitePen(new SitePen.Canvas() {
                @Override
                public void set(int x, int y, int z, String block) {
                    if (Math.abs(x) > site.reach || Math.abs(z) > site.reach || y < -site.depth || y > site.height) wrong.add(site.id + ": " + block + " se sale en " + x + "," + y + "," + z);
                    plan.put(SiteWalk.key(x, y, z), block);
                }

                @Override
                public void npc(int x, int y, int z, String entity, String name, int yaw) {
                    people.add(new int[] {x, y, z});
                    for (String id : entity.split("\\|")) if (!BuiltInRegistries.ENTITY_TYPE.containsKey(MyHunterXH.id(id))) wrong.add(site.id + ": no hay nadie que se llame " + id);
                }

                @Override
                public void chest(int x, int y, int z, String facing, SitePen.Loot loot) { set(x, y, z, "chest[facing=" + facing + "]"); }
            }));
            plan.values().stream().distinct().forEach(block -> {
                try {
                    IslandSitePiece.state(block);
                } catch (IllegalArgumentException e) {
                    wrong.add(site.id + ": " + block);
                }
            });
            if (people.isEmpty() && !site.buried) wrong.add(site.id + ": está vacío");
            wrong.addAll(SiteWalk.check(site, plan, people));
        }
        if (!wrong.isEmpty()) helper.fail(wrong.size() + " cosas mal en los planos: " + wrong.stream().distinct().limit(12).toList());
        helper.succeed();
    }

    /** Un edificio por archivo y un archivo por edificio. */
    @GameTest(template = FLOOR)
    public static void everySiteIsInTheWorld(GameTestHelper helper) {
        var structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        List<String> missing = new ArrayList<>();
        for (Site site : Site.values()) if (!structures.containsKey(MyHunterXH.id(site.id))) missing.add(site.id);
        if (!missing.isEmpty()) helper.fail("Sin archivo en worldgen/structure: " + missing);
        helper.succeed();
    }

    /** Girado hacia cualquier lado, la sala de la historia tiene el centro donde dice el plano y el edificio no se sale de su caja. */
    @GameTest(template = FLOOR)
    public static void sitesTurn(GameTestHelper helper) {
        BlockPos center = new BlockPos(1000, 70, -300);
        for (Site site : Site.values()) for (Rotation turn : Rotation.values()) {
            SitePiece piece = new SitePiece(site, center, turn);
            if (!piece.at(0, 0, 0).equals(center)) helper.fail(site.id + " no queda en su sitio girado " + turn);
            if (!piece.getBoundingBox().isInside(piece.at(site.reach, site.height, -site.reach))) helper.fail(site.id + " se sale de su caja girado " + turn);
            BoundingBox hall = piece.hall();
            if (hall == null) continue;
            int[] h = site.hall;
            BlockPos middle = piece.at((h[0] + h[3]) / 2, h[1], (h[2] + h[5]) / 2);
            // Las cajas de lado par no tienen un bloque en medio: se admite uno de diferencia.
            if (Math.abs((hall.minX() + hall.maxX()) / 2 - middle.getX()) > 1 || Math.abs((hall.minZ() + hall.maxZ()) / 2 - middle.getZ()) > 1 || hall.minY() != middle.getY()) {
                helper.fail("La sala de " + site.id + " no queda en su sitio girada " + turn);
            }
        }
        helper.succeed();
    }

    /** Los edificios de una partida de antes se cargan, y se vuelven a guardar con su nombre. */
    @GameTest(template = FLOOR)
    public static void oldBuildingsLoad(GameTestHelper helper) {
        var level = helper.getLevel();
        for (String id : OldPiece.IDS) {
            CompoundTag tag = new CompoundTag();
            BoundingBox box = new BoundingBox(10, 60, 10, 24, 72, 24);
            BoundingBox.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, box).ifSuccess(t -> tag.put("BB", t));
            tag.putInt("O", -1);
            tag.putString("mentor", "gon");
            StructurePieceType type = BuiltInRegistries.STRUCTURE_PIECE.get(MyHunterXH.id(id));
            var context = net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(level);
            StructurePiece piece = type == null ? null : type.load(context, tag);
            if (piece == null || !piece.getBoundingBox().equals(box)) helper.fail("No se carga un edificio de antes: " + id);
            String saved = piece.createTag(context).getString("id");
            if (!saved.equals("myhunterxh:" + id)) helper.fail(id + " se guarda como " + saved);
        }
        helper.succeed();
    }
}
