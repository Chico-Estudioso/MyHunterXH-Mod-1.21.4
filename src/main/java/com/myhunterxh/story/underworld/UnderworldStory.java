package com.myhunterxh.story.underworld;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.expedition.BreathSeed;
import com.myhunterxh.hatsu.HatsuCategory;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.island.IslandAccess;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.mau.MauRarity;
import com.myhunterxh.nen.mau.MauRegistry;
import com.myhunterxh.nen.system.AuraEye;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.network.OpenShopPacket;
import com.myhunterxh.story.StoryChoices;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import com.myhunterxh.story.StoryPlaces;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Arco 2: las mafias y el talismán (★1 → ★3), en diez capítulos ({@link UnderworldChapter}). Guion en
 * {@code docs/GUION-HISTORIA.md}.
 *
 * <p>Aquí está el hilo: a quién llamas, a dónde vas, qué se gana y qué se decide. Cada combate tiene su clase
 * ({@code *Encounter}) y solo avisa de que se ha ganado con {@link #complete}.</p>
 */
public final class UnderworldStory {

    /** Paso de la historia con el que empieza el arco (lo pone {@code NeteroStory}). */
    public static final int START_STAGE = 5;
    /** Paso con el arco cerrado. */
    public static final int STAGE_RESOLVED = 9;
    /** En {@code storyProgress} durante el taller y la subasta: falta elegir el premio de La Vena. */
    private static final int REWARD_PENDING = 1;

    private UnderworldStory() {}

    // ── Consultas ───────────────────────────────────────────────────────────────

    /** El Corredor te avala ante las familias durante el arco; después, solo si quedaste a buenas con ellas. */
    public static boolean isVouched(INenCapability cap) {
        int stage = cap.getStoryStage();
        if (stage < START_STAGE) return false;
        if (stage < STAGE_RESOLVED) return true;
        UnderworldEnding ending = UnderworldEnding.of(cap);
        return ending == null ? cap.getReputationMafia() > 0 : ending == UnderworldEnding.FAMILIAS;
    }

    /** El mercado negro te vende sin mirar tu reputación desde que salvas la subasta. */
    public static boolean hasMarketAccess(INenCapability cap) {
        return UnderworldChapter.reached(cap, UnderworldChapter.NODOS);
    }

    /** Fórmula del taller para la Mesa de Alquimia. */
    public static boolean knowsWorkshopFormula(INenCapability cap) {
        return UnderworldChapter.reached(cap, UnderworldChapter.SUBASTA);
    }

    /** ¿Sabe usar el Ojo de Aura? Se aprende en el capítulo 9, usándolo. */
    public static boolean canOpenNodes(ServerPlayer p, INenCapability cap) {
        return UnderworldChapter.reached(cap, UnderworldChapter.CORAZON)
                || StoryEncounters.current(p) instanceof NodesEncounter;
    }

    // ── Teléfono ────────────────────────────────────────────────────────────────

    /** Llamar al Corredor: siempre lleva al siguiente paso. */
    public static void call(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        UnderworldChapter chapter = UnderworldChapter.of(cap);
        if (chapter == null) {
            line(p, Voices.corredor("Aún no es tu momento. Cuando la Asociación te mande al bajo mundo, hablamos."));
            return;
        }
        if (busy(p)) return;
        if (!chapter.rankReached(cap)) {
            line(p, Voices.corredor("Para lo que viene ahora te falta cartel. Vuelve con el rango "
                    + chapter.rank.getDisplayName() + "."));
            return;
        }
        switch (chapter) {
            case ENCARGO -> complete(p, chapter, Retold.of(p, "encargo", List.of(
                    Voices.corredor("Así que te manda Netero. El puerto bajo es un polvorín: las viejas familias caen una a una."),
                    Voices.corredor("Es el §cCorazón Carmesí§f. El núcleo viste de rojo; su gente, de púrpura. No roban oro: roban §baura§f."),
                    Voices.corredor("Primero hazte un nombre. El §fJefe Mafioso§f de una guarida te dará trabajo: le he dicho "
                            + "que vienes de mi parte. Si prefieres dormir tranquilo, los contratos de la Asociación también cuentan."))));
            case PUERTO -> {
                if (cap.getStoryProgress() >= NenConfig.COMMON.storyJobs.get()) finishJobs(p);
                else line(p, Voices.corredor("Todavía eres una cara más. " + chapter.objective(cap)));
            }
            case CUERPO_VACIO -> travel(p, chapter, StoryPlaces.LAIR, "la guarida de la mafia",
                    Retold.text(p, "cuerpo_viaje", "En una guarida han encontrado a alguien... raro. Ve y míralo tú, porque yo no quiero."));
            case SOREDE -> askKurapika(p);
            case CARAVANA -> line(p, Voices.corredor("La caravana es cosa de los Sorède. Llámalos a ellos."));
            case VENA -> StoryEncounters.start(p, new VeinDuel(p, p.blockPosition()));
            case TALLER -> {
                if (rewardPending(cap)) askVeinReward(p);
                else travel(p, chapter, StoryPlaces.WORKSHOP, "el taller",
                        Retold.text(p, "taller_viaje", "Tienen un taller en un refugio de la mafia. Allí es donde sacan el aura. Llévate algo que rompa cosas."));
            }
            case SUBASTA -> {
                if (rewardPending(cap)) askVeinReward(p);
                else travel(p, chapter, StoryPlaces.AUCTION, "la casa de subastas",
                        Retold.text(p, "subasta_viaje", "Esta noche se subasta el Ojo de Aura. La casa acepta Jenny, joyas y silencio."));
            }
            case NODOS -> StoryEncounters.start(p, new NodesEncounter(p, p.blockPosition()));
            case CORAZON -> travel(p, chapter, StoryPlaces.AUCTION, "la casa de subastas",
                    Retold.text(p, "corazon_viaje", "Te espera en la casa de subastas. Cuando abra los nodos, corre. Cuando se le cierren, no."));
            case FIN -> callAfterArc(p, cap);
        }
    }

    /** Llamar a la Familia Sorède: la caravana y, después, lo poco que saben. */
    public static void callSorede(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!UnderworldChapter.reached(cap, UnderworldChapter.CARAVANA) || busy(p)) return;
        if (UnderworldChapter.of(cap) != UnderworldChapter.CARAVANA) {
            line(p, Voices.sorede("Nuestra casa guardó el Ojo cuatro generaciones. Nadie lo abrió. Nadie durmió bien."));
            return;
        }
        if (!p.serverLevel().dimensionType().hasSkyLight() || !p.serverLevel().canSeeSky(p.blockPosition())) {
            line(p, Voices.sorede("Un convoy no cabe ahí dentro. Llame desde un camino, a cielo abierto."));
            return;
        }
        StoryEncounters.start(p, new CaravanEncounter(p, p.blockPosition()));
    }

    /** Ni a media pelea ni a media conversación. */
    private static boolean busy(ServerPlayer p) {
        if (StoryEncounters.isFighting(p)) {
            line(p, Voices.corredor("¿Me llamas ahora? ¡Pelea!"));
            return true;
        }
        return StoryDialogue.isPlaying(p);
    }

    // ── Lugares ─────────────────────────────────────────────────────────────────

    /** Manda al jugador a un sitio. Si en este mundo no hay ninguno al alcance, el combate viene a él. */
    private static void travel(ServerPlayer p, UnderworldChapter chapter, TagKey<Structure> place, String label, String text) {
        line(p, Voices.corredor(text));
        if (StoryPlaces.insideOf(p, place) != null) return; // ya está dentro: empieza solo
        if (StoryPlaces.guide(p, place, label)) return;
        line(p, Voices.corredor("Cambio de planes: por aquí cerca no hay ninguno, así que te han encontrado ellos."));
        startAt(p, chapter, p.blockPosition());
    }

    /** Una vez por segundo: ¿ha llegado al lugar del capítulo? */
    public static void checkArrival(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        if (cap == null || !p.isAlive() || p.isSpectator()) return;
        UnderworldChapter chapter = UnderworldChapter.of(cap);
        TagKey<Structure> place = chapter == null ? null : placeOf(chapter);
        if (place == null || !chapter.rankReached(cap)) return;
        if (StoryEncounters.isFighting(p) || StoryDialogue.isPlaying(p) || StoryEncounters.recentlyLost(p)) return;
        BoundingBox room = StoryPlaces.insideOf(p, place);
        if (room == null) return;
        StoryPlaces.stopGuiding(p);
        startAt(p, chapter, StoryPlaces.centerOf(room, p));
    }

    private static TagKey<Structure> placeOf(UnderworldChapter chapter) {
        return switch (chapter) {
            case CUERPO_VACIO -> StoryPlaces.LAIR;
            case TALLER -> StoryPlaces.WORKSHOP;
            case SUBASTA, CORAZON -> StoryPlaces.AUCTION;
            default -> null;
        };
    }

    private static void startAt(ServerPlayer p, UnderworldChapter chapter, BlockPos center) {
        switch (chapter) {
            case CUERPO_VACIO -> StoryEncounters.start(p, new EmptyBodyEncounter(p, center));
            case TALLER -> StoryEncounters.start(p, new WorkshopEncounter(p, center));
            case SUBASTA -> StoryEncounters.start(p, new AuctionEncounter(p, center));
            case CORAZON -> StoryEncounters.start(p, new HeartEncounter(p, center));
            default -> { }
        }
    }

    // ── Avance y premios ────────────────────────────────────────────────────────

    /** Encargo terminado, sea de la mafia o de la Asociación (capítulo 2). */
    public static void onJobDone(ServerPlayer p, INenCapability cap) {
        if (UnderworldChapter.of(cap) != UnderworldChapter.PUERTO) return;
        int needed = NenConfig.COMMON.storyJobs.get();
        cap.setStoryProgress(cap.getStoryProgress() + 1);
        if (cap.getStoryProgress() < needed) {
            NenCapabilityProvider.sync(p);
            line(p, "§8[Historia] §fUn nombre en el puerto: " + cap.getStoryProgress() + "/" + needed + " encargos.");
            return;
        }
        finishJobs(p);
    }

    private static void finishJobs(ServerPlayer p) {
        complete(p, UnderworldChapter.PUERTO, Retold.of(p, "puerto_fin", List.of(
                Voices.corredor("Ya hay quien baja la voz cuando pasas. Bien."),
                Voices.corredor("Llámame. Han encontrado algo en una guarida y no sé explicarlo por teléfono."))));
    }

    /**
     * Cierra un capítulo: guarda el siguiente, paga y después habla. No hace nada si el jugador no estaba en él
     * (así ningún aviso repetido puede pagar dos veces).
     */
    static void complete(ServerPlayer p, UnderworldChapter done, List<String> lines) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (UnderworldChapter.of(cap) != done) return;
        NenConfig c = NenConfig.COMMON;
        UnderworldChapter next = done.next();
        int xp = c.storyXpPerChapter.get() * done.number();
        int jenny = c.storyJennyPerChapter.get() * done.number();
        cap.setStoryChapter(next.id());
        boolean pending = done == UnderworldChapter.VENA || done == UnderworldChapter.TALLER && rewardPending(cap);
        cap.setStoryProgress(pending ? REWARD_PENDING : 0);
        if (next == UnderworldChapter.FIN) cap.setStoryStage(STAGE_RESOLVED);
        cap.addHunterXP(xp);
        cap.addJenny(jenny);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(p);
        if (done == UnderworldChapter.CARAVANA) give(p, new ItemStack(ModItems.GACHA_TOKEN.get()));

        line(p, "§6[Historia] §fCapítulo " + done.number() + " completado: §e" + done.title + "§f. +" + xp + " XP, +" + jenny + " Jenny.");
        StoryDialogue.play(p, lines, pl -> {
            if (next != UnderworldChapter.FIN) announce(pl, next);
            if (done == UnderworldChapter.VENA) askVeinReward(pl);
        });
    }

    private static void announce(ServerPlayer p, UnderworldChapter chapter) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§f" + chapter.title)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§6Capítulo " + chapter.number())));
        line(p, "§8[Objetivo] §f" + chapter.objective(NenCapabilityProvider.get(p)));
    }

    // ── Capítulo 4: Kurapika ────────────────────────────────────────────────────

    private static void askKurapika(ServerPlayer p) {
        kurapika(p, Retold.text(p, "kurapika", "Trabajo para la Familia Sorède. Custodiaban lo que el Corazón Carmesí está buscando. "
                + "Pregunta lo que quieras: prefiero que lo sepas antes de meterte."));
    }

    private static void kurapika(ServerPlayer p, String text) {
        if (Lap.isSeed(p)) {
            askAboutSeed(p, text);
            return;
        }
        StoryChoices.ask(p, "kurapika", "Kurapika", text, List.of(
                new StoryChoices.Option("nodos", "¿Qué le hicieron a ese chico?", ""),
                new StoryChoices.Option("ojo", "¿Qué es el Ojo de Aura?", ""),
                new StoryChoices.Option("quien", "¿Quién lo hizo?", ""),
                new StoryChoices.Option("ayudar", "¿En qué puedo ayudar?", "Continúa la historia")), (pl, id) -> {
            switch (id) {
                case "nodos" -> kurapika(pl, "Todos nacemos con los nodos dormidos. Abrirlos despacio lleva meses. Abrirlos a "
                        + "golpes puede matarte. A él se los abrieron en un minuto.");
                case "ojo" -> kurapika(pl, "El Ojo los abre de par en par. Un momento. Luego se cierran y te pasa la factura. "
                        + "Dáselo a un ejército y tendrás cien usuarios de Nen durante un minuto. Cien muertos, después.");
                case "quien" -> kurapika(pl, "Nadie lo sabe. Los Sorède lo guardaban porque les daba miedo, no porque fuera suyo.");
                default -> helpSorede(pl);
            }
        }, null);
    }

    /** Lo mismo en la tercera vuelta: qué es la semilla y para qué sirve. */
    private static void askAboutSeed(ServerPlayer p, String text) {
        StoryChoices.ask(p, "kurapika", "Kurapika", text, List.of(
                new StoryChoices.Option("aire", "¿Qué le pasa a ese hombre?", ""),
                new StoryChoices.Option("semilla", "¿Qué es la semilla?", ""),
                new StoryChoices.Option("fuera", "¿De dónde salió?", ""),
                new StoryChoices.Option("ayudar", "¿En qué puedo ayudar?", "Continúa la historia")), (pl, id) -> {
            switch (id) {
                case "aire" -> askAboutSeed(pl, "Respiró aire del Continente Oscuro. No está hecho para nosotros: entras, respiras dos veces y te "
                        + "ahogas de pie. A él se lo trajeron en un frasco.");
                case "semilla" -> askAboutSeed(pl, "De ella sale un árbol, y el árbol da un fruto. Quien lo come respira en los dos sitios. Es la "
                        + "única forma de entrar ahí fuera y volver.");
                case "fuera" -> askAboutSeed(pl, "Hace cincuenta años volvieron tres de una expedición. Uno la traía en el puño. Los Sorède la guardaron "
                        + "por miedo a que alguien quisiera ir otra vez.");
                default -> helpSorede(pl);
            }
        }, null);
    }

    private static void helpSorede(ServerPlayer p) {
        complete(p, UnderworldChapter.SOREDE, Retold.of(p, "sorede_fin", List.of(
                Voices.kurapika("Los Sorède sacan esta semana lo que les queda. Una caravana, sin escolta: nadie quiere el trabajo."),
                Voices.kurapika("Te doy su número. Diles que vas de mi parte... y que me debes una."))));
    }

    // ── Capítulo 6: premio de La Vena ───────────────────────────────────────────

    /** El premio sigue esperando si se cerró la pantalla sin elegir: vale hasta acabar la subasta. */
    private static boolean rewardPending(INenCapability cap) {
        UnderworldChapter now = UnderworldChapter.of(cap);
        return (now == UnderworldChapter.TALLER || now == UnderworldChapter.SUBASTA)
                && cap.getStoryProgress() == REWARD_PENDING;
    }

    private static void askVeinReward(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!rewardPending(cap)) return;
        List<StoryChoices.Option> options = new ArrayList<>();
        String mau = nextMau(cap);
        if (mau != null) {
            options.add(new StoryChoices.Option("mau", Component.literal("Mau: ")
                    .append(Component.translatable("mau.myhunterxh." + mau)), Component.literal("Una Mau extra de tu tipo de Nen.")));
        }
        HatsuTechnique hatsu = nextHatsu(cap);
        if (hatsu != null) {
            options.add(new StoryChoices.Option("hatsu", Component.literal("Hatsu: ")
                    .append(Component.translatable(hatsu.nameKey())), Component.translatable(hatsu.descKey())));
        }
        options.add(new StoryChoices.Option("fichas", "2 Fichas de Gacha", "Para gastarlas cuando quieras."));
        StoryChoices.ask(p, "carmesi_vena", "La Vena", "Lo aprendí corriendo. A mí ya no me va a hacer falta.", options, (pl, id) -> {
            INenCapability now = NenCapabilityProvider.get(pl);
            if (!rewardPending(now)) return;
            now.setStoryProgress(0);
            switch (id) {
                case "mau" -> {
                    now.unlockMau(mau);
                    pl.sendSystemMessage(Component.translatable("mau.myhunterxh.unlocked",
                            Component.translatable("mau.myhunterxh." + mau)));
                }
                case "hatsu" -> {
                    now.learnHatsu(hatsu.id());
                    pl.sendSystemMessage(Component.translatable("mentor.myhunterxh.learned",
                            Component.translatable(hatsu.nameKey())));
                }
                default -> give(pl, new ItemStack(ModItems.GACHA_TOKEN.get(), 2));
            }
            NenCapabilityProvider.sync(pl);
        }, () -> line(p, Voices.corredor("Piénsatelo. Cuando lo tengas claro, llámame y eliges.")));
    }

    /** Una Mau extra de tu tipo que no tengas. Siempre la misma mientras no la elijas; mejor una rara que una común. */
    private static String nextMau(INenCapability cap) {
        String base = cap.getNenType().getSerialName();
        String best = null;
        for (String id : MauRegistry.allIds()) {
            if (MauRegistry.requiredType(id) != cap.getNenType() || cap.getUnlockedMaus().contains(id)) continue;
            if (id.equals(base) || id.equals(base + "_quimera")) continue;
            if (MauRegistry.rarityOf(id) == MauRarity.RARA) return id;
            if (best == null || MauRegistry.rarityOf(id) == MauRarity.COMUN) best = id;
        }
        return best;
    }

    /** Siguiente Hatsu de tu tipo que aún no sabes y que tu rango ya permite, empezando por los más avanzados. */
    private static HatsuTechnique nextHatsu(INenCapability cap) {
        HatsuTechnique best = null;
        for (HatsuTechnique t : HatsuRegistry.all()) {
            if (t.type() != cap.getNenType() || t.category() == HatsuCategory.EXTRA) continue;
            if (cap.hasLearnedHatsu(t.id()) || !t.rank().canTrain(cap.getHunterRank())) continue;
            if (best == null || t.rank().ordinal() > best.rank().ordinal()) best = t;
        }
        return best;
    }

    // ── Final ───────────────────────────────────────────────────────────────────

    /** Ha caído el Corazón Escarlata. */
    static void finishArc(ServerPlayer p) {
        if (UnderworldChapter.of(NenCapabilityProvider.get(p)) != UnderworldChapter.CORAZON) return;
        complete(p, UnderworldChapter.CORAZON, Retold.of(p, "corazon_fin", List.of(
                Voices.corazon("Creíamos que lo habíamos robado..."),
                Voices.scene("Se ríe."),
                Voices.corazon("Se dejó llevar."))));
        NenCapabilityProvider.get(p).addJenny(NenConfig.COMMON.storyFinalJenny.get());
        NenCapabilityProvider.sync(p);
        give(p, new ItemStack(ModItems.GACHA_TOKEN.get()));
        StoryDialogue.play(p, List.of(), UnderworldStory::askEnding);
    }

    private static void askEnding(ServerPlayer p) {
        if (UnderworldEnding.of(NenCapabilityProvider.get(p)) != null) return;
        boolean seed = Lap.isSeed(p);
        List<StoryChoices.Option> options = new ArrayList<>();
        for (UnderworldEnding e : UnderworldEnding.values()) {
            options.add(new StoryChoices.Option(e.id, seed ? e.seedLabel : e.label, e.detail));
        }
        StoryChoices.ask(p, "kurapika", "Kurapika", Retold.text(p, "decision", "Ha caído, y el Ojo sigue latiendo. Alguien tiene que hacerse cargo de él. "
                        + "Lo has abierto y sigues en pie, así que decides tú."),
                options, UnderworldStory::applyEnding,
                () -> line(p, Voices.corredor("Tómate tu tiempo. Llámame cuando lo tengas claro.")));
    }

    private static void applyEnding(ServerPlayer p, String id) {
        INenCapability cap = NenCapabilityProvider.get(p);
        UnderworldEnding ending = UnderworldEnding.byId(id);
        if (ending == null || UnderworldEnding.of(cap) != null || UnderworldChapter.of(cap) != UnderworldChapter.FIN) return;
        cap.setStoryChapter(UnderworldChapter.FIN.id());
        cap.setStoryChoice(ending.id);
        int rep = NenConfig.COMMON.endingRep.get();
        List<String> lines = new ArrayList<>();
        boolean seed = Lap.of(cap) == Lap.SEED;
        switch (ending) {
            case ASOCIACION -> cap.addReputationAssociation(rep);
            case FAMILIAS -> cap.addReputationMafia(rep);
            case PROPIO -> { }
        }
        if (seed) lines.addAll(Retold.of(p, "final_" + ending.id, List.of()));
        else switch (ending) {
            case ASOCIACION -> {
                lines.add("§9[Netero] §fMe lo he quedado una noche. No he dormido. Toma: lo he sellado y prefiero que lo lleves tú.");
                lines.add(Voices.kurapika("Bien hecho. Es más de lo que yo habría sabido hacer."));
            }
            case FAMILIAS -> {
                lines.add(Voices.sorede("Lo sellamos y se lo devolvemos. Esta casa ya no tiene muros para guardarlo."));
                lines.add(Voices.corredor("El puerto bajo es tuyo. Si necesitas algo que no exista, llámame."));
            }
            case PROPIO -> {
                lines.add(Voices.kurapika("Entonces no lo pierdas. Y no me llames cuando vengan a por él."));
                lines.add(Voices.corredor("Sin sellar. Vaya. Voy a cobrar por no saber dónde vives."));
            }
        }
        if (seed) cap.expedition().setSeedFound(true);
        NenCapabilityProvider.sync(p);
        AuraEye.give(p);
        IslandAccess.giveKey(p);
        if (seed) {
            BreathSeed.give(p);
            lines.add("§8[Objetivo] §fPlanta la §asemilla§f y riégala con tu aura (clic derecho) hasta que dé fruto. Sin él no se respira en el Continente.");
            lines.add("§8[Objetivo] §fLa §dLlave de la Pórpora§f vuelve a funcionar: los siete jefes te esperan.");
            StoryDialogue.play(p, lines);
            return;
        }
        if (cap.innate().isReborn()) {
            lines.add(Voices.corredor("La llave ya la tienes, ¿no? No sé cómo lo sé."));
            lines.add("§8[Objetivo] §fVuelve a §aGreed Island§f y vence otra vez a los siete jefes.");
            StoryDialogue.play(p, lines);
            return;
        }
        lines.add(Voices.scene("Entre lo que llevaba encima hay una carta. La sostienes junto al Ojo."));
        lines.add(Voices.corredor("Qué raro. Al lado de esa carta... late más fuerte."));
        lines.add(Voices.corredor("Y esta llave venía pegada a la carta. No abre ninguna puerta que yo conozca."));
        lines.add("§8[Objetivo] §fUsa la §dLlave de la Pórpora§f para entrar en §aGreed Island§f.");
        StoryDialogue.play(p, lines);
    }

    /** Con el arco cerrado, el Corredor sigue sirviendo: decide el final, repone el Ojo y abre el mercado. */
    private static void callAfterArc(ServerPlayer p, INenCapability cap) {
        UnderworldEnding ending = UnderworldEnding.of(cap);
        if (ending == null) {
            AuraEye.give(p);
            askEnding(p);
            return;
        }
        if (cap.expedition().isSeedFound() && !cap.expedition().hasLungs() && !BreathSeed.carries(p) && !BreathSeed.isGrowing(p)) {
            BreathSeed.give(p);
            line(p, Voices.corredor("¿Has perdido la semilla? Estaba en mi escalera. Creo que ha venido andando."));
            return;
        }
        if (!AuraEye.carries(p)) {
            AuraEye.give(p);
            line(p, Voices.corredor("¿Has perdido el Ojo? Él no te ha perdido a ti. Estaba en mi buzón."));
            return;
        }
        if (IslandAccess.giveKey(p)) {
            line(p, Voices.corredor("La llave tampoco se pierde, por lo que veo. Toma. Greed Island te espera."));
            return;
        }
        if (ending == UnderworldEnding.FAMILIAS) {
            PacketDistributor.sendToPlayer(p, new OpenShopPacket("mercado_negro"));
        } else {
            line(p, Voices.corredor("El puerto está tranquilo. Eso me preocupa. Sigue tu camino: Greed Island te espera."));
        }
    }

    // ── Lo que buscan todos ─────────────────────────────────────────────────────

    /** El Ojo de Aura o, en la tercera vuelta, la semilla. */
    static void giveWanted(ServerPlayer p) {
        if (Lap.isSeed(p)) BreathSeed.give(p);
        else AuraEye.give(p);
    }

    static void takeWanted(ServerPlayer p) {
        AuraEye.take(p);
        if (Lap.isSeed(p)) BreathSeed.take(p);
    }

    /** ¿Está en el combate en el que la semilla se abre en la mano? */
    public static boolean canCrackSeed(ServerPlayer p) { return StoryEncounters.current(p) instanceof NodesEncounter; }

    /** Vuelve al principio del arco, como al renacer. */
    public static void restart(INenCapability cap) {
        cap.setStoryStage(START_STAGE);
        cap.setStoryChapter(UnderworldChapter.ENCARGO.id());
        cap.setStoryProgress(0);
        cap.setStoryChoice("");
    }

    // ── Utilidades ──────────────────────────────────────────────────────────────

    /** Salta a un capítulo (solo para probar: {@code /hxh capitulo}). */
    public static void jumpTo(ServerPlayer p, UnderworldChapter chapter) {
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setStoryStage(chapter == UnderworldChapter.FIN ? STAGE_RESOLVED : START_STAGE);
        cap.setStoryChapter(chapter.id());
        cap.setStoryProgress(0);
        cap.setStoryChoice("");
        NenCapabilityProvider.sync(p);
        announce(p, chapter);
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    private static void line(ServerPlayer p, String s) {
        p.sendSystemMessage(Component.literal(s));
    }
}
