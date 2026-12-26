package com.myhunterxh.client.dev;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.clash.ClientClash;
import com.myhunterxh.client.party.ClientParty;
import com.myhunterxh.client.screen.CharacterCreationScreen;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.nen.HunterClan;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.ChargedHatsuPacket;
import com.myhunterxh.network.ClashPacket;
import com.myhunterxh.network.NenTechniquePacket;
import com.myhunterxh.network.SaveRobePacket;
import com.myhunterxh.network.SetLoadoutPacket;
import com.myhunterxh.network.StartChargePacket;
import com.myhunterxh.network.SubmitCharacterPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Dos clientes de verdad en un servidor aparte que lleva el {@code .jar} instalado, como al jugar con alguien. Uno ({@code conectado}) lo
 * lleva todo con órdenes de operador; el otro ({@code compania}) solo está, se deja ver y espera a que el servidor se cierre. Lo monta
 * {@code .github/probar-conectados.sh}. Mira lo que en una partida de un jugador no se puede ver: que los mensajes lleguen escritos, que cada
 * cual vea al otro como es y que al volver a entrar no se haya perdido nada.
 */
final class ConnectedCheck {

    static final String PLAYER = "conectado", GUEST = "compania";
    private static final String GUEST_NAME = "Otra";
    private static final Set<String> SCREENS = Set.of("hunter_phone", "hunter_card", "nen_book", "hunter_computer", "card_book", "gacha_token");
    private static final Set<String> BLOCKS = Set.of("mission_board", "jenny_vault", "alchemy_table", "nen_forge");
    private static final Set<String> PEOPLE = Set.of("comerciante_ambulante", "gon");

    private static boolean asked;
    private static boolean entered;
    private static Vec3 from = Vec3.ZERO;
    private static double arrived;
    private static double lowest;
    private static float before;
    private static int level;
    private static int known;
    /** La otra persona ya ha dicho quién es. Antes, una orden que le abra otra pantalla le taparía la pregunta. */
    private static boolean ready;
    private static final String READY = "ya estoy", CLASH = "a cargar", CLASHING = "blood_lance";
    /** Ticks que lleva la compañía con lo del choque, o -1 si aún no se lo han pedido. */
    private static int asking = -1;

    private ConnectedCheck() {}

    static boolean isOn() { return ClientCheck.PART.equals(PLAYER) || ClientCheck.PART.equals(GUEST); }

    // ── Entrar ────────────────────────────────────────────────────────────────

    /** Sin partida: entra en el servidor, o cuenta por qué lo ha echado. */
    static void outside(Minecraft mc) {
        if (mc.screen instanceof DisconnectedScreen) {
            // A la compañía la echa el servidor al cerrarse: es lo que está esperando.
            if (!entered || !ClientCheck.PART.equals(GUEST)) ClientCheck.error("El servidor lo echa: " + mc.screen.getNarrationMessage().getString());
            ClientCheck.finish(mc);
            return;
        }
        if (asked || mc.getOverlay() != null || mc.screen == null) return;
        asked = true;
        ConnectScreen.startConnecting(mc.screen, mc, ServerAddress.parseString("localhost"), new ServerData("prueba", "localhost", ServerData.Type.OTHER), false, null);
    }

    static void plan(Minecraft mc) {
        entered = true;
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent e) -> {
            ready |= e.getMessage().getString().contains(READY);
            if (e.getMessage().getString().contains(CLASH)) asking = 0;
        });
        until("no se le pregunta quién es", 600, () -> mc.screen instanceof CharacterCreationScreen, () -> {
            ClientCheck.photo(mc, "red-" + ClientCheck.PART + "-personaje");
            mc.setScreen(null);
            send(new SubmitCharacterPacket(List.of(0, 1, 2), HunterClan.values()[1].name()));
        });
        until("no le llega su personaje", 200, () -> cap(mc).isCharacterCreated(), () -> mc.setScreen(null));
        if (ClientCheck.PART.equals(GUEST)) {
            guest(mc);
            return;
        }
        meet(mc);
        fight(mc);
        screens(mc);
        trips(mc);
        comeBack(mc);
        ClientCheck.then(20, () -> ClientCheck.finish(mc));
    }

    // ── Los dos juntos ────────────────────────────────────────────────────────

    private static void meet(Minecraft mc) {
        until("no le dan permisos", 1_200, () -> mc.player.hasPermissions(2), () -> run(mc, "hxh debug"));
        until("no le llega su Nen", 200, () -> cap(mc).isNenUnlocked() && cap(mc).getHunterLevel() >= 30 && cap(mc).getNenType() != NenType.UNKNOWN,
                () -> run(mc, "hxh hatsu all"));
        until("no le llegan sus Hatsus", 200, () -> cap(mc).getLearnedHatsu().size() > 50, () -> { });
        until("no ve entrar a la otra persona", 3_600, () -> ready && other(mc) != null, () -> {
            run(mc, "execute as " + GUEST_NAME + " run hxh debug");
            run(mc, "execute as " + GUEST_NAME + " run hxh tunica");
            run(mc, "gamemode survival " + GUEST_NAME);
            beside(mc);
        });
        until("no ve el aura de la otra persona", 600, () -> other(mc) != null && lit(NenCapabilityProvider.get(other(mc))), () -> { });
        until("no ve la túnica de la otra persona", 600, () -> other(mc) != null && NenCapabilityProvider.get(other(mc)).robe().isWorn(), () -> beside(mc));
        ClientCheck.then(30, () -> ClientCheck.photo(mc, "red-la-otra"));
    }

    /** Frente a frente, a dos pasos. */
    private static void beside(Minecraft mc) {
        run(mc, "tp @s ~ ~ ~ 0 5");
        run(mc, "execute at @s run tp " + GUEST_NAME + " ~ ~ ~2.4 180 0");
    }

    private static boolean lit(INenCapability cap) { return cap.isNenActivated() && cap.getActiveTechnique() != NenTechnique.NONE; }

    // ── Pegarse, lanzar y un jefe ─────────────────────────────────────────────

    private static void fight(Minecraft mc) {
        ClientCheck.then(20, () -> {
            before = other(mc) == null ? 0 : other(mc).getHealth();
            hit(mc);
        });
        until("un golpe a otra persona no le quita vida", 60, () -> other(mc) != null && other(mc).getHealth() < before, () -> { });
        ClientCheck.then(20, () -> send(new SetLoadoutPacket(List.of("nen_ball", "nen_wave", "aura_burst"))));
        until("la barra de Hatsus no se queda como se deja", 100, () -> cap(mc).getEquippedHatsus().contains("nen_ball"), () -> {
            run(mc, "execute at @s run tp " + GUEST_NAME + " ~4 ~ ~ 90 0"); // fuera de la línea de tiro
            before = cap(mc).getCurrentAura();
        });
        ClientCheck.then(20, () -> send(new ChargedHatsuPacket("nen_ball", 40)));
        ClientCheck.when(() -> any(mc, NenProjectile.class), 40, () -> {
            if (!any(mc, NenProjectile.class)) ClientCheck.error("no se ve el proyectil de un Hatsu");
            ClientCheck.photo(mc, "red-hatsu");
        }, 0);
        until("lanzar un Hatsu no gasta aura", 60, () -> cap(mc).getCurrentAura() < before - 1, () -> { });
        clash(mc);
        together(mc);
        // Un jefe: la arena, sus avisos en el suelo y la vuelta a casa.
        ClientCheck.then(20, () -> {
            run(mc, "gamemode creative");
            run(mc, "greedisland fight hisoka");
        });
        until("no aparece el jefe", 600, () -> any(mc, MentorEntity.class), () -> { });
        ClientCheck.then(220, () -> ClientCheck.photo(mc, "red-jefe"));
        ClientCheck.then(1, () -> run(mc, "kill @e[type=myhunterxh:hisoka]"));
        until("al vencer a un jefe no se vuelve a casa", 1_200, () -> dimension(mc).equals("overworld"), () -> mc.setScreen(null));
    }

    /** En el mismo grupo: se ven, no se hacen daño, el Teléfono lo enseña y un duelo deja pelearse sin que muera nadie. */
    private static void together(Minecraft mc) {
        ClientCheck.then(20, () -> {
            run(mc, "effect give " + GUEST_NAME + " minecraft:instant_health 1 10");
            beside(mc);
            run(mc, "grupo invitar " + GUEST_NAME);
        });
        ClientCheck.then(20, () -> run(mc, "execute as " + GUEST_NAME + " run grupo aceptar"));
        until("no ve a quien va en su grupo", 200, () -> ClientParty.others().size() == 1 && ClientParty.others().getFirst().health() > 0, () -> { });
        ClientCheck.then(20, () -> {
            ClientCheck.photo(mc, "red-grupo");
            before = other(mc) == null ? 0 : other(mc).getHealth();
            hit(mc);
        });
        ClientCheck.then(20, () -> {
            if (other(mc) != null && other(mc).getHealth() < before) ClientCheck.error("yendo en el mismo grupo se hacen daño");
            run(mc, "nenduel " + GUEST_NAME);
        });
        ClientCheck.then(20, () -> run(mc, "execute as " + GUEST_NAME + " run nenduel accept"));
        ClientCheck.then(90, () -> {
            ClientCheck.photo(mc, "red-duelo");
            before = other(mc) == null ? 0 : other(mc).getHealth();
            hit(mc);
        });
        until("en un duelo no se pueden hacer daño", 60, () -> other(mc) != null && other(mc).getHealth() < before, () -> run(mc, "execute at @s run tp " + GUEST_NAME + " ~40 ~ ~"));
        until("al salir del círculo no recupera la vida", 60, () -> ClientParty.others().stream().anyMatch(m -> m.health() >= before), () -> beside(mc));
        ClientCheck.then(1, () -> run(mc, "grupo salir"));
        until("al salir del grupo se sigue viendo", 100, () -> !ClientParty.isIn(), () -> { });
    }

    private static void hit(Minecraft mc) {
        if (other(mc) == null) return;
        mc.gameMode.attack(mc.player, other(mc));
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    /** Un choque entre las dos personas, cada una en su ordenador: sueltan, llevan el compás y a quien pierde le llega lo de la otra. */
    private static void clash(Minecraft mc) {
        ClientCheck.then(20, () -> {
            run(mc, "execute as " + GUEST_NAME + " run hxh hatsu all");
            // Una bola cargada tumba de un golpe, y a quien ha caído ya no se le ve la vida.
            run(mc, "attribute " + GUEST_NAME + " minecraft:generic.max_health base set 1000");
            run(mc, "effect give " + GUEST_NAME + " minecraft:instant_health 1 10");
            beside(mc);
            mc.player.connection.sendChat(CLASH);
        });
        ClientCheck.then(30, () -> {
            before = other(mc) == null ? 0 : other(mc).getHealth();
            send(new StartChargePacket(CLASHING));
        });
        until("no puede chocar con quien está cargando enfrente", 160, () -> ClientClash.readyFor() >= 0, () -> send(new ChargedHatsuPacket(CLASHING, 40)));
        // Sin esperar de más: el primer compás llega antes de un segundo.
        ClientCheck.when(ClientClash::isOn, 60, () -> { if (!ClientClash.isOn()) ClientCheck.error("sueltan los dos y no chocan"); }, 0);
        for (int i = 1; i <= NenConfig.COMMON.clashBeats.get(); i++) {
            int beat = i;
            ClientCheck.when(() -> ClientClash.isAt(beat), 40, () -> {
                if (ClientClash.isAt(beat)) ClientClash.press();
                // En el último: hacer la foto para un momento el juego y descuadraría el siguiente.
                if (beat == NenConfig.COMMON.clashBeats.get()) ClientCheck.photo(mc, "red-choque");
            }, 0);
        }
        until("lleva bien el compás y no gana", 80, () -> ClientClash.state() == ClashPacket.State.WON, () -> { });
        until("a quien pierde un choque no le llega nada", 60, () -> other(mc) != null && other(mc).getHealth() < before, () -> { });
        ClientCheck.then(1, () -> run(mc, "attribute " + GUEST_NAME + " minecraft:generic.max_health base set 20"));
    }

    // ── Pantallas que abre el servidor ────────────────────────────────────────

    private static void screens(Minecraft mc) {
        for (String id : SCREENS) {
            ClientCheck.then(10, () -> {
                mc.setScreen(null);
                run(mc, "item replace entity @s weapon.mainhand with myhunterxh:" + id);
            });
            until("no le dan " + id, 100, () -> BuiltInRegistries.ITEM.getKey(mc.player.getMainHandItem().getItem()).getPath().equals(id),
                    () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
            opens(mc, id);
        }
        ClientCheck.then(10, () -> run(mc, "clear @s"));
        for (String id : BLOCKS) {
            BlockPos[] at = {BlockPos.ZERO};
            ClientCheck.then(10, () -> {
                at[0] = mc.player.blockPosition().south(2);
                run(mc, "setblock " + at[0].getX() + " " + at[0].getY() + " " + at[0].getZ() + " myhunterxh:" + id);
            });
            until("no se pone " + id, 100, () -> BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(at[0]).getBlock()).getPath().equals(id),
                    () -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at[0]), Direction.NORTH, at[0], false)));
            opens(mc, id);
            ClientCheck.then(1, () -> run(mc, "setblock " + at[0].getX() + " " + at[0].getY() + " " + at[0].getZ() + " air"));
        }
        for (String id : PEOPLE) {
            ClientCheck.then(10, () -> run(mc, "summon myhunterxh:" + id + " ~ ~ ~2 {NoAI:1b}"));
            until("no aparece " + id, 100, () -> named(mc, id) != null, () -> {
                if (named(mc, id) != null) mc.gameMode.interact(mc.player, named(mc, id), InteractionHand.MAIN_HAND);
            });
            opens(mc, id);
            ClientCheck.then(1, () -> run(mc, "kill @e[type=myhunterxh:" + id + "]"));
        }
    }

    /** Lo que se acaba de usar abre su pantalla cuando contesta el servidor. */
    private static void opens(Minecraft mc, String id) {
        until(id + " no abre nada", 100, () -> mc.screen != null, () -> { });
        ClientCheck.then(16, () -> {
            mc.getToasts().clear();
            ClientCheck.photo(mc, "red-" + id);
            mc.setScreen(null);
        });
    }

    private static Entity named(Minecraft mc, String id) {
        for (Entity e : mc.level.entitiesForRendering()) if (BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals(id)) return e;
        return null;
    }

    // ── Viajar ────────────────────────────────────────────────────────────────

    private static void trips(Minecraft mc) {
        trip(mc, "hxh isla santuario", "porpora");
        ClientCheck.then(1, () -> run(mc, "execute as " + GUEST_NAME + " run hxh isla santuario"));
        until("en Pórpora no se ve a quien llega después", 1_200, () -> other(mc) != null, () -> { });
        trip(mc, "hxh continente campamento", "porpora");
        trip(mc, "hxh sinnombre", "sin_nombre");
        trip(mc, "hxh coliseo 10", "overworld");
    }

    /** Un viaje largo de verdad: con el terreno llegando por la red, no se hunde ni se queda a medias. */
    private static void trip(Minecraft mc, String how, String where) {
        ClientCheck.then(20, () -> {
            mc.setScreen(null);
            from = mc.player.position();
            arrived = lowest = Double.NaN;
            run(mc, how);
        });
        until(how + " no llega", 2_400, () -> {
            if (!dimension(mc).equals(where) || mc.player.position().distanceTo(from) < 40) return false;
            double y = mc.player.getY();
            if (Double.isNaN(arrived)) arrived = lowest = y;
            lowest = Math.min(lowest, y);
            return mc.player.onGround() && mc.level.getChunkSource().hasChunk(mc.player.chunkPosition().x, mc.player.chunkPosition().z);
        }, () -> {
            MyHunterXH.LOGGER.info("VIAJE en red | {} | llega a {} y como mucho baja {}", how, arrived, arrived - lowest);
            if (arrived - lowest > 2) ClientCheck.error(how + ": al llegar se hunde " + (arrived - lowest) + " bloques");
        });
        ClientCheck.then(80, () -> {
            mc.setScreen(null);
            ClientCheck.photo(mc, "red-" + how.replace("hxh ", "").replace(' ', '-'));
        });
    }

    // ── Salir y volver ────────────────────────────────────────────────────────

    private static void comeBack(Minecraft mc) {
        ClientCheck.then(40, () -> {
            level = cap(mc).getHunterLevel();
            known = cap(mc).getLearnedHatsu().size();
            asked = false;
            ClientCheck.quit(mc);
        });
        until("al volver a entrar no tiene lo que tenía", 400, () -> cap(mc).getHunterLevel() == level && cap(mc).getLearnedHatsu().size() == known && level > 0,
                () -> MyHunterXH.LOGGER.info("VUELTA: nivel {} y {} Hatsus, igual que al salir", level, known));
        ClientCheck.then(20, () -> {
            if (mc.screen instanceof CharacterCreationScreen) ClientCheck.error("al volver a entrar le pregunta otra vez quién es");
        });
    }

    // ── La compañía ───────────────────────────────────────────────────────────

    /** Se deja ver y espera. */
    private static void guest(Minecraft mc) {
        until("no le llega su Nen", 6_000, () -> {
            if (mc.player.tickCount % 60 == 0 && !cap(mc).isNenUnlocked()) mc.player.connection.sendChat(READY);
            return cap(mc).isNenUnlocked();
        }, () -> send(new NenTechniquePacket(NenTechniquePacket.Action.REN)));
        until("no le llega su túnica", 600, () -> cap(mc).robe().isOwned(), () -> {
            mc.setScreen(null);
            send(SaveRobePacket.of(cap(mc).robe().design(), true, false, List.of()));
        });
        until("no ve a la primera persona", 600, () -> mc.level.players().size() > 1, () -> { });
        ClientCheck.then(60, () -> ClientCheck.photo(mc, "red-la-primera"));
        ClientCheck.when(() -> {
            if (mc.screen != null) mc.setScreen(null);
            if (mc.player.tickCount % 100 == 0 && !lit(cap(mc))) send(new NenTechniquePacket(NenTechniquePacket.Action.TEN));
            if (asking >= 0) charge(mc);
            return false;
        }, Integer.MAX_VALUE, () -> { });
    }

    /** Se lo han pedido: carga mirando a la otra persona, y tiene que verse trabada sin haber soltado ella. */
    private static void charge(Minecraft mc) {
        if (++asking == 20) send(new StartChargePacket(CLASHING));
        boolean on = ClientClash.isOn();
        if (on || asking > 400) {
            if (!on) ClientCheck.error("la otra persona suelta y ella no se entera del choque");
            asking = -1;
        }
    }

    // ── Herramientas ──────────────────────────────────────────────────────────

    /** Espera a que se cumpla y sigue; si no se cumple a tiempo, es un fallo. */
    private static void until(String what, int most, BooleanSupplier ok, Runnable then) {
        ClientCheck.when(ok, most, () -> {
            if (!ok.getAsBoolean()) ClientCheck.error(what);
            then.run();
        });
    }

    private static INenCapability cap(Minecraft mc) { return NenCapabilityProvider.get(mc.player); }

    private static void run(Minecraft mc, String command) { mc.player.connection.sendCommand(command); }

    private static void send(CustomPacketPayload what) { PacketDistributor.sendToServer(what); }

    private static String dimension(Minecraft mc) { return mc.level.dimension().location().getPath(); }

    private static Player other(Minecraft mc) {
        for (Player p : mc.level.players()) if (p != mc.player && p.getGameProfile().getName().equals(GUEST_NAME)) return p;
        return null;
    }

    private static boolean any(Minecraft mc, Class<? extends Entity> type) {
        for (Entity e : mc.level.entitiesForRendering()) if (type.isInstance(e)) return true;
        return false;
    }
}
