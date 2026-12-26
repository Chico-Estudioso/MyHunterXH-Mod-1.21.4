package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.worldgen.OldPiece;
import com.myhunterxh.worldgen.SitePiece;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import com.myhunterxh.worldgen.site.BridgePlan;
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
        for (Site site : Site.values()) if (site != Site.BRIDGE && site != Site.BRIDGE_BANK) sound(site, 0, 0, wrong);
        // El puente se estira: todos los anchos y todas las alturas, de sobra.
        for (int half = BridgePlan.NARROWEST / 2; half <= BridgePlan.WIDEST / 2; half += 4) for (int water = BridgePlan.LOWEST; water <= BridgePlan.HIGHEST; water += 2) sound(Site.BRIDGE, half, water, wrong);
        if (!wrong.isEmpty()) helper.fail(wrong.size() + " cosas mal en los planos: " + wrong.stream().distinct().limit(12).toList());
        helper.succeed();
    }

    private static void sound(Site site, int half, int water, List<String> wrong) {
        String id = half > 0 ? site.id + " " + half + "/" + water : site.id;
        int wide = half > 0 ? BridgePlan.SIDE : site.reach, deep = half > 0 ? half + BridgePlan.BANK : site.reach, down = half > 0 ? BridgePlan.depth(water) : site.depth;
        Map<Long, String> plan = new HashMap<>();
        List<int[]> people = new ArrayList<>();
        List<String> roles = new ArrayList<>();
        Map<SitePen.Loot, int[]> chests = new HashMap<>();
        site.draw(new SitePen(new SitePen.Canvas() {
            @Override
            public void set(int x, int y, int z, String block) {
                if (Math.abs(x) > wide || Math.abs(z) > deep || y < -down || y > site.height) wrong.add(id + ": " + block + " se sale en " + x + "," + y + "," + z);
                plan.put(SiteWalk.key(x, y, z), block);
            }

            @Override
            public void npc(int x, int y, int z, String entity, String name, int yaw) {
                people.add(new int[] {x, y, z});
                roles.add(entity);
                if (!site.isManned()) for (String who : entity.split("\\|")) if (!BuiltInRegistries.ENTITY_TYPE.containsKey(MyHunterXH.id(who))) wrong.add(id + ": no hay nadie que se llame " + who);
            }

            @Override
            public void chest(int x, int y, int z, String facing, SitePen.Loot loot) {
                if (chests.put(loot, new int[] {x, y, z}) != null && site.isManned()) wrong.add(id + ": dos cofres iguales, y solo se cuenta uno");
                if (loot != SitePen.Loot.VEILED) set(x, y, z, "chest[facing=" + facing + "]");
            }
        }), half, water);
        plan.values().stream().distinct().forEach(block -> {
            try {
                IslandSitePiece.state(block);
            } catch (IllegalArgumentException e) {
                wrong.add(id + ": " + block);
            }
        });
        if (people.isEmpty() && !site.buried && site != Site.FALLEN_TREE) wrong.add(id + ": está vacío");
        wrong.addAll(SiteWalk.check(id, Math.max(wide, deep), site.buried, site.hall, plan, people));
        if (!site.isManned()) return;
        boolean wood = site == Site.BEAST_FOREST || site.isPart();
        for (String role : roles) if (!(wood ? List.of("alpha", "beast") : List.of("post", "watch", "walk", "fire", "lead")).contains(role)) wrong.add(id + ": nadie sabe qué hace un " + role);
        if (site.isPart()) return;
        if (roles.stream().filter(wood ? "alpha"::equals : "lead"::equals).count() != 1) wrong.add(id + ": no hay uno que mande, o hay más");
        if (!chests.containsKey(SitePen.Loot.CAMP) || !chests.containsKey(SitePen.Loot.VEILED)) wrong.add(id + ": le falta un cofre");
        int[] veiled = chests.get(SitePen.Loot.VEILED);
        if (veiled != null && !SitePen.AIR.equals(plan.getOrDefault(SiteWalk.key(veiled[0], veiled[1], veiled[2]), SitePen.AIR))) wrong.add(id + ": el cofre escondido cae dentro de un bloque");
    }

    /** Un edificio por archivo y un archivo por edificio. */
    @GameTest(template = FLOOR)
    public static void everySiteIsInTheWorld(GameTestHelper helper) {
        var structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        List<String> missing = new ArrayList<>();
        for (Site site : Site.values()) if (!site.isPart() && !structures.containsKey(MyHunterXH.id(site.id))) missing.add(site.id);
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
            SitePiece narrow = new SitePiece(Site.BRIDGE, center, turn, 20, 5);
            if (!narrow.at(0, 0, 0).equals(center) || !narrow.getBoundingBox().isInside(narrow.at(BridgePlan.SIDE, 0, -20 - BridgePlan.BANK))) helper.fail("El puente no cabe en su caja girado " + turn);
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
