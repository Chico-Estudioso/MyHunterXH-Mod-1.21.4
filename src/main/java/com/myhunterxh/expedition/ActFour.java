package com.myhunterxh.expedition;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.hatsu.custom.Craft;
import com.myhunterxh.hatsu.custom.Teaching;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.ExpeditionSyncPacket;
import com.myhunterxh.story.StoryChoices;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import com.myhunterxh.story.palace.PalaceStory;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * La historia del cuarto acto: lo que cuenta Beyra al otro lado de la Segunda Muralla, qué se hace con su cuenta, el nombre del Primero y el
 * cuarto renacer. Todo se guarda antes de hablar. A quien ya hubiera renacido cuatro veces no se le pide nada: puede hacerlo cuando quiera.
 */
public final class ActFour {

    /** Cómo se llamaba el Primero. */
    private static final String IVEN = "Iven";
    /** A cuántos bloques de la Boca habla Beyra. */
    private static final double EDGE = 100;
    /** Ticks que tarda en volver a preguntar si se cierra la pregunta sin contestar. */
    private static final int AGAIN = 400;
    /** Ticks que pasan, como poco, entre una visita y la siguiente. */
    private static final int VISIT = 12_000;

    /** Hasta qué tick no se le vuelve a preguntar. */
    private static final Map<UUID, Integer> QUIET = new HashMap<>();

    private ActFour() {}

    static void forget(ServerPlayer p) { QUIET.remove(p.getUUID()); }

    static void forgetAll() { QUIET.clear(); }

    private static String netero(String line) { return "§6[Netero] §f" + line; }
    private static String voice(String line) { return "§7[Voz] §f" + line; }
    private static String beyra(String line) { return "§e[Beyra] §f" + line; }
    private static String first(String line) { return "§f[El Primero] " + line; }
    private static String scene(String line) { return "§8§o(" + line + ")"; }
    private static String goal(String line) { return "§8[Objetivo] §f" + line; }

    /** Cómo se llama el Primero para este jugador: desde que renace sabiendo su nombre, por él. */
    public static String host(INenCapability cap) { return cap.innate().rebirths() > Districts.ACT_FOUR && knowsName(cap) ? IVEN : "El Primero"; }

    /** Beyra ya le ha dicho cómo se llamaba. */
    public static boolean knowsName(INenCapability cap) { return cap.expedition().tally() != Tally.NONE; }

    // ── El aviso ──────────────────────────────────────────────────────────────

    /** Una vez por segundo. */
    static void check(ServerPlayer p, INenCapability cap) {
        ExpeditionState state = cap.expedition();
        if (!Districts.isActFour(cap) || !state.isOpen() || cap.innate().mustChoose() || state.hasSeen(ExpeditionState.SEEN_WALL)
                || cap.getHunterRank().ordinal() < HunterRank.STAR_1.ordinal() || StoryDialogue.isPlaying(p) || StoryEncounters.isFighting(p)) return;
        state.see(ExpeditionState.SEEN_WALL);
        ExpeditionSyncPacket.send(p);
        Expedition.title(p, Component.translatable("expedition.myhunterxh.act_four").withColor(0xFFC36B), Component.translatable("expedition.myhunterxh.act_four.name"));
        p.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.2F, 0.5F);
        StoryDialogue.play(p, List.of(
                netero("De aquella expedición volvieron tres. Siempre lo contamos así: volvieron tres. Nadie dice nunca el otro número."),
                netero("Hay una segunda muralla. Los que han llegado a tocarla dicen que al otro lado se oye a alguien contar."),
                goal("Ve a la §6Segunda Muralla§f, al final de la Tierra Roja, y pon la mano en la primera puerta. Llegas antes viajando desde un faro."),
                goal(Districts.needsName(cap) ? "Lo que encuentres detrás le vale al Primero por la ofrenda: es el camino para §erenacer por cuarta vez§f."
                        : "El Primero ya no te pide esto para nada. Ve cuando quieras.")));
    }

    // ── Las puertas ───────────────────────────────────────────────────────────

    /** Pone la mano en una puerta que le toca. La primera vez, Beyra habla antes de empezar. */
    static void knock(ServerPlayer p, INenCapability cap, Realm realm, BiConsumer<ServerPlayer, Realm> then) {
        int scene = ExpeditionState.SEEN_KNOCK << realm.order() - Realm.outer()[0].order();
        if (cap.expedition().hasSeen(scene)) {
            then.accept(p, realm);
            return;
        }
        cap.expedition().see(scene);
        StoryDialogue.play(p, switch (realm) {
            case FRAGUAS -> List.of(
                    scene("Pones la mano en la piedra. Está tibia. Al otro lado, alguien deja de contar."),
                    voice("Ciento cuarenta y... ¿Cuántos sois?"),
                    voice("Uno. Siempre viene uno. Nosotros éramos ciento cuarenta y nueve y tampoco bastó."),
                    voice("Esta puerta no la cerró el Continente. La cerré yo, por dentro, para que lo de aquí no saliera."),
                    voice("Si estás vivo de verdad, sabrás contestar. Repite conmigo."),
                    goal("La puerta te enseña una serie de §btécnicas§f. Espera a que acabe y póntelas en el mismo orden."));
            case MAR_COLGANTE -> List.of(
                    beyra("Los de ahí no te van a hacer daño. Solo miran. Es ella la que no deja de mirar."),
                    beyra("Repite. Esta vez son cuatro."));
            default -> List.of(
                    beyra("Esta la cerré la última. Y tardé, porque desde aquí se oye cantar."),
                    beyra("Cinco. Y no te sientes."));
        }, pl -> then.accept(pl, realm));
    }

    /** Ha contestado bien y ya está guardado. */
    static void onDoor(ServerPlayer p, INenCapability cap, Realm realm) {
        ExpeditionSyncPacket.send(p);
        Expedition.title(p, Component.translatable("expedition.myhunterxh.door.open").withColor(0xFFC36B), Component.translatable(realm.key()));
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 0.8F);
        Expedition.guideTo(p, Districts.beacon(realm));
        StoryDialogue.play(p, switch (realm) {
            case FRAGUAS -> List.of(
                    voice("Vivo, entonces. Qué raro. Entra."),
                    voice("Y si oyes martillazos, no te aprendas el ritmo."),
                    goal("Cruza el desfiladero y busca la §6hoguera§f. En las Fraguas la ceniza se pega a lo que repites: §bcambia de postura§f antes de que se haga costra."));
            case MAR_COLGANTE -> List.of(
                    beyra("Hay aire que sube. Deja que te suba. Yo tardé un año en dejar de agarrarme."),
                    goal("Las islas están en el aire. Métete en una §bcorriente§f, en el agua, y te sube a la suya. Lo que te mira se aguanta con el §bEn§f."));
            default -> List.of(
                    beyra("Aquí el suelo tiene corazón. Cuando lata, no estés haciendo nada."),
                    goal("El suelo late cada pocos segundos y avisa antes. En el latido, §bquieto§f. Entre uno y otro, haz lo que quieras."));
        });
    }

    // ── Los que se quedaron ───────────────────────────────────────────────────

    /** Ha encontrado un recuerdo. */
    static void onMemory(ServerPlayer p, INenCapability cap, Realm realm, int have) {
        if (realm != Realm.FRAGUAS || have != 1) return;
        StoryDialogue.play(p, List.of(
                scene("Es una chapa de latón. La ceniza se cae sola al tocarla."),
                beyra("Ahí hay alguien. No se mueren, ¿sabes? Pero se les va quedando todo por el camino. Lo primero, el nombre."),
                goal("Hay §esiete recuerdos§f por distrito. Con §ecinco§f se abre la guarida; con los siete, alguien los recuerda a todos.")));
    }

    /** Acaba de aguantar una de las tres. */
    static void onBreath(ServerPlayer p, INenCapability cap, Realm realm) {
        List<String> lines = new ArrayList<>(switch (realm) {
            case FRAGUAS -> List.of(
                    scene("El martillo se para. Debajo del yunque hay latón fundido, y en el latón, letras."),
                    beyra("Ha parado. Cincuenta años, y ha parado. Ya tengo cómo llamarlos."),
                    beyra("Toma. Es la cuerda con la que cuento. Tira de un nudo y te lleva a cualquier fuego que hayas encendido."),
                    goal("Tienes la §ecuerda de nudos§f: úsala en el Continente para viajar a cualquier faro u hoguera, estés donde estés."));
            case MAR_COLGANTE -> List.of(
                    scene("El agua no se mueve. Tú sí te mueves, y tu reflejo, por fin, llega a la vez."),
                    beyra("Hale tiene los ojos verdes. Se me había olvidado que alguien pudiera tener los ojos verdes."));
            default -> List.of(
                    scene("La que se duerme es ella. Y en el silencio empiezan a oírse voces, una a una."),
                    beyra("Ven. Al borde de la Boca. Quiero que estés cuando termine de contar."),
                    goal("Beyra te espera al borde de §cla Boca§f, en la Tierra Viva."));
        });
        int have = cap.expedition().outerBreaths();
        if (!knowsName(cap)) lines.add(goal("Los que se quedaron: §e" + have + "/" + Realm.outer().length + "§f."));
        Teaching taught = Teaching.of(realm);
        if (taught != null) lines.add(goal("Has aprendido §d" + taught.label().getString() + "§f para el §eCreador de Hatsus§f, y §e+" + Craft.POINTS + " puntos§f. " + taught.what().getString()));
        if (realm == Realm.FRAGUAS) cord(p);
        ExpeditionSyncPacket.send(p);
        StoryDialogue.play(p, lines, pl -> {
            if (NenCapabilityProvider.get(pl).expedition().outerBreaths() == Realm.outer().length) Expedition.guideTo(pl, mouth());
        });
    }

    // ── La cuerda de nudos ────────────────────────────────────────────────────

    /** Lleva la cuerda encima y no está peleando. */
    static boolean carriesCord(ServerPlayer p) {
        return p.getInventory().countItem(ModItems.KNOTTED_CORD.get()) > 0 && !StoryEncounters.isFighting(p) && !BossArena.isInFight(p.getUUID());
    }

    /** Quien la ha perdido la vuelve a encontrar en cualquier fuego. */
    static void returnCord(ServerPlayer p, ContinentSite fire) {
        if (NenCapabilityProvider.get(p).expedition().hasBreath(Realm.FRAGUAS)) cord(p);
    }

    private static void cord(ServerPlayer p) {
        if (p.getInventory().countItem(ModItems.KNOTTED_CORD.get()) > 0) return;
        ItemStack stack = new ItemStack(ModItems.KNOTTED_CORD.get());
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    // ── La cuenta ─────────────────────────────────────────────────────────────

    /** La maravilla de la Tierra Viva. */
    public static ContinentSite mouth() { return ContinentSite.of(Realm.TIERRA_VIVA, ContinentSite.Kind.WONDER); }

    /** Dos veces por segundo, junto a cualquier lugar. */
    static void visit(ServerPlayer p, INenCapability cap, ContinentSite site) {
        if (site != mouth() || site.distance(p.getX(), p.getZ()) > EDGE || cap.expedition().outerBreaths() < Realm.outer().length
                || StoryDialogue.isPlaying(p) || StoryEncounters.isFighting(p) || StoryChoices.openTicket(p) != 0
                || QUIET.getOrDefault(p.getUUID(), 0) > p.server.getTickCount()) return;
        if (knowsName(cap)) {
            comeBack(p, cap);
            return;
        }
        if (cap.expedition().hasSeen(ExpeditionState.SEEN_COUNT)) {
            ask(p);
            return;
        }
        cap.expedition().see(ExpeditionState.SEEN_COUNT);
        StoryDialogue.play(p, List.of(
                scene("Al borde de la Boca. Ya no hay piedra en medio y, aun así, no se la ve."),
                "§b[Rhoe] §f¿Estamos todos?",
                beyra("Ciento cuarenta y cuatro. Ciento cuarenta y cinco. Y yo."),
                beyra("Ciento cuarenta y seis. Es la primera vez que me sale."),
                beyra("Dorn escribió que las Puertas ya estaban abiertas y que nadie preguntó quién las abrió. Las abrí yo. La otra vez."),
                beyra("Vine sola y perdí. Volví a empezar, sin nadie que supiera quién era, y pensé: la próxima vez traigo gente. Traje a ciento cuarenta y ocho."),
                beyra("Por eso los cuento. Yo sé lo que es que no se acuerde nadie."),
                beyra("Al que os espera en el Palacio le gusta que lo llamen el Primero. No lo es. Fue el primero que volvió a casa."),
                beyra("Se llama " + IVEN + ". A él se le ha olvidado. Díselo."),
                beyra("Cincuenta años diciendo sus nombres cada noche. Estoy cansada.")), ActFour::ask);
    }

    /** Quien vuelve a la Boca después: lo que hay allí depende de lo que se hizo con la cuenta. */
    private static void comeBack(ServerPlayer p, INenCapability cap) {
        QUIET.put(p.getUUID(), p.server.getTickCount() + VISIT);
        boolean told = cap.innate().rebirths() > Districts.ACT_FOUR;
        StoryDialogue.play(p, switch (cap.expedition().tally()) {
            case MINE -> List.of(
                    scene("Los cuentas en voz baja, sin prisa. Ciento cuarenta y cinco."),
                    scene("Detrás de ti, alguien dice: y yo."));
            case REST -> List.of(
                    scene("No cuenta nadie. Se oye el viento, y ya está."),
                    scene("Es la primera vez en cincuenta años que aquí se puede dormir."));
            default -> told
                    ? List.of(beyra("Has vuelto. ¿Se lo dijiste?"), scene("Se lo cuentas."), beyra("Pequeño, dice. Siempre fue de quejarse."),
                            beyra("Anda, quédate un rato. Voy por el sesenta y dos."))
                    : List.of(beyra("Has vuelto. Eso lo dicen todos, pero tú has vuelto."), beyra("Anda, quédate un rato. Voy por el sesenta y dos."));
        });
    }

    private static void ask(ServerPlayer p) {
        QUIET.put(p.getUUID(), p.server.getTickCount() + AGAIN);
        StoryChoices.ask(p, "", "Beyra", "¿Qué hago con la cuenta?", List.of(
                new StoryChoices.Option(Tally.MINE.name(), "Dámela. Los cuento yo", "Beyra descansa. La cuenta la llevas tú."),
                new StoryChoices.Option(Tally.REST.name(), "Déjalos descansar", "Nadie vuelve a contar. Ya se sabe quiénes eran."),
                new StoryChoices.Option(Tally.HERS.name(), "Sigue tú. Vendré a verte", "Ella sigue contando. Tú sabes dónde encontrarla.")),
                ActFour::answered, () -> { });
    }

    private static void answered(ServerPlayer p, String answer) {
        INenCapability cap = NenCapabilityProvider.get(p);
        Tally tally = Tally.byName(answer);
        if (tally == Tally.NONE || knowsName(cap) || cap.expedition().outerBreaths() < Realm.outer().length) return;
        cap.expedition().setTally(tally);
        QUIET.put(p.getUUID(), p.server.getTickCount() + VISIT);
        cap.nameless().own(tally.honor.id);
        NenCapabilityProvider.sync(p);
        ExpeditionSyncPacket.send(p);
        List<String> lines = new ArrayList<>(switch (tally) {
            case MINE -> List.of(beyra("Despacio, entonces. Y si te saltas a alguien, vuelves a empezar."));
            case REST -> List.of(beyra("Sí... Sí. Que alguien apague la luz al salir."), scene("Las hogueras bajan. Solo un poco."));
            default -> List.of(beyra("Eso dicen todos."), scene("Una pausa."), beyra("Tú vuelves mucho, ¿no?"));
        });
        lines.add(goal("Tienes un título nuevo: §e" + tally.honor.label().getString() + "§f. Póntelo en El espejo."));
        if (Districts.needsName(cap)) lines.add(goal(Bosses.allDefeated(cap) ? "Vuelve al §bPalacio§f y dile su nombre al Primero: puedes §erenacer por cuarta vez§f."
                : "Cuando caigan otra vez los jefes de la isla, vuelve al §bPalacio§f y dile su nombre al Primero: podrás §erenacer por cuarta vez§f."));
        StoryDialogue.play(p, lines);
    }

    // ── El Palacio ────────────────────────────────────────────────────────────

    /** ¿Lo espera el Primero por su nombre, y no por una ofrenda? */
    public static boolean isAwaited(INenCapability cap) { return Districts.needsName(cap) && !cap.innate().mustChoose() && Bosses.allDefeated(cap); }

    /** El latido, cuando cae Meruem en el cuarto acto. */
    static List<String> pulse(INenCapability cap) {
        return List.of(scene("El latido otra vez. Esta vez parece una pregunta."),
                goal(knowsName(cap) ? "Ya sabes cómo se llamaba el Primero. Díselo en el §bPalacio§f y podrás §erenacer por cuarta vez§f."
                        : "El Primero te espera en el §bPalacio§f, pero antes hay que saber quién cuenta detrás de la §6Segunda Muralla§f."));
    }

    /** Dentro de la sala. True si el Primero lo espera por esto. */
    static boolean hall(ServerPlayer p, INenCapability cap) {
        if (!isAwaited(cap)) return false;
        int scene = knowsName(cap) ? ExpeditionState.SEEN_NAME : ExpeditionState.SEEN_NOBODY;
        if (cap.expedition().hasSeen(scene)) return true;
        cap.expedition().see(scene);
        talk(p, cap);
        return true;
    }

    /** Hablarle al Primero. False si no tiene nada que decir de esto. */
    static boolean talk(ServerPlayer p, INenCapability cap) {
        if (!isAwaited(cap)) return false;
        if (StoryDialogue.isPlaying(p)) return true;
        if (!knowsName(cap)) {
            StoryDialogue.play(p, List.of(
                    first("Hoy no quiero nada que se cace. Escucha."),
                    scene("Muy lejos, detrás del mar y de dos murallas, alguien cuenta en voz baja."),
                    first("Ve a ver quién es. Y pregúntale si se acuerda de mí."),
                    goal("Cruza la §6Segunda Muralla§f y averigua quién cuenta. Es lo que hace falta para §erenacer por cuarta vez§f.")));
            return true;
        }
        StoryDialogue.play(p, List.of(
                first("Has tardado. Eso es que había alguien."),
                scene("Se lo dices."),
                first("...Dilo otra vez."),
                first(IVEN + ". " + IVEN + ". §8§o(Lo prueba, como un abrigo viejo.)§r§f Me queda pequeño."),
                first("Así que nunca fui el primero. No sabes qué descanso.")), ActFour::offer);
        return true;
    }

    private static boolean canReturn(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        return isAwaited(cap) && knowsName(cap) && p.isAlive() && PalaceStory.isBeforeFirst(p);
    }

    private static void offer(ServerPlayer p) {
        if (!canReturn(p)) return;
        StoryChoices.ask(p, "el_primero", IVEN, "Con eso me vale. ¿Quieres empezar otra vez?", List.of(
                new StoryChoices.Option("renacer", "Renacer por cuarta vez", "Vuelves a cero, como las otras. El Continente, tus faros y tu aire se quedan."),
                new StoryChoices.Option("esperar", "Todavía no", "Aquí seguirá. Háblale cuando quieras.")),
                (pl, answer) -> { if (answer.equals("renacer") && canReturn(pl)) PalaceStory.fall(pl, ""); }, () -> { });
    }

    /** Lo primero que se oye al despertar del cuarto. */
    static List<String> awakening() {
        return List.of(
                netero("Hola. No nos conocemos, pero hoy he soñado que alguien me pasaba lista. Y tú estabas."),
                scene("Muy lejos, detrás de dos murallas, alguien dice un número. Es uno más que ayer."),
                goal("Has cerrado el §ecuarto acto§f. A " + IVEN + " le queda una cosa que pedirte, y vuelve a ser una pieza de caza."));
    }
}
