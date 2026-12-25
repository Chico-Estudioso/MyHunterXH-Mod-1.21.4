package com.myhunterxh.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.skills.AuraActivation;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.EnHandler;
import com.myhunterxh.nen.technique.GyoHandler;
import com.myhunterxh.nen.technique.KenHandler;
import com.myhunterxh.nen.technique.KoHandler;
import com.myhunterxh.nen.technique.RenHandler;
import com.myhunterxh.nen.technique.RyuHandler;
import com.myhunterxh.nen.technique.TenHandler;
import com.myhunterxh.nen.technique.ZetsuHandler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/** Los sonidos propios: que no falte ningún archivo ni ningún texto, y que cada cosa suene a lo suyo. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SoundTests {

    private static final String FLOOR = "test_floor";
    private static final String ASSETS = "/assets/" + MyHunterXH.MOD_ID + "/";

    private SoundTests() {}

    /** Un sonido sin archivo no da error al jugar: simplemente no se oye. Por eso se mira aquí. */
    @GameTest(template = FLOOR)
    public static void everySoundIsComplete(GameTestHelper helper) throws IOException {
        JsonObject events = json("sounds.json"), es = json("lang/es_es.json"), en = json("lang/en_us.json");
        List<String> wrong = new ArrayList<>();
        Set<String> registered = new TreeSet<>();
        for (var holder : ModSounds.SOUNDS.getEntries()) {
            String id = holder.getId().getPath();
            registered.add(id);
            if (!events.has(id)) {
                wrong.add(id + " no está en sounds.json");
                continue;
            }
            JsonObject event = events.getAsJsonObject(id);
            String subtitle = event.has("subtitle") ? event.get("subtitle").getAsString() : "";
            if (!es.has(subtitle) || !en.has(subtitle)) wrong.add(id + " sin subtítulo");
            for (JsonElement sound : event.getAsJsonArray("sounds")) {
                String name = sound.isJsonObject() ? sound.getAsJsonObject().get("name").getAsString() : sound.getAsString();
                String problem = problem(name.substring(name.indexOf(':') + 1));
                if (problem != null) wrong.add(id + ": " + name + " " + problem);
            }
        }
        for (String id : events.keySet()) if (!registered.contains(id)) wrong.add(id + " está en sounds.json y no en ModSounds");
        if (!wrong.isEmpty()) helper.fail("Sonidos incompletos: " + wrong);
        helper.succeed();
    }

    /** Qué le pasa al archivo, o null si está bien. En estéreo sonaría igual de fuerte desde cualquier sitio. */
    private static String problem(String name) throws IOException {
        try (var in = SoundTests.class.getResourceAsStream(ASSETS + "sounds/" + name + ".ogg")) {
            if (in == null) return "no existe";
            byte[] head = in.readNBytes(40);
            if (head.length < 40 || !new String(head, 0, 4, StandardCharsets.US_ASCII).equals("OggS")
                    || !new String(head, 29, 6, StandardCharsets.US_ASCII).equals("vorbis")) return "no es un Ogg Vorbis";
            return head[39] == 1 ? null : "no está en mono";
        }
    }

    /** Cada postura suena a lo suyo al entrar y al salir. */
    @GameTest(template = FLOOR)
    public static void stancesSoundLikeThemselves(GameTestHelper helper) {
        Player p = helper.makeMockPlayer(GameType.SURVIVAL);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setHunterXP(NenProgression.xpForLevel(60));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());

        expect(helper, "encender el aura", "nen.aura.activate", () -> AuraActivation.toggle(p, cap));
        expect(helper, "apagar el aura", "nen.aura.deactivate", () -> AuraActivation.toggle(p, cap));
        expect(helper, "Ten", "nen.ten.activate", () -> TenHandler.activate(p, cap));
        expect(helper, "Ren", "nen.ren.activate", () -> RenHandler.toggle(p, cap));
        expect(helper, "soltar el Ren", "nen.stance.off", () -> RenHandler.toggle(p, cap));
        expect(helper, "Ken", "nen.ken.activate", () -> KenHandler.activate(p, cap));
        expect(helper, "soltar el Ken", "nen.stance.off", () -> KenHandler.deactivate(p, cap));
        expect(helper, "Ryu", "nen.ryu.activate", () -> RyuHandler.activate(p, cap));
        expect(helper, "En", "nen.en", () -> EnHandler.activate(p, cap));
        expect(helper, "Gyo", "nen.gyo", () -> GyoHandler.activate(p, cap));
        expect(helper, "Zetsu", "nen.zetsu.activate", () -> ZetsuHandler.activate(p, cap));
        expect(helper, "salir del Zetsu", "nen.aura.activate", () -> ZetsuHandler.deactivate(p, cap));
        expect(helper, "Ko", "nen.ko.ready", () -> KoHandler.activate(p, cap));
        expect(helper, "dar con el Ko", "nen.ko.hit", () -> KoHandler.strike(p, cap));
        expect(helper, "quedarse sin aura", "nen.collapse", () -> NenCombat.triggerCollapse(p, cap));
        for (HatsuTechnique t : HatsuRegistry.all()) {
            String want = "hatsu.cast." + t.type().getSerialName(), got = ModSounds.cast(t.type()).getLocation().getPath();
            if (!want.equals(got)) helper.fail(t.id() + " suena a " + got + " y tocaba " + want);
        }
        helper.succeed();
    }

    private static void expect(GameTestHelper helper, String what, String sound, Runnable action) {
        List<String> heard = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> ear = e -> {
            if (e.getSound() != null) heard.add(e.getSound().value().getLocation().getPath());
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, PlayLevelSoundEvent.AtPosition.class, ear);
        try {
            action.run();
        } finally {
            NeoForge.EVENT_BUS.unregister(ear);
        }
        if (!heard.contains(sound)) helper.fail(what + ": se oye " + heard + " y tocaba " + sound);
    }

    private static JsonObject json(String path) throws IOException {
        try (var in = SoundTests.class.getResourceAsStream(ASSETS + path)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
