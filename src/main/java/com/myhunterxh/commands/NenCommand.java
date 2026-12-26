package com.myhunterxh.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.config.Pace;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.happening.HappeningKind;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.happening.Talk;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.hatsu.umbrella.HatsuUpgrades;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenAssignment;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.StarTrials;
import com.myhunterxh.story.underworld.UnderworldChapter;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Comando /nen. Subcomandos de consulta (status) abiertos a todos y subcomandos de
 * administracion (unlock, addxp, settype, reset) restringidos a operadores.
 */
public final class NenCommand {

    private NenCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("nen")
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("logros").executes(ctx -> achievements(ctx.getSource())))
                .then(Commands.literal("unlock")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> unlock(ctx.getSource())))
                .then(Commands.literal("addxp")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(ctx -> addXp(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "amount")))))
                .then(Commands.literal("settype")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("type", StringArgumentType.word())
                                .executes(ctx -> setType(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "type")))))
                .then(Commands.literal("reset")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> reset(ctx.getSource()))));

        // /hxh: utilidades de testeo (op nivel 2). No afectan a los gates de produccion.
        // /suceso  → la brújula hacia lo que esté pasando cerca. Es lo que pulsa el aviso del chat
        dispatcher.register(Commands.literal("suceso").executes(ctx -> Happenings.guide(ctx.getSource().getPlayerOrException()) ? 1 : 0));
        dispatcher.register(Commands.literal("hxh")
                .then(Commands.literal("debug")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> debug(ctx.getSource())))
                // /hxh capitulo <1-11>  → salta a un capítulo del arco 2 (y te da el rango que pide)
                .then(Commands.literal("capitulo")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("numero", IntegerArgumentType.integer(1, UnderworldChapter.values().length))
                                .executes(ctx -> chapter(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "numero")))))
                // /hxh isla [zona|lugar]  → entra en Pórpora con todo abierto hasta esa zona
                .then(Commands.literal("isla")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> island(ctx.getSource(), "santuario"))
                        .then(Commands.argument("lugar", StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(com.myhunterxh.dimension.island.IslandSite.values()).map(s -> s.id), b))
                                .executes(ctx -> island(ctx.getSource(), StringArgumentType.getString(ctx, "lugar")))))
                // /hxh continente [lugar]  → al Continente Oscuro, con todo abierto hasta que salgas de la partida
                .then(Commands.literal("continente")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> continent(ctx.getSource(), "campamento"))
                        .then(Commands.argument("lugar", StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        com.myhunterxh.dimension.continent.ContinentSite.all().stream().map(s -> s.id), b))
                                .executes(ctx -> continent(ctx.getSource(), StringArgumentType.getString(ctx, "lugar")))))
                // /hxh expedicion <distrito> [guarida|puerta|fin]  → con todo lo anterior hecho. «guarida», ya con los sellos o los recuerdos;
                // «puerta», delante de una de la Segunda Muralla; «fin», con la Calamidad del distrito ya aguantada
                .then(Commands.literal("expedicion")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("distrito", StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(com.myhunterxh.dimension.continent.Realm.values()).filter(r -> r.isDistrict()).map(r -> r.id), b))
                                .executes(ctx -> expedition(ctx.getSource(), StringArgumentType.getString(ctx, "distrito"), ""))
                                .then(Commands.argument("sitio", StringArgumentType.word())
                                        .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.List.of("guarida", "puerta", "fin"), b))
                                        .executes(ctx -> expedition(ctx.getSource(), StringArgumentType.getString(ctx, "distrito"),
                                                StringArgumentType.getString(ctx, "sitio"))))))
                // /hxh sinnombre [hondura]  → al Sin Nombre, con la Brújula y a nivel 100. También: grieta [prueba], fila <modo>, todo
                .then(Commands.literal("sinnombre")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> nameless(ctx.getSource(), "ir", "0"))
                        .then(Commands.literal("grieta")
                                .executes(ctx -> nameless(ctx.getSource(), "grieta", ""))
                                .then(Commands.argument("prueba", StringArgumentType.word())
                                        .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                java.util.Arrays.stream(com.myhunterxh.nameless.Rifts.Trial.values()).map(t -> t.id), b))
                                        .executes(ctx -> nameless(ctx.getSource(), "grieta", StringArgumentType.getString(ctx, "prueba")))))
                        .then(Commands.literal("fila")
                                .then(Commands.argument("modo", StringArgumentType.word())
                                        .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                java.util.Arrays.stream(com.myhunterxh.nameless.Row.Mode.values()).map(m -> m.id), b))
                                        .executes(ctx -> nameless(ctx.getSource(), "fila", StringArgumentType.getString(ctx, "modo")))))
                        .then(Commands.literal("todo").executes(ctx -> nameless(ctx.getSource(), "todo", "")))
                        .then(Commands.argument("hondura", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 1000))
                                .executes(ctx -> nameless(ctx.getSource(), "ir",
                                        "" + com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "hondura")))))
                // /hxh renacer  → el renacer sin pasar por el Palacio; /hxh renacer restaurar → deshace el último
                .then(Commands.literal("renacer")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> rebirth(ctx.getSource(), false))
                        .then(Commands.literal("restaurar").executes(ctx -> rebirth(ctx.getSource(), true))))
                // /hxh prestigio <0-5>  → como si hubieras renacido esas veces; con «equipo», también los objetos que se abren
                .then(Commands.literal("prestigio")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("veces", IntegerArgumentType.integer(0, com.myhunterxh.prestige.Mineral.values().length))
                                .executes(ctx -> prestige(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "veces"), false))
                                .then(Commands.literal("equipo")
                                        .executes(ctx -> prestige(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "veces"), true)))))
                .then(com.myhunterxh.company.ClanDebug.command())
                // /hxh voto  → hace el voto del tercer acto, o lo quita
                .then(Commands.literal("voto")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> vow(ctx.getSource())))
                // /hxh estrella <n>  → la experiencia de esa estrella y sus pruebas pasadas
                .then(Commands.literal("estrella")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("n", IntegerArgumentType.integer(0, 5)).executes(ctx -> star(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "n")))))
                // /hxh ritmo lento|normal|rapido  → a qué ritmo se juega en este mundo
                .then(Commands.literal("ritmo")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> pace(ctx.getSource(), null))
                        .then(Commands.argument("cual", StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.Arrays.stream(Pace.values()).map(Pace::id), b))
                                .executes(ctx -> pace(ctx.getSource(), StringArgumentType.getString(ctx, "cual")))))
                // /hxh coliseo [piso]  → te lleva al Coliseo (y lo levanta si aún no está), con ese piso ya superado
                .then(Commands.literal("coliseo")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> coliseum(ctx.getSource(), -1))
                        .then(Commands.argument("piso", IntegerArgumentType.integer(0, 250)).executes(ctx -> coliseum(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "piso")))))
                // /hxh choque  → en mitad de un combate de jefe: descansas y en tres segundos suelta uno de los ataques que chocan
                .then(Commands.literal("choque")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> clash(ctx.getSource())))
                // /hxh elemento <cuál>  → a quien miras le llega ese elemento, como si le hubieras dado con un Hatsu
                .then(Commands.literal("elemento")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("cual", StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(com.myhunterxh.hatsu.element.Element.values()).map(e -> e.id), b))
                                .executes(ctx -> element(ctx.getSource(), StringArgumentType.getString(ctx, "cual")))))
                // /hxh suceso <cuál>  → pasa ahí delante, sin esperar
                .then(Commands.literal("suceso")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("cual", StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.Arrays.stream(HappeningKind.values()).map(k -> k.id), b))
                                .executes(ctx -> happening(ctx.getSource(), StringArgumentType.getString(ctx, "cual")))))
                // /hxh escuadron <tamaño>|fuera  → un campamento ahí delante; fuera → recoge los que haya cerca
                .then(Commands.literal("escuadron")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.literal("fuera").executes(ctx -> squad(ctx.getSource(), null)))
                        .then(Commands.argument("cual", StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.Arrays.stream(com.myhunterxh.squad.SquadKind.values()).map(k -> k.id), b))
                                .executes(ctx -> squad(ctx.getSource(), StringArgumentType.getString(ctx, "cual")))))
                // /hxh lugar <puente|fortaleza|cuartel|bosque> [quién]  → te lleva al más cercano, con quien se le diga dentro
                .then(Commands.literal("lugar")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("cual", StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.Arrays.stream(com.myhunterxh.squad.Place.values()).map(k -> k.id), b))
                                .executes(ctx -> ground(ctx.getSource(), StringArgumentType.getString(ctx, "cual"), ""))
                                .then(Commands.argument("quien", StringArgumentType.word())
                                        .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.Arrays.stream(com.myhunterxh.squad.Faction.values()).map(k -> k.id()), b))
                                        .executes(ctx -> ground(ctx.getSource(), StringArgumentType.getString(ctx, "cual"), StringArgumentType.getString(ctx, "quien"))))))
                // /hxh rumor bien|mal|nada  → lo que se dice de ti estos días
                .then(Commands.literal("rumor")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.literal("bien").executes(ctx -> talk(ctx.getSource(), Talk.Word.GOOD)))
                        .then(Commands.literal("mal").executes(ctx -> talk(ctx.getSource(), Talk.Word.BAD)))
                        .then(Commands.literal("nada").executes(ctx -> talk(ctx.getSource(), Talk.Word.NONE))))
                // /hxh tunica  → la túnica y todas las pegatinas, para probar el taller
                .then(Commands.literal("tunica")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> robe(ctx.getSource())))
                // /hxh fusion <pareja> [armonía]  → te da esa pareja para probarla con la tecla de la habilidad nata; fuera → la quita
                .then(Commands.literal("fusion")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.literal("fuera").executes(ctx -> fusion(ctx.getSource(), "", 0)))
                        .then(Commands.argument("pareja", StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(com.myhunterxh.fusion.Pair.values()).map(x -> x.id), b))
                                .executes(ctx -> fusion(ctx.getSource(), StringArgumentType.getString(ctx, "pareja"), 100))
                                .then(Commands.argument("armonia", IntegerArgumentType.integer(0, 100))
                                        .executes(ctx -> fusion(ctx.getSource(), StringArgumentType.getString(ctx, "pareja"),
                                                IntegerArgumentType.getInteger(ctx, "armonia"))))))
                // /hxh nata  → abre otra vez la elección de habilidad nata
                .then(Commands.literal("nata")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> innate(ctx.getSource())))
                // /hxh atributo <nombre|todos> <0-100>  → fija un atributo para probar sus bonificaciones
                .then(Commands.literal("atributo")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("atributo", StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        java.util.stream.Stream.concat(java.util.stream.Stream.of("todos"),
                                                java.util.Arrays.stream(com.myhunterxh.nen.HunterAttribute.values())
                                                        .map(com.myhunterxh.nen.HunterAttribute::getSerialName)), b))
                                .then(Commands.argument("valor", IntegerArgumentType.integer(0, 100))
                                        .executes(ctx -> attribute(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "atributo"),
                                                IntegerArgumentType.getInteger(ctx, "valor"))))))
                .then(Commands.literal("hatsu")
                        .requires(s -> s.hasPermission(2))
                        // /hxh hatsu  → estado del arbol de paraguas para el tipo del jugador
                        .executes(ctx -> hatsuStatus(ctx.getSource()))
                        // /hxh hatsu unlock <umbrellaId>  → desbloquea la raiz de un paraguas
                        .then(Commands.literal("unlock")
                                .then(Commands.argument("umbrella", StringArgumentType.word())
                                        .executes(ctx -> hatsuUnlock(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "umbrella")))))
                        // /hxh hatsu learn <techniqueId>  → aprende una tecnica (sin gates)
                        .then(Commands.literal("learn")
                                .then(Commands.argument("technique", StringArgumentType.word())
                                        .executes(ctx -> hatsuLearn(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "technique")))))
                        // /hxh hatsu loyalty <mentorId> <amount>
                        .then(Commands.literal("loyalty")
                                .then(Commands.argument("mentor", StringArgumentType.word())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                                .executes(ctx -> hatsuLoyalty(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "mentor"),
                                                        IntegerArgumentType.getInteger(ctx, "amount"))))))
                        // /hxh hatsu uses <techniqueId> <amount>
                        .then(Commands.literal("uses")
                                .then(Commands.argument("technique", StringArgumentType.word())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                                .executes(ctx -> hatsuUses(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "technique"),
                                                        IntegerArgumentType.getInteger(ctx, "amount"))))))
                        // /hxh hatsu trust <mentorId>  → marca la misión de confianza como superada
                        .then(Commands.literal("trust")
                                .then(Commands.argument("mentor", StringArgumentType.word())
                                        .executes(ctx -> hatsuTrust(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "mentor")))))
                        // /hxh hatsu all  → aprende TODAS las técnicas (debug visual de todos los Hatsus)
                        .then(Commands.literal("all")
                                .executes(ctx -> hatsuAll(ctx.getSource())))));
    }

    /** Lleva a un lugar de la isla; da la llave y abre lo que haga falta. Para probar. */
    private static int island(CommandSourceStack source, String place) {
        ServerPlayer player = source.getPlayer();
        var site = com.myhunterxh.dimension.island.IslandSite.byId(place);
        if (player == null || site == null) {
            source.sendFailure(Component.literal("No existe ese lugar: " + place));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) debug(source);
        for (var zone : com.myhunterxh.dimension.island.IslandZone.values()) {
            if (!zone.boss.isEmpty() && zone.ordinal() <= site.zone.ordinal()) cap.markBossDefeated(zone.boss);
        }
        com.myhunterxh.island.IslandAccess.giveKey(player);
        NenCapabilityProvider.sync(player);
        if (!com.myhunterxh.dimension.Porpora.enter(player)) return 0;
        com.myhunterxh.dimension.Porpora.travel(player, site);
        source.sendSuccess(() -> Component.translatable(site.key()), true);
        return 1;
    }

    /** Lleva a un lugar del Continente Oscuro. Para probar. */
    private static int continent(CommandSourceStack source, String place) {
        ServerPlayer player = source.getPlayer();
        var site = com.myhunterxh.dimension.continent.ContinentSite.byId(place);
        if (player == null || site == null) {
            source.sendFailure(Component.literal("No existe ese lugar: " + place));
            return 0;
        }
        if (!NenCapabilityProvider.get(player).isNenUnlocked()) debug(source);
        if (!com.myhunterxh.expedition.ExpeditionAccess.visit(player, site)) {
            source.sendFailure(Component.literal("Ahora no se puede ir: termina antes el combate."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(site.id + " · " + site.x + ", " + site.floor + ", " + site.z), true);
        return 1;
    }

    /** El tercer acto, o el cuarto, por el distrito que se pida. No quita nada de lo que ya se tuviera. Para probar. */
    private static int expedition(CommandSourceStack source, String id, String where) {
        ServerPlayer player = source.getPlayer();
        var realm = com.myhunterxh.dimension.continent.Realm.byId(id);
        if (player == null || realm == null || !realm.isDistrict()) {
            source.sendFailure(Component.literal("No existe ese distrito: " + id));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        boolean outer = com.myhunterxh.expedition.Districts.isOuter(realm), lair = where.equals("guarida"), end = where.equals("fin");
        int act = outer ? com.myhunterxh.expedition.Districts.ACT_FOUR : com.myhunterxh.expedition.Districts.ACT_THREE;
        if (cap.innate().rebirths() < act) prestige(source, act, false);
        if (outer && where.equals("puerta")) com.myhunterxh.expedition.Districts.reachDoor(cap.expedition(), realm);
        else com.myhunterxh.expedition.Districts.reach(cap.expedition(), realm);
        com.myhunterxh.boss.Bosses.ordered().forEach(b -> cap.markBossDefeated(b.id()));
        var target = outer && where.equals("puerta") ? com.myhunterxh.expedition.Districts.door(realm) : com.myhunterxh.expedition.Districts.beacon(realm);
        if (outer && end) com.myhunterxh.expedition.Districts.finish(cap.expedition(), realm);
        if (end && realm == com.myhunterxh.dimension.continent.Realm.TIERRA_VIVA) target = com.myhunterxh.expedition.ActFour.mouth();
        if (lair && !realm.calamity.isEmpty()) {
            com.myhunterxh.expedition.Districts.seals(realm).forEach(cap.expedition()::light);
            target = com.myhunterxh.dimension.continent.ContinentSite.of(realm, com.myhunterxh.dimension.continent.ContinentSite.Kind.LAIR);
        }
        NenCapabilityProvider.sync(player);
        com.myhunterxh.network.ExpeditionSyncPacket.send(player);
        if (com.myhunterxh.story.StoryEncounters.isFighting(player) || com.myhunterxh.boss.BossArena.isInFight(player.getUUID())) {
            source.sendFailure(Component.literal("Ahora no se puede ir: termina antes el combate."));
            return 0;
        }
        com.myhunterxh.expedition.ExpeditionAccess.travel(player, target);
        source.sendSuccess(() -> Component.translatable(realm.key()), true);
        return 1;
    }

    /** El Sin Nombre sin haber llegado hasta él. Para probar. */
    private static int nameless(CommandSourceStack source, String what, String with) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) debug(source);
        if (cap.innate().rebirths() < 3) prestige(source, 3, false);
        var mode = com.myhunterxh.nameless.Row.Mode.byId(with);
        boolean done = switch (what) {
            case "grieta" -> com.myhunterxh.nameless.NamelessDebug.rift(player, with);
            case "fila" -> mode != null && com.myhunterxh.nameless.NamelessDebug.row(player, mode);
            case "todo" -> {
                com.myhunterxh.nameless.NamelessDebug.riches(player);
                yield true;
            }
            default -> {
                com.myhunterxh.nameless.NamelessDebug.go(player, Integer.parseInt(with));
                yield true;
            }
        };
        if (!done) {
            source.sendFailure(Component.literal("Ahora no se puede: termina antes el combate, o no existe eso."));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("nameless.myhunterxh.name"), true);
        return 1;
    }

    private static int happening(CommandSourceStack source, String what) {
        ServerPlayer player = source.getPlayer();
        HappeningKind kind = HappeningKind.byId(what);
        if (player == null || kind == null) {
            source.sendFailure(Component.translatable(player == null ? "cmd.myhunterxh.players_only" : "cmd.myhunterxh.unknown_happening"));
            return 0;
        }
        Happenings.summon(player, kind);
        return 1;
    }

    private static int squad(CommandSourceStack source, @org.jetbrains.annotations.Nullable String size) {
        ServerPlayer player = source.getPlayer();
        com.myhunterxh.squad.SquadKind kind = size == null ? null : com.myhunterxh.squad.SquadKind.byId(size);
        if (player == null || size != null && kind == null) {
            source.sendFailure(Component.translatable(player == null ? "cmd.myhunterxh.players_only" : "cmd.myhunterxh.unknown_squad"));
            return 0;
        }
        if (kind == null) com.myhunterxh.squad.Camps.drop(player);
        else com.myhunterxh.squad.Camps.summon(player, kind);
        return 1;
    }

    private static int ground(CommandSourceStack source, String which, String who) {
        ServerPlayer player = source.getPlayer();
        com.myhunterxh.squad.Place place = com.myhunterxh.squad.Place.byId(which);
        com.myhunterxh.squad.Faction holder = com.myhunterxh.squad.Faction.byId(who);
        String wrong = player == null ? "players_only" : place == null || !who.isEmpty() && holder == null ? "unknown_ground" : com.myhunterxh.squad.Grounds.visit(player, place, holder) ? "" : "ground_far";
        if (wrong.isEmpty()) return 1;
        source.sendFailure(Component.translatable("cmd.myhunterxh." + wrong));
        return 0;
    }

    private static int talk(CommandSourceStack source, Talk.Word word) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        Happenings.say(player, word);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.talk." + word.name().toLowerCase(java.util.Locale.ROOT)), true);
        return 1;
    }

    private static int rebirth(CommandSourceStack source, boolean undo) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        if (undo) {
            if (!com.myhunterxh.nen.innate.Rebirth.restore(player)) {
                source.sendFailure(Component.literal("No hay ninguna copia de antes de renacer."));
                return 0;
            }
            source.sendSuccess(() -> Component.literal("Vuelves a estar como antes de renacer."), true);
            return 1;
        }
        if (!NenCapabilityProvider.get(player).isNenUnlocked()) debug(source);
        com.myhunterxh.story.palace.PalaceStory.fall(player, "");
        return 1;
    }

    /** Una pareja sin tener todavía la bestia. Para probar: hasta que haya modelo no se puede elegir al renacer. */
    private static int fusion(CommandSourceStack source, String id, int harmony) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        com.myhunterxh.fusion.Pair pair = com.myhunterxh.fusion.Pair.byId(id);
        if (pair == null && !id.isEmpty()) {
            source.sendFailure(Component.translatable("fusion.myhunterxh.no.pair"));
            return 0;
        }
        if (!cap.isNenUnlocked()) debug(source);
        com.myhunterxh.fusion.Fusions.separate(player);
        cap.fusion().setPair(pair);
        cap.fusion().setWait(0);
        if (pair != null) cap.fusion().setHarmony(pair, harmony);
        com.myhunterxh.fusion.Fusions.sync(player);
        source.sendSuccess(() -> pair == null ? Component.translatable("cmd.myhunterxh.fusion.none")
                : Component.translatable("cmd.myhunterxh.fusion.set", Component.translatable(pair.key()), harmony), true);
        return 1;
    }

    private static int star(CommandSourceStack source, int n) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) debug(source);
        HunterRank rank = HunterRank.values()[HunterRank.HUNTER.ordinal() + n];
        cap.stars().load(cap.stars().nextLife());
        StarTrials.grant(cap, rank);
        cap.setHunterXP(rank.getXpThreshold());
        StarTrials.refresh(player);
        source.sendSuccess(() -> Component.literal(rank.getDisplayName()), true);
        return 1;
    }

    private static int pace(CommandSourceStack source, String id) {
        if (id != null) {
            Pace pace = java.util.Arrays.stream(Pace.values()).filter(p -> p.id().equals(id)).findFirst().orElse(null);
            if (pace == null) {
                source.sendFailure(Component.translatable("pace.myhunterxh.unknown", id));
                return 0;
            }
            NenConfig.COMMON.pace.set(pace);
            NenConfig.SPEC.save();
        }
        Pace now = Pace.current();
        source.sendSuccess(() -> Component.translatable("pace.myhunterxh.now", now.label(), Math.round(now.xp * 100), Math.round(now.trials * 100)), true);
        return 1;
    }

    private static int coliseum(CommandSourceStack source, int floor) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (floor >= 0) {
            cap.addArenaFloor(floor - cap.getArenaFloor());
            NenCapabilityProvider.sync(player);
        }
        com.myhunterxh.coliseum.Coliseum.of(player.server).want();
        boolean there = com.myhunterxh.coliseum.ColiseumTravel.bring(player);
        source.sendSuccess(() -> Component.translatable(there ? "coliseum.myhunterxh.name" : "coliseum.myhunterxh.not_yet"), false);
        return 1;
    }

    private static int clash(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        com.myhunterxh.boss.fight.BossBrain boss = player == null ? null : com.myhunterxh.boss.BossArena.brainOf(player.getUUID());
        if (boss == null) {
            source.sendFailure(Component.translatable(player == null ? "cmd.myhunterxh.players_only" : "cmd.myhunterxh.clash_none"));
            return 0;
        }
        com.myhunterxh.hatsu.clash.Clashes.rested(player);
        boss.clashSoon(60);
        return 1;
    }

    private static int element(CommandSourceStack source, String id) {
        ServerPlayer player = source.getPlayer();
        var target = player == null ? null : com.myhunterxh.hatsu.Aim.target(player, 32);
        for (var e : com.myhunterxh.hatsu.element.Element.values()) {
            if (target == null || !e.id.equals(id)) continue;
            com.myhunterxh.hatsu.element.Elements.touch(player, target, e);
            return 1;
        }
        source.sendFailure(Component.translatable(player == null ? "cmd.myhunterxh.players_only" : target == null ? "cmd.myhunterxh.element_nobody" : "cmd.myhunterxh.element_none", id));
        return 0;
    }

    private static int robe(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        for (com.myhunterxh.robe.Sticker s : com.myhunterxh.robe.Sticker.values()) NenCapabilityProvider.get(player).robe().earn(s);
        com.myhunterxh.robe.Robes.give(player);
        return 1;
    }

    private static int vow(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        boolean on = !cap.expedition().vow().isSworn();
        cap.expedition().setVow(on ? com.myhunterxh.expedition.Vow.SWORN : com.myhunterxh.expedition.Vow.NONE);
        com.myhunterxh.network.ExpeditionSyncPacket.send(player);
        source.sendSuccess(() -> Component.literal(on ? "Voto hecho." : "Voto quitado."), true);
        return 1;
    }

    private static int prestige(CommandSourceStack source, int times, boolean gear) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) debug(source);
        cap.innate().setRebirths(times);
        cap.expedition().beginLap(times); // en el tercer acto, los capítulos de las mafias ya buscan la semilla
        cap.innate().setBuild(cap.innate().build()); // con menos renaceres puede que ya no le lleguen los puntos
        if (gear) {
            for (var tool : com.myhunterxh.prestige.PrestigeTool.values()) if (tool.mineral.isKnownWith(times)) cap.prestige().add(tool);
        }
        NenCapabilityProvider.sync(player);
        com.myhunterxh.network.PrestigeSyncPacket.send(player);
        source.sendSuccess(() -> Component.literal("Prestigio " + times + "."), true);
        if (cap.innate().mustChoose()) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, com.myhunterxh.network.RebornPacket.CHOOSE);
        }
        return 1;
    }

    private static int innate(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) debug(source);
        var state = cap.innate();
        state.setBuild(null);
        state.setDevoured("", 0);
        if (!state.isReborn()) state.setRebirths(1);
        NenCapabilityProvider.sync(player);
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, com.myhunterxh.network.RebornPacket.CHOOSE);
        return 1;
    }

    /** Salta a un capítulo del arco 2. Sube la XP hasta el rango del capítulo si hace falta; nunca la baja. */
    private static int chapter(CommandSourceStack source, int number) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) debug(source);
        UnderworldChapter chapter = UnderworldChapter.values()[number - 1];
        cap.setHunterXP(Math.max(cap.getHunterXP(), chapter.rank.getXpThreshold()));
        StarTrials.grant(cap, chapter.rank);
        NenProgression.recalculate(cap);
        com.myhunterxh.story.underworld.UnderworldStory.jumpTo(player, chapter);
        source.sendSuccess(() -> Component.literal("Arco 2, capítulo " + number + ": " + chapter.title), true);
        return 1;
    }

    /** Deja al jugador listo para testear: nivel 30 (Ten/Ren/Zetsu), aura llena y tipo asignado. */
    private static int debug(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);

        boolean wasUnlocked = cap.isNenUnlocked();
        cap.setNenUnlocked(true);
        cap.setExamCompleted(true);
        if (!wasUnlocked) {
            cap.setNenType(NenAssignment.roll(player.getRandom()));
        }

        NenAssignment.ensureAffinity(cap, player.getRandom());

        // XP que da nivel 30 con la curva n^2*4 (nivel = floor(sqrt(xp/4)) + 1).
        cap.setHunterXP((30 - 1) * (30 - 1) * 4);
        StarTrials.grant(cap, HunterRank.fromXp(cap.getHunterXP(), true));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());

        // Rework de aprendizaje: deja los paraguas del tipo del jugador "abiertos en pequeñas medidas"
        // para poder inspeccionar el arbol — desbloquea el paraguas, aprende su raiz, da lealtad y deja
        // la raiz usada lo suficiente para tener la primera rama disponible.
        for (HatsuUmbrellas.Umbrella u : HatsuUmbrellas.forType(cap.getNenType())) {
            cap.addCompletedTrust(u.mentorId()); // confianza ganada (para probar el botón del mentor)
            cap.unlockUmbrella(u.id());
            cap.learnHatsu(u.rootTechniqueId());
            cap.addMentorContact(u.mentorId());
            cap.addMentorLoyalty(u.mentorId(), 40);
            for (int i = 0; i < 30; i++) cap.incrementAbilityUsage(u.rootTechniqueId());
        }
        // Materiales para probar el aprendizaje de ramas avanzadas.
        player.getInventory().add(new ItemStack(ModItems.NEN_GEM.get(), 16));
        player.getInventory().add(new ItemStack(ModItems.STAR_FRAGMENT.get(), 4));

        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.debug",
                cap.getHunterLevel(),
                Component.translatable(cap.getNenType().getTranslationKey()),
                String.format("%.0f", cap.getCurrentAura()),
                String.format("%.0f", cap.getMaxAura())), true);
        return 1;
    }

    private static int status(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.no_nen"), false);
            return 1;
        }
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.status",
                Component.translatable(cap.getNenType().getTranslationKey()),
                String.format("%.1f", cap.getCurrentAura()),
                String.format("%.1f", cap.getMaxAura()),
                cap.getHunterLevel(),
                Component.translatable(cap.getHunterRank().getTranslationKey()),
                Component.translatable(cap.getActiveTechnique().getTranslationKey()),
                cap.getHunterXP()), false);
        return 1;
    }

    /** Lista los logros de Nen con su progreso y estado (completado / pendiente). */
    private static int achievements(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("cmd.myhunterxh.players_only"));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.no_nen"), false);
            return 1;
        }
        int done = cap.getCompletedAchievements().size();
        int total = com.myhunterxh.nen.system.NenAchievements.values().length;
        source.sendSuccess(() -> Component.translatable(
                "cmd.myhunterxh.nen.achievements_header", done, total), false);
        for (com.myhunterxh.nen.system.NenAchievements a
                : com.myhunterxh.nen.system.NenAchievements.values()) {
            boolean completed = cap.isAchievementCompleted(a.id);
            String line = completed
                    ? "§a✔ " + a.title + " §7- " + a.description
                    : "§7✖ §f" + a.title + " §8(" + a.format(a.progress(cap)) + "/" + a.format(a.threshold)
                            + ") §7- " + a.description + " §8[+" + a.xpReward + " XP]";
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return 1;
    }

    private static int unlock(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setNenUnlocked(true);
        cap.setExamCompleted(true);
        cap.setNenType(NenAssignment.roll(player.getRandom()));
        NenAssignment.ensureAffinity(cap, player.getRandom());
        cap.setCurrentAura(cap.getMaxAura());
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.unlocked",
                Component.translatable(cap.getNenType().getTranslationKey())), true);
        return 1;
    }

    private static int addXp(CommandSourceStack source, int amount) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        int got = cap.addHunterXP(amount);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.addxp", got, cap.getHunterXP()), true);
        return 1;
    }

    private static int setType(CommandSourceStack source, String typeName) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        NenType type = NenType.byName(typeName);
        cap.setNenType(type);
        NenAssignment.ensureAffinity(cap, player.getRandom());
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.settype",
                Component.translatable(type.getTranslationKey())), true);
        return 1;
    }

    /** Imprime el estado del arbol de paraguas para el tipo de Nen del jugador (inspeccion de testeo). */
    private static int hatsuStatus(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        NenType type = cap.getNenType();
        source.sendSuccess(() -> Component.literal("§6Paraguas de Hatsu para tu tipo (§e"
                + type.name() + "§6):"), false);
        source.sendSuccess(() -> Component.literal("§7Puntos de habilidad: §b"
                + HatsuUpgrades.pointsAvailable(cap) + "§7/" + HatsuUpgrades.pointsTotal(cap)
                + " §8(gastados " + HatsuUpgrades.pointsSpent(cap) + ")"), false);
        for (HatsuUmbrellas.Umbrella u : HatsuUmbrellas.forType(type)) {
            boolean unlocked = cap.hasUnlockedUmbrella(u.id());
            int loyalty = cap.getMentorLoyalty(u.mentorId());
            source.sendSuccess(() -> Component.literal("§b" + u.display() + " §7[" + u.id() + "]"
                    + " §8(" + u.mentorId() + ", lealtad " + loyalty + ") "
                    + (unlocked ? "§a✔ desbloqueado" : "§c✖ bloqueado")), false);
            for (HatsuUmbrellas.Node n : u.nodes()) {
                boolean learned = cap.hasLearnedHatsu(n.techniqueId());
                boolean ready = com.myhunterxh.mentor.Learning.ready(player, cap, u, n);
                String state = learned ? "§a✔ aprendida" : ready ? "§e○ disponible" : "§7✖ bloqueada";
                String reqStr = com.myhunterxh.mentor.Learning.needs(player, cap, u, n).stream()
                        .map(need -> need.what().getString() + " " + need.amount()).collect(java.util.stream.Collectors.joining(", "));
                source.sendSuccess(() -> Component.literal("  §7- §f" + n.techniqueId()
                        + " " + state + " §8(" + reqStr + ")"), false);
            }
        }
        return 1;
    }

    private static int hatsuUnlock(CommandSourceStack source, String umbrellaId) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        HatsuUmbrellas.Umbrella u = HatsuUmbrellas.byId(umbrellaId);
        if (u == null) {
            source.sendFailure(Component.literal("§cParaguas desconocido: " + umbrellaId));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.unlockUmbrella(u.id());
        cap.learnHatsu(u.rootTechniqueId());
        cap.addMentorContact(u.mentorId());
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.literal("§aDesbloqueado paraguas §b" + u.display()
                + " §a(raíz: " + u.rootTechniqueId() + ")"), true);
        return 1;
    }

    private static int hatsuLearn(CommandSourceStack source, String techniqueId) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        HatsuTechnique tech = HatsuRegistry.get(techniqueId);
        if (tech == null) {
            source.sendFailure(Component.literal("§cTécnica desconocida: " + techniqueId));
            return 0;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.learnHatsu(techniqueId);
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.literal("§aAprendida (debug): §f" + techniqueId), true);
        return 1;
    }

    private static int hatsuLoyalty(CommandSourceStack source, String mentorId, int amount) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.addMentorContact(mentorId);
        cap.addMentorLoyalty(mentorId, amount);
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.literal("§aLealtad con §f" + mentorId + " §a= "
                + cap.getMentorLoyalty(mentorId)), true);
        return 1;
    }

    private static int hatsuUses(CommandSourceStack source, String techniqueId, int amount) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        for (int i = 0; i < amount; i++) cap.incrementAbilityUsage(techniqueId);
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.literal("§aUsos de §f" + techniqueId + " §a= "
                + cap.getAbilityUsage(techniqueId)), true);
        return 1;
    }

    /** Debug: aprende TODAS las técnicas y desbloquea todos los paraguas/confianza, para verlas todas. */
    private static int hatsuAll(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        int n = 0;
        for (HatsuTechnique t : HatsuRegistry.all()) {
            if (!cap.hasLearnedHatsu(t.id())) n++;
            cap.learnHatsu(t.id());
        }
        for (HatsuUmbrellas.Umbrella u : HatsuUmbrellas.all()) {
            cap.unlockUmbrella(u.id());
            cap.addCompletedTrust(u.mentorId());
            cap.addMentorContact(u.mentorId());
            for (HatsuUpgrades.Upgrade up : HatsuUpgrades.forUmbrella(u.id())) {
                cap.addLearnedUpgrade(up.id());
            }
        }
        NenCapabilityProvider.sync(player);
        final int learned = n;
        source.sendSuccess(() -> Component.literal("§aAprendidas TODAS las técnicas (§f" + learned
                + " nuevas§a) y desbloqueados todos los paraguas."), true);
        return 1;
    }

    private static int hatsuTrust(CommandSourceStack source, String mentorId) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.addCompletedTrust(mentorId);
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.literal("§aConfianza ganada con §f" + mentorId), true);
        return 1;
    }

    /** Fija el valor: primero lo entrenado y, si no llega, el resto en puntos. */
    private static int attribute(CommandSourceStack source, String name, int value) {
        ServerPlayer player = source.getPlayer();
        com.myhunterxh.nen.HunterAttribute only = com.myhunterxh.nen.HunterAttribute.byName(name);
        if (player == null || (only == null && !"todos".equals(name))) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        int trained = Math.min(value, com.myhunterxh.common.config.NenConfig.COMMON.attrTrainedMax.get());
        for (com.myhunterxh.nen.HunterAttribute a : com.myhunterxh.nen.HunterAttribute.values()) {
            if (only != null && a != only) continue;
            cap.setAttributeEffort(a, com.myhunterxh.nen.system.HunterAttributes.effortFor(trained));
            cap.setAttributePoints(a, value - trained);
        }
        NenProgression.recalculate(cap);
        com.myhunterxh.nen.system.HunterAttributes.apply(player, cap);
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.attribute_set", name, value), true);
        return 1;
    }

    private static int reset(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setNenUnlocked(false);
        cap.setExamCompleted(false);
        com.myhunterxh.nen.technique.Stances.off(player, cap);
        cap.setHunterXP(0);
        cap.stars().load(cap.stars().nextLife());
        cap.setHunterSpecialization(0);
        for (com.myhunterxh.nen.HunterAttribute a : com.myhunterxh.nen.HunterAttribute.values()) {
            cap.setAttributeEffort(a, 0);
            cap.setAttributePoints(a, 0);
            cap.setAttributeEffortToday(a, 0);
        }
        cap.setAttributePointsEarned(0);
        cap.setStoryStage(0);
        cap.setStoryChapter("");
        cap.setStoryProgress(0);
        cap.setStoryChoice("");
        cap.setCurrentAura(0);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(player);
        source.sendSuccess(() -> Component.translatable("cmd.myhunterxh.nen.reset"), true);
        return 1;
    }
}
