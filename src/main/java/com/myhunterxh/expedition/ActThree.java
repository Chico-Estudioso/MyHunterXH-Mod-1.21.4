package com.myhunterxh.expedition;

import com.myhunterxh.boss.Bosses;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.hatsu.custom.Craft;
import com.myhunterxh.hatsu.custom.Teaching;
import com.myhunterxh.nameless.Honor;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.ExpeditionSyncPacket;
import com.myhunterxh.story.StoryChoices;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import com.myhunterxh.story.palace.PalaceStory;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * La historia del tercer acto que no es de las mafias: el aviso de Netero, lo que el Primero dice en el Palacio, los cinco Alientos y el
 * tercer renacer. Todo se guarda antes de hablar.
 */
public final class ActThree {

    private ActThree() {}

    private static String netero(String line) { return "§6[Netero] §f" + line; }
    private static String first(String line) { return "§f[El Primero] " + line; }
    private static String scene(String line) { return "§8§o(" + line + ")"; }
    private static String goal(String line) { return "§8[Objetivo] §f" + line; }

    // ── El aviso ──────────────────────────────────────────────────────────────

    /** Una vez por segundo. */
    public static void check(ServerPlayer p, INenCapability cap) {
        ExpeditionState state = cap.expedition();
        adopt(p, cap);
        if (state.vow().isSworn() && !state.hasSeen(ExpeditionState.SEEN_VOW) && !cap.innate().mustChoose() && !StoryDialogue.isPlaying(p)) {
            state.see(ExpeditionState.SEEN_VOW);
            StoryDialogue.play(p, List.of(
                    "§8§o(Buscas lo que te enseñaron. Está ahí, como una palabra en la punta de la lengua. No sale.)",
                    first("Has vuelto a dejarlo todo. Esta vez hazlo bien: §ofuera de aquí nadie te enseñó nada§r§f."),
                    first("Hasta que respires de otra manera, tu Nen solo reconocerá lo que hayas inventado tú. Eso es un voto. Y los votos se pagan bien."),
                    goal("Tu §evoto§f: solo tu habilidad nata, las técnicas base y §etres Hatsus del Creador§f. Pegan más fuerte mientras dure."),
                    goal("El §eCreador§f ya está abierto (H → Árbol). Se cumple al comer el §afruto§f de la semilla.")));
            return;
        }
        ActFour.check(p, cap);
        if (!Districts.needsBreaths(cap) || cap.innate().mustChoose() || state.hasSeen(ExpeditionState.SEEN_THREAT)
                || cap.getHunterRank().ordinal() < HunterRank.STAR_1.ordinal() || StoryDialogue.isPlaying(p) || StoryEncounters.isFighting(p)) return;
        state.see(ExpeditionState.SEEN_THREAT);
        ExpeditionSyncPacket.send(p);
        Expedition.title(p, Component.translatable("expedition.myhunterxh.act_three").withColor(0xE0A95C),
                Component.translatable("expedition.myhunterxh.act_three.name"));
        p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5F, 0.5F);
        StoryDialogue.play(p, List.of(
                netero("Siéntate. Esta vez no tengo prisa por mandarte a ningún sitio."),
                netero("Las mafias, las cartas, incluso ese del Palacio... Todo eso era de aquí. La verdadera amenaza aún estaba por llegar, y viene de fuera."),
                netero("Hace cincuenta años salió una expedición al §6Continente Oscuro§f. Eran ciento cuarenta y nueve. Volvieron tres, y uno traía una semilla en el puño."),
                netero("En el puerto bajo hay alguien que la quiere. Llega antes."),
                goal("Tráele al Primero los §ecinco Alientos§f de las Calamidades y podrás §erenacer por tercera vez§f. Todo lo demás es el camino."),
                goal("Llama al §cCorredor§f: las mafias buscan una §asemilla§f, y sin su fruto no se respira allí.")));
    }

    /** Partidas de antes del tercer acto: quien ya había renacido dos veces vuelve a las mafias, ahora con la semilla. */
    static void adopt(ServerPlayer p, INenCapability cap) {
        ExpeditionState state = cap.expedition();
        int rebirths = cap.innate().rebirths();
        if (state.lap() >= rebirths) return;
        state.beginLap(rebirths);
        if (state.isSeedArc()) {
            UnderworldStory.restart(cap);
            NenCapabilityProvider.sync(p);
        }
        ExpeditionSyncPacket.send(p);
    }

    // ── El Palacio ────────────────────────────────────────────────────────────

    /** ¿Lo espera el Primero por el Continente, y no por una ofrenda? */
    public static boolean isAwaited(INenCapability cap) {
        return ActFour.isAwaited(cap) || Districts.isActThree(cap) && !cap.innate().mustChoose() && Bosses.allDefeated(cap)
                && (Districts.needsBreaths(cap) || !cap.expedition().isOpen());
    }

    /** El latido, cuando cae Meruem en el tercer acto. */
    public static List<String> pulse(INenCapability cap) {
        if (ActFour.isAwaited(cap) && cap.expedition().isOpen()) return ActFour.pulse(cap);
        List<String> lines = new ArrayList<>();
        lines.add(scene("El latido otra vez. Pero hoy no viene del Palacio: viene del mar, y el Palacio le contesta."));
        lines.add(goal("El Primero te espera en el §bPalacio§f."
                + (cap.expedition().hasLungs() ? "" : " Cómete antes el §afruto§f del árbol: sin él no te abrirá nada.")));
        return lines;
    }

    /** Dentro de la sala. True si el Primero lo espera por esto. */
    public static boolean hall(ServerPlayer p, INenCapability cap) {
        if (!isAwaited(cap)) return false;
        ExpeditionState state = cap.expedition();
        if (state.isOpen() && ActFour.hall(p, cap)) return true;
        boolean ready = !state.isOpen() ? state.hasLungs() : state.breaths() >= Districts.BREATHS;
        int scene = !state.isOpen() ? ExpeditionState.SEEN_GATE : ExpeditionState.SEEN_FAREWELL;
        // Si no trae lo que hace falta, se lo dice una vez; y si lo trae, no hace falta ni hablarle.
        if (ready ? state.isOpen() && state.hasSeen(scene) : state.isOpen() || state.hasSeen(scene)) return true;
        state.see(scene);
        talk(p);
        return true;
    }

    /** Hablarle al Primero. False si no tiene nada que decir de esto (entonces, la ofrenda). */
    public static boolean talk(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!isAwaited(cap)) return false;
        if (StoryDialogue.isPlaying(p)) return true;
        ExpeditionState state = cap.expedition();
        if (state.isOpen() && ActFour.talk(p, cap)) return true;
        if (!state.isOpen()) {
            if (state.hasLungs()) openGates(p, cap);
            else StoryDialogue.play(p, List.of(
                    first("Respiras como todos. Así no llegas ni a tocar la puerta."),
                    goal("Cómete el §afruto§f del árbol de la semilla y vuelve.")));
            return true;
        }
        give(p, ModItems.CONTINENT_MAP.get());
        int missing = Districts.BREATHS - state.breaths();
        if (missing > 0) {
            StoryDialogue.play(p, List.of(
                    first(missing == 1 ? "Te falta uno. El que no se muere." : "Te faltan " + missing + ". Lo sabré cuando los traigas: los reconozco por el olor."),
                    goal("Tráele los §ecinco Alientos§f (" + state.breaths() + "/" + Districts.BREATHS + ") para renacer por tercera vez.")));
            return true;
        }
        StoryDialogue.play(p, List.of(
                first("Dorn tenía mala letra. Pero lo contó bien."),
                first("Has traído lo que yo no pude. Ya no te queda nada que enseñarme, y a mí me queda una cosa."),
                first("Detrás de la Segunda Muralla también hay alguien contando.")), ActThree::ask);
        return true;
    }

    private static void openGates(ServerPlayer p, INenCapability cap) {
        cap.expedition().setOpen(true);
        cap.expedition().see(ExpeditionState.SEEN_GATE);
        give(p, ModItems.CONTINENT_MAP.get());
        ExpeditionSyncPacket.send(p);
        List<String> lines = new ArrayList<>(List.of(
                first("No. Hoy no vienes a perder nada."),
                first("El mar se ha retirado. Lo oyes, ¿verdad? Eso que respira al otro lado no soy yo. Yo solo soy el primero que volvió."),
                scene("Te da un mapa. Casi todo está en blanco.")));
        if (Districts.needsBreaths(cap)) {
            lines.add(first("Cinco cosas matan ahí fuera. Tráeme el aliento de las cinco. Entonces hablaremos de empezar otra vez."));
            lines.add(goal("Cruza el mar hasta las §6Puertas del Confín§f. Con los §ecinco Alientos§f renacerás por tercera vez."));
        } else {
            lines.add(first("Ve cuando quieras. Las puertas ya saben quién eres."));
            lines.add(goal("Cruza el mar hasta las §6Puertas del Confín§f."));
        }
        StoryDialogue.play(p, lines, pl -> {
            Expedition.guideTo(pl, ContinentSite.GATE);
            pl.playNotifySound(SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.5F, 0.5F);
        });
    }

    // ── El tercer renacer ─────────────────────────────────────────────────────

    private static boolean canReturn(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        return Districts.needsBreaths(cap) && !cap.innate().mustChoose() && cap.expedition().breaths() >= Districts.BREATHS
                && Bosses.allDefeated(cap) && p.isAlive() && PalaceStory.isBeforeFirst(p);
    }

    private static void ask(ServerPlayer p) {
        if (!canReturn(p)) return;
        StoryChoices.ask(p, "el_primero", "El Primero", "Cinco alientos. ¿Quieres empezar otra vez?",
                List.of(new StoryChoices.Option("renacer", "Renacer por tercera vez", "Vuelves a cero, como las otras dos. El Continente, tus faros y tu aire se quedan."),
                        new StoryChoices.Option("esperar", "Todavía no", "Aquí seguirá. Háblale cuando quieras.")),
                ActThree::answered, () -> { });
    }

    private static void answered(ServerPlayer p, String answer) {
        if (!answer.equals("renacer") || !canReturn(p)) return;
        for (Realm realm : Realm.inner()) {
            if (realm.calamity.isEmpty()) continue;
            Item breath = BreathEncounter.breath(realm);
            p.getInventory().clearOrCountMatchingItems(s -> s.is(breath), 1, p.inventoryMenu.getCraftSlots());
        }
        p.inventoryMenu.broadcastChanges();
        PalaceStory.fall(p, "");
    }

    /** Lo primero que se oye al despertar, según cuántas veces se haya renacido. */
    public static List<String> awakening(INenCapability cap) {
        return switch (cap.innate().rebirths()) {
            case Districts.ACT_THREE -> List.of(
                    netero("Hola. No nos conocemos, creo... Qué raro. Juraría que esta frase ya la he dicho."),
                    netero("Da igual. Tienes cara de saber adónde vas. Eso no se ve mucho por aquí."),
                    scene("El talismán ya no late. Muy lejos, detrás del mar, algo sí."),
                    goal("La verdadera amenaza aún está por llegar. Vuelve a ser §eCazador ★1§f: las mafias te esperan otra vez, y ahora buscan otra cosa."));
            case Districts.ACT_THREE + 1 -> List.of(
                    netero("Hola. Vienes de fuera. No me preguntes cómo lo sé."),
                    netero("Ciento cuarenta y seis. Perdona, no sé por qué he dicho ese número."),
                    goal("Has cerrado el §etercer acto§f. Vuelve a ser §eCazador ★1§f: Netero tiene otra historia que contarte."));
            case Districts.ACT_FOUR + 1 -> ActFour.knowsName(cap) ? ActFour.awakening() : List.of(
                    netero("Hola. No nos conocemos, creo... Qué raro. Juraría que esta frase ya la he dicho."),
                    netero("Da igual. Tienes cara de saber adónde vas. Eso no se ve mucho por aquí."));
            default -> List.of(
                    netero("Hola. No nos conocemos, creo... Qué raro. Juraría que esta frase ya la he dicho."),
                    netero("Da igual. Tienes cara de saber adónde vas. Eso no se ve mucho por aquí."));
        };
    }

    // ── Los Alientos ──────────────────────────────────────────────────────────

    /** Acaba de aguantar una Calamidad. */
    static void onBreath(ServerPlayer p, INenCapability cap, Realm realm) {
        if (Districts.isOuter(realm)) {
            ActFour.onBreath(p, cap, realm);
            return;
        }
        ExpeditionState state = cap.expedition();
        int have = state.breaths();
        List<String> lines = new ArrayList<>();
        ContinentSite lair = ContinentSite.of(realm, ContinentSite.Kind.LAIR);
        if (Expedition.hasLog(lair)) {
            lines.add(scene("Entre el polvo blanco hay una hoja. La última."));
            lines.add("§e[Cuaderno de Dorn] §f«Quedamos tres. Uno lleva una semilla en el puño. A otro ya no le oigo el aura: dice que la ha soltado, que ahí fuera "
                    + "hay que empezar de cero. Quiere que le llame el Primero.»");
        }
        Teaching taught = Teaching.of(realm);
        if (taught != null) {
            lines.add(goal("Has aprendido §d" + taught.label().getString() + "§f para el §eCreador de Hatsus§f. " + taught.what().getString()));
            lines.add(goal("Y todo lo que crees tiene ahora §e+" + Craft.POINTS + " puntos§f gratis y un tope de daño más alto."));
        }
        if (Districts.needsBreaths(cap)) {
            if (have < Districts.BREATHS) {
                lines.add(goal("Alientos: §e" + have + "/" + Districts.BREATHS + "§f. Con los cinco, el Primero te dejará renacer por tercera vez."));
            } else {
                state.see(ExpeditionState.SEEN_BREATHS);
                lines.add(scene("Los cinco Alientos laten a la vez. Al mismo ritmo que tú."));
                lines.add(goal("Tienes los §ecinco Alientos§f. Vuelve al §bPalacio§f: el Primero te espera para §erenacer por tercera vez§f."));
            }
        }
        ExpeditionSyncPacket.send(p);
        if (!lines.isEmpty()) StoryDialogue.play(p, lines);
    }

    /** El voto se cumple al comer el fruto: vuelve todo, y queda lo ganado. */
    static List<String> keepVow(ServerPlayer p, INenCapability cap) {
        cap.expedition().setVow(Vow.KEPT);
        cap.nameless().own(Honor.PALABRA.id);
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 0.9F);
        return List.of(
                scene("Todo lo que te enseñaron vuelve de golpe. Ahora ya sabes cuánto de ello era tuyo."),
                goal("Has cumplido tu §evoto§f. Vuelven todos tus Hatsus."),
                goal("El Creador se queda abierto con sus tres huecos, con §e" + Craft.VOW_POINTS + " puntos§f más. Y tienes un título: §e"
                        + Honor.PALABRA.label().getString() + "§f."));
    }

    private static void give(ServerPlayer p, Item item) {
        if (p.getInventory().countItem(item) > 0) return;
        ItemStack stack = new ItemStack(item);
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }
}
