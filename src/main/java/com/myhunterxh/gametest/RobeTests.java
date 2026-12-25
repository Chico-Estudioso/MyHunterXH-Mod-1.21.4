package com.myhunterxh.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.Rebirth;
import com.myhunterxh.network.SaveRobePacket;
import com.myhunterxh.robe.RobeCut;
import com.myhunterxh.robe.RobeDesign;
import com.myhunterxh.robe.RobeDraft;
import com.myhunterxh.robe.RobeExtra;
import com.myhunterxh.robe.RobeMotif;
import com.myhunterxh.robe.RobePalette;
import com.myhunterxh.robe.RobePattern;
import com.myhunterxh.robe.RobeState;
import com.myhunterxh.robe.RobeZone;
import com.myhunterxh.robe.Robes;
import com.myhunterxh.robe.Sticker;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** La túnica: que lo pintado no se pierda, que se cosa donde toca y que nadie lleve una pegatina que no se ha ganado. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RobeTests {

    private static final String FLOOR = "test_floor";
    private static final byte RED = RobePalette.pixel(1, 2), BLUE = RobePalette.pixel(6, 2);
    private static final int RED_ARGB = 0xFF000000 | RobePalette.color(RED), CLOTH = 0xFF000000 | RobePalette.CLOTH;

    private RobeTests() {}

    private static RobeDraft blank() { return new RobeDraft(RobeDesign.BLANK); }

    /** Las herramientas hacen lo que dicen, y deshacer deja la tela como estaba. */
    @GameTest(template = FLOOR)
    public static void paintingTools(GameTestHelper helper) {
        RobeDraft d = blank();
        d.mark();
        d.dab(RobeZone.BODY, 10, 5, 1, RED, true, false);
        if (d.get(RobeZone.BODY, 10, 5) != RED || d.get(RobeZone.BODY, 21, 5) != RED) helper.fail("El espejo no pinta al otro lado del pecho");
        d.mark();
        d.dab(RobeZone.RIGHT_SLEEVE, 2, 3, 1, RED, false, true); // por fuera de la derecha
        if (d.get(RobeZone.LEFT_SLEEVE, 21, 3) != RED) helper.fail("La otra manga no se pinta por fuera");
        d.undo();
        d.undo();
        if (!d.design().equals(RobeDesign.BLANK) || d.canUndo() || !d.canRedo()) helper.fail("Deshacer dos veces no deja la túnica en blanco");
        d.redo();
        if (d.get(RobeZone.BODY, 10, 5) != RED) helper.fail("Rehacer no devuelve el trazo");
        // El cubo no salta una línea cerrada, y sí da la vuelta al cuerpo.
        d = blank();
        d.stroke(RobeZone.BODY, 0, 10, 47, 10, 1, RED, false, false);
        d.fill(RobeZone.BODY, 5, 3, BLUE, false, false);
        if (d.get(RobeZone.BODY, 40, 9) != BLUE || d.get(RobeZone.BODY, 40, 10) != RED || d.get(RobeZone.BODY, 40, 11) != 0) helper.fail("El cubo se sale de la línea");
        for (RobeMotif m : RobeMotif.values()) {
            d.apply(m, BLUE, RED);
            int drawn = 0;
            for (byte b : d.design().pixels()) if (b == RED) drawn++;
            if (m == RobeMotif.LISA ? drawn != 0 : drawn < 300 || drawn > RobeZone.TOTAL / 2 + 400) helper.fail(m + " pinta " + drawn + " píxeles de " + RobeZone.TOTAL);
        }
        helper.succeed();
    }

    /** Cada píxel pintado sale en su sitio del cuerpo, sin costura rota entre el torso y la falda. */
    @GameTest(template = FLOOR)
    public static void sewnWherePainted(GameTestHelper helper) {
        RobeDraft d = blank();
        d.setCut(RobeCut.EYES);
        d.dab(RobeZone.BODY, 8, 0, 1, RED, false, false);    // delante, arriba, su derecha
        d.dab(RobeZone.BODY, 15, 24, 1, RED, false, false);  // delante, centro, lo primero de la falda: pierna derecha
        d.dab(RobeZone.BODY, 16, 45, 1, RED, false, false);  // delante, centro, el bajo: pierna izquierda
        d.dab(RobeZone.BODY, 47, 30, 1, RED, false, false);  // la espalda pegada al costado derecho
        d.dab(RobeZone.LEFT_SLEEVE, 8, 21, 1, RED, false, false);
        int[] cloth = RobePattern.sew(d.design(), s -> null);
        expect(helper, cloth, RobePattern.TORSO_X + 8, RobePattern.TORSO_Y + 8, RED_ARGB, "el hombro");
        expect(helper, cloth, RobePattern.SKIRT_R_X + 15, RobePattern.SKIRT_R_Y + 8, RED_ARGB, "la falda por la derecha");
        expect(helper, cloth, RobePattern.SKIRT_L_X + 8, RobePattern.SKIRT_L_Y + 8 + 21, RED_ARGB, "el bajo por la izquierda");
        expect(helper, cloth, RobePattern.SKIRT_R_X + 31, RobePattern.SKIRT_R_Y + 8 + 6, RED_ARGB, "la espalda");
        expect(helper, cloth, RobePattern.SLEEVE_L_X + 8, RobePattern.SLEEVE_L_Y + 8 + 21, RED_ARGB, "el puño");
        // La capucha: los ojos al aire con la cerrada, la cara con la abierta, y nada sin ella.
        int fx = RobePattern.HOOD_X + 16, fy = RobePattern.HOOD_Y + 16;
        expect(helper, cloth, fx + 5, fy + 8, 0, "los ojos");
        expect(helper, cloth, fx + 5, fy + 13, CLOTH, "la boca tapada");
        d.setCut(RobeCut.FACE);
        cloth = RobePattern.sew(d.design(), s -> null);
        expect(helper, cloth, fx + 5, fy + 13, 0, "la boca descubierta");
        expect(helper, cloth, fx, fy + 13, CLOTH, "el borde de la capucha");
        d.setCut(RobeCut.HAIR);
        d.setCollar(false);
        cloth = RobePattern.sew(d.design(), s -> null);
        expect(helper, cloth, fx, fy + 13, 0, "sin capucha");
        expect(helper, cloth, RobePattern.COLLAR_X + 30, RobePattern.COLLAR_Y + 21, 0, "sin cuello");
        // Una pegatina a caballo del costado da la vuelta.
        int[] solid = new int[Sticker.SIZE * Sticker.SIZE];
        java.util.Arrays.fill(solid, 0xFF00FF00);
        d.stick(Sticker.HISOKA, 44, 0);
        int[] body = RobePattern.paint(d.design(), RobeZone.BODY, s -> solid);
        if (body[47] != 0xFF00FF00 || body[0] != 0xFF00FF00 || body[7] != 0xFF00FF00 || body[8] == 0xFF00FF00) helper.fail("La pegatina no da la vuelta por el costado");
        helper.succeed();
    }

    private static void expect(GameTestHelper helper, int[] cloth, int x, int y, int color, String what) {
        int got = cloth[y * RobePattern.SIZE + x];
        if (got != color) helper.fail("En " + what + " sale " + Integer.toHexString(got) + " y no " + Integer.toHexString(color));
    }

    /** El diseño pasa entero por el guardado y por renacer, y ocupa poco aunque se pinte al azar. */
    @GameTest(template = FLOOR)
    public static void designSurvivesEverything(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        NenCapability cap = new NenCapability();
        RobeState robe = cap.robe();
        robe.give();
        robe.earn(Sticker.CLAN);
        robe.earn(Sticker.PAP);
        RobeDraft d = blank();
        d.apply(RobeMotif.NUBES, (byte) 0, RED);
        d.setCut(RobeCut.EYES);
        d.stick(Sticker.CLAN, 34, 4);
        d.stick(Sticker.PAP, 10, 6);
        robe.setDesign(d.design());
        robe.hide(Set.of(RobeExtra.HELMET, RobeExtra.CAPE));
        CompoundTag full = cap.serializeNBT(registries);
        NenCapability read = new NenCapability(), died = new NenCapability(), again = new NenCapability();
        read.deserializeNBT(registries, full);
        died.copyFrom(cap);
        again.deserializeNBT(registries, Rebirth.reborn(full, "", 0.5, registries));
        for (NenCapability after : List.of(read, died, again)) {
            RobeState r = after.robe();
            if (!r.isWorn() || !r.design().equals(d.design()) || !r.earned().equals(robe.earned()) || !r.hidden().equals(robe.hidden())) {
                helper.fail("La túnica no sobrevive a " + (after == read ? "guardar" : after == died ? "morir" : "renacer"));
            }
        }
        int plain = robe.look().getCompound("design").getByteArray("pixels").length;
        Random random = new Random(7);
        for (RobeZone z : RobeZone.values()) {
            for (int y = 0; y < z.h; y++) for (int x = 0; x < z.w; x++) d.dab(z, x, y, 1, (byte) random.nextInt(RobePalette.COUNT + 1), false, false);
        }
        int noisy = d.design().save().getByteArray("pixels").length;
        if (plain > 700 || noisy > 6000) helper.fail("Ocupa demasiado: " + plain + " bytes con un motivo, " + noisy + " al azar");
        if (!RobeDesign.load(d.design().save()).equals(d.design())) helper.fail("Un diseño al azar no vuelve igual");
        MyHunterXH.LOGGER.info("TUNICA {} bytes con nubes, {} al azar", plain, noisy);
        helper.succeed();
    }

    /** El servidor no se fía: ni pegatinas sin ganar, ni más de tres, ni túnica sin tenerla. */
    @GameTest(template = FLOOR)
    public static void nothingUnearned(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        INenCapability cap = NenCapabilityProvider.get(p);
        RobeState robe = cap.robe();
        RobeDraft d = blank();
        d.dab(RobeZone.BODY, 10, 10, 3, RED, false, false);
        for (Sticker s : List.of(Sticker.ILLUMI, Sticker.MERUEM, Sticker.ZOBAE)) if (!d.stick(s, 10, 6)) helper.fail("No caben tres pegatinas");
        if (d.stick(Sticker.ALFA, 10, 6)) helper.fail("Caben cuatro pegatinas");
        Robes.save(p, SaveRobePacket.of(d.design(), true, true, Set.of(RobeExtra.BOOTS)));
        if (robe.isOwned() || robe.isWorn() || !robe.design().equals(RobeDesign.BLANK)) helper.fail("Se puede pintar una túnica que no se tiene");
        if (!robe.uniform().isEmpty()) helper.fail("El clan se viste con una túnica que no existe");
        if (!robe.hides(RobeExtra.BOOTS)) helper.fail("Esconder las botas no debería necesitar la túnica");

        cap.markBossDefeated("illumi");
        if (!Robes.give(p) || Robes.give(p)) helper.fail("La túnica se da una vez, y solo una");
        if (!robe.earned().equals(EnumSet.of(Sticker.ILLUMI))) helper.fail("Con Illumi vencido se tienen " + robe.earned());
        Robes.save(p, SaveRobePacket.of(d.design(), true, false, Set.of()));
        if (robe.design().stickers().size() != 1 || robe.design().stickers().getFirst().sticker() != Sticker.ILLUMI) helper.fail("Se cuelan pegatinas sin ganar: " + robe.design().stickers());
        if (robe.design().pixels()[RobeZone.BODY.at(10, 10)] != RED) helper.fail("No se guarda lo pintado");

        // El clan: solo si se pide, con lo mismo pintado y sin las pegatinas, que son de quien las gana.
        if (!robe.uniform().isEmpty()) helper.fail("El clan se pone la túnica sin que se lo pidan");
        Robes.save(p, SaveRobePacket.of(d.design(), true, true, Set.of()));
        RobeDesign uniform = RobeDesign.load(robe.uniform());
        if (!uniform.stickers().isEmpty() || uniform.pixels()[RobeZone.BODY.at(10, 10)] != RED) helper.fail("El uniforme del clan no es la túnica sin pegatinas");
        if (robe.uniform() != robe.uniform()) helper.fail("El uniforme se vuelve a cortar cada vez que se mira");
        RobeState later = new RobeState();
        later.copyFrom(robe);
        if (!later.isShared()) helper.fail("Al morir se olvida que el clan lleva la túnica");

        // Lo que llegue estropeado no rompe nada.
        CompoundTag junk = d.design().save();
        junk.putByteArray("pixels", new byte[] {1, 2, 3, 4});
        junk.putString("cut", "NADA");
        RobeDesign read = RobeDesign.load(junk);
        if (read.pixels().length != RobeZone.TOTAL || read.cut() != RobeCut.HAIR) helper.fail("Un diseño estropeado se lee mal");
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** Cada pegatina tiene su dibujo y sus textos. */
    @GameTest(template = FLOOR)
    public static void everyStickerIsDrawn(GameTestHelper helper) {
        int n = Sticker.values().length, size = Sticker.SIZE;
        try (var in = RobeTests.class.getResourceAsStream("/assets/" + MyHunterXH.MOD_ID + "/textures/gui/robe_stickers.png")) {
            BufferedImage image = ImageIO.read(in);
            if (image.getWidth() != n * size || image.getHeight() != size) helper.fail("robe_stickers.png mide " + image.getWidth() + "×" + image.getHeight() + " para " + n + " pegatinas");
            for (Sticker s : Sticker.values()) {
                int painted = 0;
                for (int i = 0; i < size * size; i++) if (image.getRGB(s.ordinal() * size + i % size, i / size) >>> 24 > 127) painted++;
                if (painted < 20) helper.fail("La pegatina " + s + " está vacía");
            }
            for (String lang : List.of("es_es", "en_us")) {
                try (var text = RobeTests.class.getResourceAsStream("/assets/" + MyHunterXH.MOD_ID + "/lang/" + lang + ".json")) {
                    JsonObject json = JsonParser.parseReader(new InputStreamReader(text, StandardCharsets.UTF_8)).getAsJsonObject();
                    for (Sticker s : Sticker.values()) if (!json.has(s.key()) || !json.has(s.key() + ".how")) helper.fail("A " + s + " le faltan textos en " + lang);
                }
            }
        } catch (java.io.IOException e) {
            helper.fail("No se puede leer el dibujo de las pegatinas: " + e);
        }
        helper.succeed();
    }
}
