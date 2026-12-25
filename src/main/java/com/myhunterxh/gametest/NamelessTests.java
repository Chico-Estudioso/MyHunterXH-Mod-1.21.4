package com.myhunterxh.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.dimension.nameless.NamelessShape;
import com.myhunterxh.nameless.Ashes;
import com.myhunterxh.nameless.Burden;
import com.myhunterxh.nameless.Echoes;
import com.myhunterxh.nameless.Favor;
import com.myhunterxh.nameless.Goods;
import com.myhunterxh.nameless.Honor;
import com.myhunterxh.nameless.NamelessState;
import com.myhunterxh.nameless.Rifts;
import com.myhunterxh.nameless.Row;
import com.myhunterxh.nameless.Tint;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** El Sin Nombre sin jugarlo: que lo suyo se guarde, que las grietas sean siempre las mismas y que no falte ningún texto. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NamelessTests {

    private NamelessTests() {}

    @GameTest(template = "test_floor")
    public static void stateIsKept(GameTestHelper helper) {
        NamelessShape shape = new NamelessShape(12_345);
        NamelessState s = new NamelessState();
        s.giveCompass();
        s.addAsh(321);
        s.setStreak(12);
        s.reach(9);
        s.own(Honor.HONDO.id);
        s.own(Tint.REY.id);
        s.setTitle(Honor.HONDO.id);
        s.setTint(Tint.REY.id);
        s.addTrophy("meruem");
        s.score(Row.Mode.LINE, 13_000, Row.SILVER);
        NamelessShape.Rift rift = first(shape);
        s.close(rift);
        NamelessState back = new NamelessState();
        back.load(s.save());
        helper.assertTrue(back.save().equals(s.save()), "Al guardar y cargar cambia: " + back.save() + " y era " + s.save());
        helper.assertTrue(back.hasCompass() && back.ash() == 321 && back.isClosed(rift.id()) && back.anchor(rift.id()) != null, "Se pierde lo ganado");
        helper.assertTrue(back.record(Row.Mode.LINE) == 13_000 && back.medal(Row.Mode.LINE) == Row.SILVER, "Se pierde la marca de la Fila");
        // Una marca peor no pisa a la buena, y una medalla peor tampoco.
        back.score(Row.Mode.LINE, 20_000, Row.BRONZE);
        helper.assertTrue(back.record(Row.Mode.LINE) == 13_000 && back.medal(Row.Mode.LINE) == Row.SILVER, "Una Fila peor pisa a la buena");
        back.score(Row.Mode.ENDLESS, 5, 0);
        back.score(Row.Mode.ENDLESS, 9, Row.BRONZE);
        back.score(Row.Mode.ENDLESS, 3, 0);
        helper.assertTrue(back.record(Row.Mode.ENDLESS) == 9, "La Fila sin fin guarda " + back.record(Row.Mode.ENDLESS) + " y eran 9");
        helper.succeed();
    }

    private static NamelessShape.Rift first(NamelessShape shape) {
        for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) if (shape.rift(i, j) != null) return shape.rift(i, j);
        throw new IllegalStateException("No hay grietas");
    }

    /** La misma semilla da las mismas grietas; otra, otras. Y ninguna pisa la llegada. */
    @GameTest(template = "test_floor")
    public static void riftsAreFixed(GameTestHelper helper) {
        NamelessShape a = new NamelessShape(77), b = new NamelessShape(77), c = new NamelessShape(78);
        int found = 0, same = 0;
        for (int i = -6; i <= 6; i++) {
            for (int j = -6; j <= 6; j++) {
                NamelessShape.Rift r = a.rift(i, j), again = b.rift(i, j), other = c.rift(i, j);
                helper.assertTrue(r == null ? again == null : r.equals(again), "La grieta " + i + ", " + j + " cambia sola");
                if (r == null) continue;
                found++;
                if (other != null && other.x() == r.x() && other.z() == r.z()) same++;
                helper.assertTrue(r.depth() == NamelessShape.depthAt(r.x(), r.z()), "La hondura de " + r + " no cuadra");
                helper.assertTrue(Math.hypot(r.x(), r.z()) > 100, "La grieta " + r + " pisa la llegada");
            }
        }
        helper.assertTrue(found > 60 && same < found / 4, "Hay " + found + " grietas de 169 y " + same + " iguales con otra semilla");
        helper.succeed();
    }

    /** Más hondo da más, y la racha no pasa de la mitad más. */
    @GameTest(template = "test_floor")
    public static void deeperPaysMore(GameTestHelper helper) {
        for (int d = 0; d < 60; d++) {
            helper.assertTrue(Ashes.ofEcho(d + 2, false) > Ashes.ofEcho(d, false) && Ashes.ofRift(d + 1) > Ashes.ofRift(d), "A hondura " + d + " no compensa bajar");
            helper.assertTrue(Echoes.health(Echoes.Kind.GUARDIA, d + 1, true) >= Echoes.health(Echoes.Kind.GUARDIA, d, true), "Los ecos se debilitan en " + d);
            helper.assertTrue(Echoes.attack(Echoes.Kind.VIDENTE, d + 1) >= Echoes.attack(Echoes.Kind.VIDENTE, d), "Los ecos pegan menos en " + d);
        }
        helper.assertTrue(Echoes.attack(Echoes.Kind.VIDENTE, 500) == Echoes.attack(Echoes.Kind.VIDENTE, 1_000), "El golpe de un eco no tiene tope");
        helper.succeed();
    }

    /** Todo lo que se elige, se compra o se gana tiene id propio y texto en los dos idiomas. */
    @GameTest(template = "test_floor")
    public static void everythingHasAName(GameTestHelper helper) {
        List<String> keys = new ArrayList<>();
        for (Favor f : Favor.values()) keys.addAll(List.of("favor." + f.id, "favor." + f.id + ".text"));
        for (Burden b : Burden.values()) keys.addAll(List.of("burden." + b.id, "burden." + b.id + ".text"));
        for (Rifts.Trial t : Rifts.Trial.values()) keys.addAll(List.of("trial." + t.id, "trial." + t.id + ".text"));
        for (Row.Mode m : Row.Mode.values()) keys.addAll(List.of("row." + m.id, "row." + m.id + ".text", "row." + m.id + ".medals"));
        for (int i = 0; i <= Row.BLACK; i++) keys.add("medal." + i);
        Set<String> ids = new HashSet<>();
        for (Goods g : Goods.values()) {
            keys.addAll(List.of(g.id, g.id + ".text"));
            helper.assertTrue(ids.add(g.id), "Se repite " + g.id);
        }
        for (Tint t : Tint.values()) {
            keys.add(t.id);
            helper.assertTrue(ids.add(t.id), "Se repite " + t.id);
            helper.assertTrue(t.boss.isEmpty() || Bosses.byId(t.boss) != null, t.id + " pide un jefe que no existe");
        }
        for (Honor h : Honor.values()) {
            keys.add(h.id);
            if (h.price == 0) keys.add(h.id + ".how");
            helper.assertTrue(ids.add(h.id), "Se repite " + h.id);
        }
        for (String lang : new String[] {"es_es", "en_us"}) {
            try (var in = NamelessTests.class.getResourceAsStream("/assets/myhunterxh/lang/" + lang + ".json")) {
                JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (String k : keys) if (!all.has("nameless.myhunterxh." + k)) helper.fail(lang + ": falta nameless.myhunterxh." + k);
                for (var boss : Bosses.ordered()) if (!all.has("block.myhunterxh.trophy_" + boss.id())) helper.fail(lang + ": falta el trofeo de " + boss.id());
            } catch (java.io.IOException e) {
                helper.fail(lang + ": " + e);
            }
        }
        helper.succeed();
    }
}
