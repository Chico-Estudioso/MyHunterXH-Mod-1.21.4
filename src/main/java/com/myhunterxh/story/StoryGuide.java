package com.myhunterxh.story;

import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.expedition.ActFour;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.expedition.ExpeditionState;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.phone.GonStory;
import com.myhunterxh.prestige.Offering;
import com.myhunterxh.prestige.PrestigeState;
import com.myhunterxh.story.underworld.UnderworldChapter;
import com.myhunterxh.story.underworld.UnderworldEnding;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Locale;

/**
 * Qué toca hacer ahora, en cualquier punto de la historia. Lo enseña el Teléfono y, cuando cambia, se avisa por chat:
 * antes solo lo sabía quien se acordara de llamar a Gon.
 */
public final class StoryGuide {

    /** Paso actual. La clave cambia cuando cambia lo que hay que hacer; el texto puede llevar cuentas. */
    public record Step(String key, int color, String title, String text) {}

    private static final int EXAM = 0xFF6FCF6F, UNDERWORLD = 0xFFE0263C, ISLAND = 0xFF44D6A8, PALACE = 0xFFF2EAD0, CONTINENT = 0xFFE0A95C;
    private static final String WAITING = "_rango";
    private static final String SEEN = "myhunterxh_story_step";

    private StoryGuide() {}

    public static Step current(INenCapability cap) {
        Step now = step(cap);
        if (Districts.needsName(cap) && !cap.innate().mustChoose()) {
            int have = cap.expedition().outerBreaths();
            return new Step(now.key, CONTINENT, ActFour.knowsName(cap) ? "Cuarto acto · Un nombre para el Primero" : "Cuarto acto · Los que se quedaron " + have + "/" + Realm.outer().length,
                    now.key.startsWith("a6_") ? now.text : now.title + ". " + now.text);
        }
        // En el tercer acto se va siempre a lo mismo: los cinco Alientos y volver a renacer. Que no se pierda de vista.
        if (!Districts.needsBreaths(cap) || cap.innate().mustChoose()) return now;
        String text = now.key.startsWith("a5_") ? now.text : now.title + ". " + now.text;
        // Mientras dura el voto, lo que hay que saber es con qué se cuenta.
        return new Step(now.key, CONTINENT, cap.expedition().vow().isSworn() ? "Tercer acto · Tu voto: solo Hatsus del Creador"
                : "Tercer acto · Alientos " + cap.expedition().breaths() + "/" + Districts.BREATHS, text);
    }

    private static Step step(INenCapability cap) {
        if (cap.innate().mustChoose()) return palace(cap);
        UnderworldChapter chapter = UnderworldChapter.of(cap);
        if (chapter == null) return firstArc(cap);
        if (chapter != UnderworldChapter.FIN) {
            return new Step("a2_" + chapter.id() + (chapter.rankReached(cap) ? "" : WAITING), UNDERWORLD,
                    "Capítulo " + chapter.number() + "/" + UnderworldChapter.COUNT + " · " + chapter.title, chapter.objective(cap));
        }
        if (UnderworldEnding.of(cap) == null) {
            return new Step("a2_final", UNDERWORLD, "Las mafias y el talismán · la decisión", chapter.objective(cap));
        }
        return island(cap);
    }

    private static Step firstArc(INenCapability cap) {
        if (!cap.isNenUnlocked()) return first("examen", "Busca un Puesto del Examinador y habla con él.");
        if (cap.getNenType() == NenType.UNKNOWN) {
            return first("copa", "Usa la Copa con Hoja: el agua te dirá cuál es tu tipo de Nen.");
        }
        if (cap.getStoryStage() >= NenConfig.COMMON.phoneNeteroStoryStage.get()) {
            int needed = HunterRank.STAR_1.getXpThreshold();
            return cap.getHunterRank().ordinal() < HunterRank.STAR_1.ordinal()
                    ? first("estrella", "Netero espera a que seas " + HunterRank.STAR_1.getDisplayName() + ": "
                            + cap.getHunterXP() + "/" + needed + " XP.")
                    : first("netero", "Llama a Netero: tiene un trabajo de verdad para ti.");
        }
        if (cap.getLearnedHatsu().isEmpty()) {
            Teacher t = Bonds.known(cap, MentorRank.PRINCIPIANTE).findFirst().orElse(null);
            return t == null ? first("hatsu", "Llama a Gon desde el Teléfono: conoce a alguien de tu tipo que puede enseñarte tu primer Hatsu.")
                    : first("maestro", "Llama a " + t.display().getString() + " para que venga. Pasa su prueba y te enseñará tu primer Hatsu.");
        }
        if (cap.getMissionsCompleted() == 0) {
            return first("mision", "Cumple un encargo del tablón o del Ordenador de Cazador.");
        }
        int level = GonStory.neteroReadyLevel();
        if (cap.getHunterLevel() < level) {
            return first("nivel", "Llega al nivel " + level + " (tienes " + cap.getHunterLevel()
                    + "). Las lecciones de tus instructores dan experiencia: dos al día.");
        }
        return first("gon", "Llama a Gon: quiere presentarte a alguien.");
    }

    private static Step first(String key, String text) {
        return new Step("a1_" + key, EXAM, "El Examen del Cazador", text);
    }

    /** Arco 4: del latido a la habilidad nata. Null si no toca: antes de Meruem, o ya renacido y elegido. */
    private static Step palace(INenCapability cap) {
        if (cap.innate().mustChoose()) {
            return new Step("a4_nata", PALACE, "El eco", "Queda una sola cosa dentro de ti. Elige tu habilidad nata en la Tarjeta de Cazador.");
        }
        if (cap.innate().isReborn() || !Bosses.allDefeated(cap)) return null;
        return new Step("a4_palacio", PALACE, "El Palacio",
                "El talismán tira de ti hacia el centro de la isla. Ve al Palacio, y ve con todo lo que tengas.");
    }

    /** Arcos 6 a 8: el fruto, la isla que recuerda, las Puertas y los seis distritos. Null si no le queda nada de eso. */
    private static Step continent(INenCapability cap) {
        if (!Districts.isActThree(cap)) return null;
        if (Districts.needsName(cap) && cap.expedition().isOpen()) return wall(cap);
        ExpeditionState s = cap.expedition();
        if (s.isSeedFound() && !s.hasLungs()) {
            return far("fruto", "Planta la semilla, riégala con tu aura (clic derecho) hasta que dé fruto y cómetelo. Sin él no se respira en el Continente.");
        }
        boolean goal = Districts.needsBreaths(cap);
        if (!Bosses.allDefeated(cap)) {
            if (!goal) return null;
            int done = (int) Bosses.ordered().stream().filter(b -> cap.hasDefeatedBoss(b.id())).count();
            return far("jefes", "Vuelve a Greed Island y vence a los siete jefes (" + done + "/" + Bosses.ordered().size()
                    + "). La isla te recuerda: son algo más duros que la última vez.");
        }
        if (!s.isOpen()) return far("palacio", "El mar se ha retirado. Ve al Palacio: el Primero te está esperando.");
        if (!goal) return null;
        Realm realm = Districts.current(s);
        if (realm == null) return far("renacer", "Tienes los cinco Alientos. Vuelve al Palacio y habla con el Primero: puedes renacer por tercera vez.");
        String name = Component.translatable(realm.key()).getString(), how = Component.translatable(Districts.answer(realm).key()).getString();
        if (!s.hasBeacon(Districts.beacon(realm))) {
            return far("faro_" + realm.id, realm == Realm.UMBRAL ? "Cruza las Puertas del Confín y llega al campamento de la expedición."
                    : "Entra en " + name + " y enciende su faro. Allí la presión se aguanta con " + how + ".");
        }
        int lit = Districts.sealsLit(s, realm);
        if (lit < Districts.SEALS) {
            return far("sellos_" + realm.id, "Enciende los sellos de " + name + " (" + lit + "/" + Districts.SEALS + "): quédate junto a cada uno con " + how + ".");
        }
        return far("guarida_" + realm.id, "La guarida de " + name + " está abierta. Pon la mano en el altar y aguanta el Aliento de "
                + Component.translatable("calamity.myhunterxh." + realm.calamity).getString() + ".");
    }

    /** Arcos 9 a 11: las tres puertas de la Segunda Muralla, los que se quedaron y el nombre del Primero. */
    private static Step wall(INenCapability cap) {
        ExpeditionState s = cap.expedition();
        if (ActFour.knowsName(cap)) {
            if (Bosses.allDefeated(cap)) return outer("nombre", "Ve al Palacio y dile al Primero cómo se llamaba. Eso vale por la ofrenda: puedes renacer por cuarta vez.");
            int done = (int) Bosses.ordered().stream().filter(b -> cap.hasDefeatedBoss(b.id())).count();
            return outer("jefes", "Sabes cómo se llamaba el Primero. Vence otra vez a los jefes de Greed Island (" + done + "/" + Bosses.ordered().size()
                    + ") para entrar en el Palacio y decírselo.");
        }
        if (cap.getHunterRank().ordinal() < HunterRank.STAR_1.ordinal()) {
            return outer("estrella", "Vuelve a ser " + HunterRank.STAR_1.getDisplayName() + " (" + cap.getHunterXP() + "/" + HunterRank.STAR_1.getXpThreshold()
                    + " XP): Netero tiene otra historia que contarte.");
        }
        Realm realm = Districts.now(cap);
        if (realm == null) return outer("cuenta", "Beyra te espera al borde de la Boca, en la Tierra Viva. Está terminando de contar.");
        String name = Component.translatable(realm.key()).getString();
        if (!s.hasDoor(realm)) {
            if (!SkillTree.KEN.isUnlocked(cap)) {
                return outer("subir", "Vuelve a subir hasta el nivel " + SkillTree.KEN.getRequiredLevel() + " (tienes " + cap.getHunterLevel()
                        + "): para contestar a las puertas de la Segunda Muralla hacen falta Ten, Ren, Zetsu y Ken.");
            }
            return outer("puerta_" + realm.id, "Ve a la puerta de " + name + ", en la Segunda Muralla. Pon la mano en ella, mira la serie de técnicas que enseña y repítela en el mismo orden.");
        }
        if (!s.hasBeacon(Districts.beacon(realm))) return outer("hoguera_" + realm.id, "Cruza el desfiladero y busca la hoguera de " + name + ". Allí no hay presión.");
        int have = Districts.sealsLit(s, realm);
        if (have < Districts.MEMORIES) {
            return outer("recuerdos_" + realm.id, "Busca a los que se quedaron en " + name + " (" + have + "/" + Districts.MEMORIES
                    + "). El mapa enseña la zona de cada uno, y el sonido va más deprisa cuanto más cerca estás.");
        }
        return outer("guarida_" + realm.id, "La guarida de " + name + " está abierta. Pon la mano en el altar y aguanta el Aliento de "
                + Component.translatable("calamity.myhunterxh." + realm.calamity).getString() + ".");
    }

    private static Step outer(String key, String text) { return new Step("a6_" + key, CONTINENT, "Los que se quedaron", text); }

    private static Step far(String key, String text) { return new Step("a5_" + key, CONTINENT, "El Continente Oscuro", text); }

    /** Segunda vuelta: hasta el nivel de antes, volver a subir; después, los jefes otra vez. */
    private static Step reborn(INenCapability cap) {
        int former = cap.innate().formerLevel();
        if (cap.getHunterLevel() < former) {
            return new Step("a4_subir", PALACE, "Volver a empezar", "Vuelve a tu nivel de antes (" + cap.getHunterLevel() + "/" + former
                    + "): hasta entonces aprendes más deprisa. Netero puede volver a presentarte a quien te enseñe.");
        }
        Grade asked = PrestigeState.asked(cap.innate());
        if (asked == null) {
            return cap.nameless().hasCompass() ? new Step("a4_sin_nombre", PALACE, "Lo que no tiene nombre",
                    "Ya no queda nada que terminar. Usa la Brújula sin Norte y mira hasta dónde llegas: hondura " + cap.nameless().best() + " por ahora.")
                    : new Step("a4_fin", PALACE, "Cinco veces cero",
                    "El Primero ya no te pide nada. Vuelve al nivel 100: lo que viene está más allá del mar, y todavía no tiene nombre.");
        }
        // La clave lleva el prestigio: cada vuelta avisa otra vez de lo mismo.
        String turn = "_" + cap.innate().rebirths(), title = "Prestigio " + cap.innate().rebirths() + " · la ofrenda";
        if (!Bosses.allDefeated(cap)) {
            int done = (int) Bosses.ordered().stream().filter(b -> cap.hasDefeatedBoss(b.id())).count();
            return new Step("a4_jefes" + turn, PALACE, title, "Los jefes de la isla vuelven a estar en pie (" + done + "/" + Bosses.ordered().size()
                    + "). Véncelos para volver al Palacio, y caza por el camino: el Primero querrá una pieza " + asked.name() + ".");
        }
        if (!Offering.hasRank(cap)) {
            return new Step("a4_rango" + turn, PALACE, title, "El Primero solo mira a quien ha llegado arriba. Vuelve a ser " + Offering.rank(cap).getDisplayName()
                    + ": " + cap.getHunterXP() + "/" + Offering.rank(cap).getXpThreshold() + " XP.");
        }
        return new Step("a4_ofrenda" + turn, PALACE, title, "Lleva al Palacio una pieza " + asked.name()
                + " o mejor, de una especie que el Primero no haya visto. Si se la ofreces, vuelves a empezar.");
    }

    private static Step island(INenCapability cap) {
        Step palace = palace(cap);
        if (palace != null) return palace;
        Step far = continent(cap);
        if (far != null) return far;
        if (cap.innate().isReborn()) return reborn(cap);
        if (cap.getIslandAnswer().isEmpty() && Bosses.ordered().stream().noneMatch(b -> cap.hasDefeatedBoss(b.id()))) {
            return new Step("a3_llave", ISLAND, "Greed Island", "Usa la Llave de la Pórpora para entrar en la isla.");
        }
        BossDef boss = Bosses.firstUndefeated(cap);
        int done = (int) Bosses.ordered().stream().filter(b -> cap.hasDefeatedBoss(b.id())).count();
        String title = "Greed Island · " + done + "/" + Bosses.ordered().size() + " jefes";
        return new Step("a3_" + boss.id(), ISLAND, title, "Entrena en las zonas abiertas y vence a "
                + boss.type().get().getDescription().getString()
                + ": fabrica su carta, guárdala en el Libro de Cartas y úsala desde él.");
    }

    /** Una vez por segundo: avisa si toca algo nuevo. Quien eligió ir por su cuenta no recibe avisos del primer arco. */
    public static void check(ServerPlayer p, INenCapability cap) {
        if (!cap.isNenUnlocked() || StoryDialogue.isPlaying(p) || StoryEncounters.isFighting(p)) return;
        Step now = current(cap);
        var saved = p.getPersistentData().getCompound(ServerPlayer.PERSISTED_NBT_TAG);
        String before = saved.getString(SEEN);
        if (now.key.equals(before)) return;
        saved.putString(SEEN, now.key);
        p.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, saved);
        if (now.key.startsWith("a1_") && cap.getStoryStage() < 1) return;
        boolean call = now.key.equals("a1_gon") || now.key.equals("a1_netero");
        // El arco 2 ya anuncia sus capítulos: aquí solo falta avisar de que has llegado al rango que pedía uno.
        if (now.key.startsWith("a2_") && !before.equals(now.key + WAITING)) return;
        call |= now.key.startsWith("a2_");
        p.sendSystemMessage(Component.literal((call ? "§b[Teléfono] §f" : "§8[Objetivo] §f") + now.text));
        p.playNotifySound(call ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.7F, call ? 1.6F : 1.0F);
    }

    /** Para mandarlo al Teléfono en una sola cadena. */
    public static String encode(INenCapability cap) {
        Step s = current(cap);
        return String.format(Locale.ROOT, "%08X", s.color) + s.title + "\n" + s.text;
    }

    public static Step decode(String line) {
        int cut = line.indexOf('\n');
        if (cut < 8) return null;
        return new Step("", (int) Long.parseLong(line.substring(0, 8), 16), line.substring(8, cut), line.substring(cut + 1));
    }
}
