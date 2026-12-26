package com.myhunterxh.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.Rebirth;
import com.myhunterxh.story.Speaker;
import com.myhunterxh.story.Speech;
import com.myhunterxh.story.SpeechLog;
import com.myhunterxh.story.StoryDialogue;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Quien habla en la historia: que cada voz tenga su sitio, que llame quien no está y que no se pierda nada de lo dicho. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpeechTests {

    private static final String FLOOR = "test_floor", NETERO = "§6[Netero] §f";
    private static final Pattern NAME = Pattern.compile("§.\\[([^\\]\\p{Cntrl}]{1,40})\\]");
    /** Donde se escriben las frases de la historia. */
    private static final List<String> TOLD = List.of("story", "expedition", "exam", "phone", "mentor");
    /** Avisos del juego que llevan corchetes y no son nadie. */
    private static final Set<String> NOBODY = Set.of("GPS", "Intel");

    private SpeechTests() {}

    private static ServerPlayer hunter(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        p.setPos(helper.absoluteVec(new Vec3(3.5, 2, 2.5)));
        NenCapabilityProvider.get(p).setNenUnlocked(true);
        return p;
    }

    /** Se leen los nombres del propio código: quien se añada a la historia y no a {@link Speaker} saldría sin cara y sin avisar. */
    @GameTest(template = FLOOR)
    public static void everyVoiceHasItsPlace(GameTestHelper helper) throws IOException {
        Set<String> found = new TreeSet<>(), missing = new TreeSet<>();
        for (String from : TOLD) {
            Path root = ModList.get().getModFileById(MyHunterXH.MOD_ID).getFile().findResource("com", "myhunterxh", from);
            try (Stream<Path> all = Files.walk(root)) {
                for (Path each : all.filter(f -> f.toString().endsWith(".class")).toList()) {
                    Matcher m = NAME.matcher(new String(Files.readAllBytes(each), StandardCharsets.UTF_8));
                    while (m.find()) found.add(m.group(1));
                }
            }
        }
        for (String lang : new String[] {"es_es", "en_us"}) {
            try (var in = new InputStreamReader(SpeechTests.class.getResourceAsStream("/assets/myhunterxh/lang/" + lang + ".json"), StandardCharsets.UTF_8)) {
                JsonObject texts = JsonParser.parseReader(in).getAsJsonObject();
                for (Map.Entry<String, JsonElement> e : texts.entrySet()) {
                    if (!e.getKey().startsWith("tutorial.") && !e.getKey().startsWith("expedition.")) continue;
                    Matcher m = NAME.matcher(e.getValue().getAsString());
                    if (m.lookingAt()) found.add(m.group(1));
                }
            }
        }
        if (found.size() < 15) helper.fail("Casi no se encuentran voces en el código: " + found);
        for (String name : found) if (!NOBODY.contains(name) && !Speaker.isKnown(name)) missing.add(name);
        if (!missing.isEmpty()) helper.fail("Hablan en la historia y no están en Speaker: " + missing);
        for (String name : found) {
            String face = Speaker.of("§f[" + name + "] §fHola.").face();
            if (!face.isEmpty() && !BuiltInRegistries.ENTITY_TYPE.containsKey(MyHunterXH.id(face))) helper.fail(name + " lleva la cara de " + face + ", que no existe");
        }
        for (Teacher t : Teacher.values()) {
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(MyHunterXH.id(Speaker.of(t).face()))) helper.fail("No existe la cara de " + t.id);
        }
        helper.succeed();
    }

    /** El nombre, el color y lo que dice salen de la línea. Lo que no lleva nombre es una acotación. */
    @GameTest(template = FLOOR)
    public static void aLineSaysWhoSpeaks(GameTestHelper helper) {
        Speaker netero = Speaker.of(NETERO + "Hola, §ctú§f.");
        if (!netero.name().equals("Netero") || !netero.phone() || !netero.face().equals("netero") || netero.color() != 0xF0B040) helper.fail("Netero sale como " + netero);
        if (!Speaker.words(NETERO + "Hola, §ctú§f.").equals("Hola, §ctú§f.")) helper.fail("Se pierde parte de la frase: " + Speaker.words(NETERO + "Hola, §ctú§f."));
        if (Speaker.of("§8§o(Se levanta.)").kind() != Speaker.Kind.SCENE || !Speaker.words("§8§o(Se levanta.)").equals("(Se levanta.)")) helper.fail("La acotación no se reconoce");
        if (Speaker.of("§8[Objetivo] §rVe a [algún sitio].").kind() != Speaker.Kind.NEXT) helper.fail("Lo que toca no se reconoce");
        if (Speech.readingTicks("Ya.") < 30 || Speech.readingTicks("a".repeat(150)) <= Speech.readingTicks("a".repeat(60))) helper.fail("Las frases largas no tardan más en leerse");
        helper.succeed();
    }

    /** Suena una vez por conversación, y nunca si lo tienes delante o si aún no tienes Teléfono. */
    @GameTest(template = FLOOR, batch = "llamadas")
    public static void whoIsNotHereCalls(GameTestHelper helper) {
        ServerPlayer p = hunter(helper);
        Speaker netero = Speaker.of(NETERO);
        if (!Speech.isCall(p, netero)) helper.fail("Netero no está y no llama");
        if (Speech.isCall(p, Speaker.of("§c[Meruem] §fHola."))) helper.fail("Meruem llama por teléfono");
        int plain = Speech.readingTicks("Hola."), first = Speech.tell(p, NETERO + "Hola."), second = Speech.tell(p, NETERO + "Otra vez.");
        if (first != plain + Speech.RING) helper.fail("La primera frase no suena: " + first);
        if (second != plain) helper.fail("Vuelve a sonar en mitad de la conversación: " + second);
        LivingEntity him = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.get(MyHunterXH.id("netero")).create(helper.getLevel());
        him.moveTo(p.getX() + 2, p.getY(), p.getZ(), 0, 0);
        helper.getLevel().addFreshEntity(him);
        if (Speech.isCall(p, netero)) helper.fail("Netero llama a quien tiene delante");
        him.discard();
        NenCapabilityProvider.get(p).setNenUnlocked(false);
        if (Speech.isCall(p, netero)) helper.fail("Llaman a quien aún no tiene Teléfono");
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** Lo dicho se guarda en orden, sin repetirse ni crecer sin fin, y aguanta guardar la partida y renacer. */
    @GameTest(template = FLOOR)
    public static void whatWasSaidIsKept(GameTestHelper helper) {
        ServerPlayer p = hunter(helper);
        INenCapability cap = NenCapabilityProvider.get(p);
        for (int i = 0; i < SpeechLog.MOST + 5; i++) Speech.tell(p, NETERO + "Frase " + i);
        Speech.tell(p, NETERO + "Frase 20");
        Speech.tell(p, Speaker.of(Teacher.KILLUA), Component.translatable("mentor.myhunterxh.says", Teacher.KILLUA.display(), "Hola."));
        List<SpeechLog.Entry> all = cap.speech().entries();
        if (all.size() != SpeechLog.MOST) helper.fail("Se guardan " + all.size() + " frases");
        if (!all.getLast().face().equals("killua") || !all.get(all.size() - 2).text().contains("Frase 20")) helper.fail("No quedan en orden: " + all.subList(all.size() - 3, all.size()));
        if (all.stream().filter(e -> e.text().contains("Frase 20")).count() != 1) helper.fail("La misma frase sale dos veces");
        NenCapability loaded = new NenCapability();
        loaded.deserializeNBT(p.registryAccess(), ((NenCapability) cap).serializeNBT(p.registryAccess()));
        if (!loaded.speech().entries().equals(all)) helper.fail("Se pierde al guardar la partida");
        if (!Rebirth.kept().contains("speech")) helper.fail("Se pierde al renacer");
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** Quien va pasando de frase las oye todas, en orden, y al acabar ocurre lo que tenía que ocurrir. */
    @GameTest(template = FLOOR, timeoutTicks = 60)
    public static void hurryingSkipsNothing(GameTestHelper helper) {
        ServerPlayer p = hunter(helper);
        boolean[] done = {false};
        StoryDialogue.play(p, List.of(NETERO + "Una frase larga de las que cuesta un rato leer.", NETERO + "Otra igual de larga, que tampoco se lee en un momento.",
                NETERO + "Y la última, que no debería perderse por ir deprisa."), who -> done[0] = true);
        helper.onEachTick(() -> Speech.hurry(p));
        helper.succeedWhen(() -> {
            if (!done[0]) helper.fail("Aún no ha acabado");
            List<SpeechLog.Entry> all = NenCapabilityProvider.get(p).speech().entries();
            if (all.size() != 3 || !all.get(0).text().contains("Una frase") || !all.get(2).text().contains("Y la última")) helper.fail("Se ha saltado algo: " + all);
            p.server.getPlayerList().remove(p);
        });
    }
}
