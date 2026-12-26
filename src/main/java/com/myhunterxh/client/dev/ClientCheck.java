package com.myhunterxh.client.dev;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.client.GroundWait;
import com.myhunterxh.client.clash.ClientClash;
import com.myhunterxh.client.hud.TitleFit;
import com.myhunterxh.client.happening.ClientHappening;
import com.myhunterxh.client.party.ClientParty;
import com.myhunterxh.client.pose.CastPoses;
import com.myhunterxh.client.render.GroupAuraRenderer;
import com.myhunterxh.client.render.HeraldText;
import com.myhunterxh.client.render.Trails;
import com.myhunterxh.client.render.Pixels;
import com.myhunterxh.client.render.PlotPlacer;
import com.myhunterxh.client.screen.ClanNameScreen;
import com.myhunterxh.client.screen.ClanScreen;
import com.myhunterxh.dimension.Landing;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import com.myhunterxh.client.screen.ColiseumScreen;
import com.myhunterxh.client.screen.HuntmasterScreen;
import com.myhunterxh.client.screen.StarTrialScreen;
import com.myhunterxh.coliseum.Coliseum;
import com.myhunterxh.coliseum.ColiseumTravel;
import com.myhunterxh.client.speech.ClientSpeech;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.config.Pace;
import com.myhunterxh.company.Building;
import com.myhunterxh.gametest.ClosingWatch;
import com.myhunterxh.happening.HappeningKind;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.happening.Talk;
import com.myhunterxh.network.PhoneActionPacket;
import com.myhunterxh.hatsu.CastAnim;
import com.myhunterxh.hunt.Trick;
import com.myhunterxh.nameless.Row;
import com.myhunterxh.nameless.NamelessTrip;
import com.myhunterxh.nameless.NamelessDebug;
import com.myhunterxh.nameless.Favor;
import com.myhunterxh.nameless.Echoes;
import com.myhunterxh.client.screen.NamelessScreen;
import com.myhunterxh.client.screen.FavorScreen;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.company.BuildingKind;
import com.myhunterxh.company.Clan;
import com.myhunterxh.company.ClanDebug;
import com.myhunterxh.company.Clans;
import com.myhunterxh.company.Dispatch;
import com.myhunterxh.company.Escort;
import com.myhunterxh.company.Member;
import com.myhunterxh.company.Mission;
import com.myhunterxh.client.fusion.ClientFusion;
import com.myhunterxh.client.fusion.FusionScreenFx;
import com.myhunterxh.client.screen.ForgeScreen;
import com.myhunterxh.client.screen.FusionScreen;
import com.myhunterxh.fusion.Fusions;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.StarState;
import com.myhunterxh.nen.system.HeavensArena;
import com.myhunterxh.network.FusionActionPacket;
import com.myhunterxh.client.screen.GearScreen;
import com.myhunterxh.client.screen.MirrorScreen;
import com.myhunterxh.client.screen.GroundScreen;
import com.myhunterxh.client.screen.HarvestScreen;
import com.myhunterxh.client.screen.HuntBookScreen;
import com.myhunterxh.client.screen.ContinentMapScreen;
import com.myhunterxh.common.registry.ContinentBlocks;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.expedition.BreathEncounter;
import com.myhunterxh.expedition.BreathSaplingBlock;
import com.myhunterxh.expedition.BreathTree;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.expedition.ExpeditionEvents;
import com.myhunterxh.expedition.ExpeditionState;
import com.myhunterxh.expedition.WallCall;
import com.myhunterxh.network.ExpeditionSyncPacket;
import com.myhunterxh.network.OpenContinentMapPacket;
import com.myhunterxh.network.PartyPacket;
import com.myhunterxh.squad.Camps;
import com.myhunterxh.squad.Faction;
import com.myhunterxh.squad.Place;
import com.myhunterxh.squad.SquadKind;
import com.myhunterxh.squad.Stance;
import com.myhunterxh.story.Speech;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.entity.CarcassEntity;
import com.myhunterxh.expedition.ExpeditionAccess;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.HuntForge;
import com.myhunterxh.hunt.HuntSet;
import com.myhunterxh.hunt.HuntState;
import com.myhunterxh.hunt.Marks;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.hunt.alpha.AlphaEntity;
import com.myhunterxh.hunt.alpha.AlphaKind;
import com.myhunterxh.items.HuntPartItem;
import com.myhunterxh.network.HarvestResultPacket;
import com.myhunterxh.network.HuntSyncPacket;
import com.myhunterxh.network.OpenGroundPacket;
import com.myhunterxh.network.OpenHarvestPacket;
import net.minecraft.world.entity.LivingEntity;
import com.myhunterxh.client.screen.AchievementsScreen;
import com.myhunterxh.client.screen.AlchemyTableScreen;
import com.myhunterxh.client.screen.BankScreen;
import com.myhunterxh.card.CardDef;
import com.myhunterxh.card.CardUse;
import com.myhunterxh.card.Cards;
import com.myhunterxh.client.screen.CardBookScreen;
import com.myhunterxh.client.screen.CharacterCreationScreen;
import com.myhunterxh.client.screen.ExamQuizScreen;
import com.myhunterxh.client.screen.GachaScreen;
import com.myhunterxh.client.screen.HatsuCreatorScreen;
import com.myhunterxh.client.screen.HatsuLoadoutScreen;
import com.myhunterxh.client.screen.HunterCardScreen;
import com.myhunterxh.client.screen.HunterComputerScreen;
import com.myhunterxh.client.screen.HunterPhoneScreen;
import com.myhunterxh.client.screen.InnateCreatorScreen;
import com.myhunterxh.client.screen.IslandMapScreen;
import com.myhunterxh.client.screen.MafiaMissionScreen;
import com.myhunterxh.client.screen.MauSelectScreen;
import com.myhunterxh.client.screen.MissionBoardScreen;
import com.myhunterxh.client.screen.NenGuideScreen;
import com.myhunterxh.client.screen.NenRevealScreen;
import com.myhunterxh.client.screen.OfferingScreen;
import com.myhunterxh.client.screen.RoleSelectScreen;
import com.myhunterxh.client.screen.ShopScreen;
import com.myhunterxh.client.screen.ShuSelectScreen;
import com.myhunterxh.client.screen.StoryChoiceScreen;
import com.myhunterxh.client.screen.TrainingScreen;
import com.myhunterxh.client.screen.UmbrellaTreeScreen;
import com.myhunterxh.client.screen.ZeroScreen;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.gacha.GachaPrize;
import com.myhunterxh.mission.HunterContracts;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.AbstractNenNpc;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.exam.QuestionBank;
import com.myhunterxh.hatsu.CastFocus;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.clash.Clashes;
import com.myhunterxh.hatsu.custom.Counterpart;
import com.myhunterxh.hatsu.custom.CustomEffect;
import com.myhunterxh.hatsu.custom.HatsuDial;
import com.myhunterxh.hatsu.custom.HatsuDraft;
import com.myhunterxh.hatsu.custom.Craft;
import com.myhunterxh.hatsu.custom.Teaching;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.mentor.BondState;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.mentor.lesson.Lesson;
import com.myhunterxh.mentor.lesson.Lessons;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.in.InHandler;
import com.myhunterxh.nen.innate.InnateAbility;
import com.myhunterxh.nen.innate.InnateBuild;
import com.myhunterxh.nen.innate.InnateOath;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.RenHandler;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.nen.technique.ZetsuHandler;
import com.myhunterxh.network.CastPosePacket.Phase;
import com.myhunterxh.robe.RobeCut;
import com.myhunterxh.robe.RobeDesign;
import com.myhunterxh.robe.RobeDraft;
import com.myhunterxh.robe.RobeExtra;
import com.myhunterxh.robe.RobeMotif;
import com.myhunterxh.robe.RobePalette;
import com.myhunterxh.robe.RobeState;
import com.myhunterxh.robe.RobeZone;
import com.myhunterxh.robe.Robes;
import com.myhunterxh.robe.Sticker;
import com.myhunterxh.client.screen.RobeScreen;
import com.myhunterxh.hatsu.element.Elements;
import com.myhunterxh.hatsu.element.Reaction;
import com.myhunterxh.network.CastPosePacket;
import com.myhunterxh.network.ClanActionPacket;
import com.myhunterxh.network.ChargedHatsuPacket;
import com.myhunterxh.network.ClashPacket;
import com.myhunterxh.network.HeraldPacket;
import com.myhunterxh.network.InnateUsePacket;
import com.myhunterxh.network.OpenIslandMapPacket;
import com.myhunterxh.network.OpenStoryChoicePacket;
import com.myhunterxh.network.PrestigeActionPacket;
import com.myhunterxh.network.PreyMarkPacket;
import com.myhunterxh.network.PrestigeSyncPacket;
import com.myhunterxh.network.RebornPacket;
import com.myhunterxh.network.StartChargePacket;
import com.myhunterxh.network.Wire;
import com.myhunterxh.prestige.Keepsake;
import com.myhunterxh.prestige.Keepsakes;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.prestige.PrestigeGear;
import com.myhunterxh.prestige.PrestigeState;
import com.myhunterxh.prestige.PrestigeTool;
import com.myhunterxh.quimera.Prep;
import com.myhunterxh.quimera.Preps;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuCategory;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import java.util.Optional;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import net.minecraft.world.entity.monster.Vindicator;

/**
 * Arranca el cliente de verdad en la CI y le hace fotos ({@code -Dmyhunterxh.clientCheck=<parte>}): las posturas de cada
 * técnica en tercera y primera persona, las pantallas del mod y los sitios del Continente. Escribe las fotos en el registro
 * ({@code CLIENTE_JPG}) y «CLIENTE OK» si nada ha fallado. En una partida normal no hace nada.
 *
 * <p>El recorrido va en cinco partes, y la CI las hace a la vez: {@code pantallas}, {@code mundo}, {@code edificios}, {@code guaridas} y
 * {@code cierre}. Con {@code todo} van seguidas. Cada una tiene que valer por sí sola, sin contar con lo que haya hecho otra. Las que se conectan a un servidor
 * están en {@link ConnectedCheck}.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class ClientCheck {

    static final String PART = System.getProperty("myhunterxh.clientCheck", "");
    private static final boolean ON = !PART.isEmpty(), ALL = PART.equals("todo");
    private static final int MAX_TICKS = 20 * 60 * (ALL ? 60 : 20);

    /** Espera {@code delay} ticks y, si hay algo que comprobar, hasta que se cumpla o pasen {@code most}. */
    private record Step(int delay, BooleanSupplier ready, int most, Runnable action) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<String> ERRORS = new ArrayList<>();
    private static boolean creating;
    private static boolean planned;
    private static boolean leaving;
    private static int worlds;
    private static int step;
    private static int waited;
    private static int total;
    private static ArmorStand camera;

    private ClientCheck() {}

    static void error(String text) {
        ERRORS.add(text);
        MyHunterXH.LOGGER.error("CLIENTE ERROR: {}", text);
    }

    @SubscribeEvent
    public static void onTick(final ClientTickEvent.Post event) {
        if (!ON || leaving) return;
        Minecraft mc = Minecraft.getInstance();
        if (++total > MAX_TICKS) {
            error("No ha terminado a tiempo (paso " + step + " de " + STEPS.size() + ")");
            finish(mc);
            return;
        }
        if (mc.level == null || mc.player == null) {
            if (ConnectedCheck.isOn()) ConnectedCheck.outside(mc);
            else if (!creating && mc.getOverlay() == null && mc.screen != null && total > 40) {
                creating = true;
                createWorld(mc);
            }
            return;
        }
        if (!planned) {
            planned = true;
            plan(mc);
        }
        if (step >= STEPS.size()) return;
        Step now = STEPS.get(step);
        if (waited++ < now.delay || waited < now.most && !now.ready.getAsBoolean()) return;
        waited = 0;
        step++;
        try {
            now.action.run();
        } catch (RuntimeException e) {
            MyHunterXH.LOGGER.error("CLIENTE", e);
            error("Paso " + step + ": " + e);
        }
    }

    private static void createWorld(Minecraft mc) {
        WorldDataConfiguration data = WorldDataConfiguration.DEFAULT;
        String name = worlds++ == 0 ? "prueba" : "prueba" + worlds;
        LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                new GameRules(), data);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(287L, true, false),
                ClientCheck::dimensions, mc.screen);
    }

    // ── Guion ─────────────────────────────────────────────────────────────────

    /** El mundo plano sin aldeas, que se colarían en las fotos (para los edificios, uno normal); las demás dimensiones, con todo lo construido. */
    private static WorldDimensions dimensions(RegistryAccess registries) {
        if (PART.equals("edificios")) return registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).value().createWorldDimensions();
        WorldDimensions all = registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions();
        FlatLevelGeneratorSettings flat = ((FlatLevelSource) all.overworld()).settings();
        return all.replaceOverworldGenerator(registries, new FlatLevelSource(flat.withBiomeAndLayers(flat.getLayersInfo(),
                Optional.of(HolderSet.empty()), flat.getBiome())));
    }

    static void then(int delay, Runnable action) { STEPS.add(new Step(delay, () -> true, 0, action)); }

    static void when(BooleanSupplier ready, int most, Runnable action) { when(ready, most, action, 20); }

    static void when(BooleanSupplier ready, int most, Runnable action, int delay) { STEPS.add(new Step(delay, ready, most, action)); }

    static void server(Consumer<ServerPlayer> action) {
        Minecraft mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (p != null) action.accept(p);
        });
    }

    private static void plan(Minecraft mc) {
        if (ConnectedCheck.isOn()) {
            ConnectedCheck.plan(mc);
            return;
        }
        settle(mc);
        then(60, () -> {
            mc.setScreen(null);
            Vec3 at = mc.player.position();
            mc.player.setYRot(0.0F);
            mc.player.setXRot(0.0F);
            mc.player.yBodyRot = mc.player.yHeadRot = 0.0F;
            camera = new ArmorStand(mc.level, at.x, at.y, at.z);
        });

        NenConfig.COMMON.squadOn.set(false); // que ninguno salga en la foto de otra cosa
        int before = STEPS.size();
        if (does("pantallas")) screens(mc);
        if (does("mundo")) {
            coliseum(mc);
            continent(mc);
            nameless(mc);
        }
        if (does("guaridas")) {
            fusion(mc);
            elements(mc);
            group(mc);
            living(mc);
            camps(mc);
            expedition(mc);
            trials(mc);
            wall(mc);
        }
        if (does("edificios")) SiteCheck.plan(mc);
        if (does("cierre")) closing(mc);
        if (STEPS.size() == before) error("No hay ninguna parte que se llame «" + PART + "»");
        then(10, () -> finish(mc));
    }

    /** Recién llegado a un mundo: con el personaje hecho, nivel 60 y todos los Hatsus. */
    private static void settle(Minecraft mc) {
        then(40, () -> {
            mc.setScreen(null);
            server(p -> {
                p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),
                        "time set 4000");
                p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),
                        "gamerule doDaylightCycle false");
                INenCapability cap = NenCapabilityProvider.get(p);
                cap.stars().setEnrolled(false); // las pruebas de estrella tienen sus fotos: el resto, con el rango de su nivel
                cap.setCharacterCreated(true);
                cap.setNenUnlocked(true);
                cap.setExamCompleted(true);
                cap.setNenType(NenType.ENHANCER);
                cap.setHunterXP(NenProgression.xpForLevel(60));
                cap.setJenny(25_000);
                NenProgression.recalculate(cap);
                cap.setCurrentAura(cap.getMaxAura());
                List<String> known = new ArrayList<>();
                HatsuRegistry.all().forEach(t -> known.add(t.id()));
                known.forEach(cap::learnHatsu);
                cap.setEquippedHatsus(known.subList(0, 8));
                cap.markBossDefeated("illumi"); // abre el Creador
                int n = 0;
                for (CardDef c : Cards.all()) if (n++ % 3 != 2) cap.addCard(c.id(), 1 + n % 3); // un álbum con huecos
                NenCapabilityProvider.sync(p);
            });
        });
    }

    private static boolean does(String part) { return ALL || PART.equals(part); }

    /** Segundos entre llegar a un sitio nuevo y cerrar la partida, una vuelta con cada uno: cambia lo que queda a medio generar. */
    private static final int[] LEAVE_AFTER = {1, 3, 6, 10, 14, 18};

    /** Llegar a un sitio nuevo del Continente y cerrar la partida con el terreno a medias. Tiene que cerrarse igual: lo mira {@link ClosingWatch}. */
    private static void closing(Minecraft mc) {
        for (int seconds : LEAVE_AFTER) {
            if (seconds != LEAVE_AFTER[0]) settle(mc);
            then(40, () -> see(mc, 12));
            for (String id : List.of("maravilla_mar_colgante", "maravilla_tierra_viva")) {
                then(60, () -> server(p -> {
                    p.setGameMode(GameType.CREATIVE);
                    if (!ExpeditionAccess.visit(p, ContinentSite.byId(id))) error("No se puede ir a " + id);
                }));
            }
            then(seconds * 20, () -> leave(mc, seconds));
        }
    }

    /** Lo mismo que «Guardar y salir al título», y otra partida nueva a continuación. */
    private static void leave(Minecraft mc, int seconds) {
        long from = Util.getMillis();
        ClosingWatch.start(mc.getSingleplayerServer(), "CLIENTE");
        leaving = true;
        mc.level.disconnect();
        mc.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel"))); // no vuelve hasta que el servidor ha acabado
        mc.setScreen(new TitleScreen());
        leaving = false;
        creating = false;
        MyHunterXH.LOGGER.info("CIERRE a los {} s de llegar: {} ms", seconds, Util.getMillis() - from);
    }

    /** Las posturas, las pantallas, la túnica y los jefes en su arena. */
    private static void screens(Minecraft mc) {
        // Cada postura: cargada del todo y soltándose, desde fuera y desde los ojos.
        NenType[] types = {NenType.ENHANCER, NenType.EMITTER, NenType.TRANSMUTER, NenType.CONJURER, NenType.MANIPULATOR,
                NenType.SPECIALIST};
        int n = 0;
        for (CastFocus focus : CastFocus.values()) {
            NenType type = types[n++ % types.length];
            if (focus.isQuick()) {
                quick(mc, focus, type);
                continue;
            }
            then(6, () -> { outside(mc, 1.7, 1.5, 2.0); pose(mc, Phase.CHARGE, focus, type, 24); });
            then(45, () -> photo(mc, "fuera-carga-" + focus.id));
            then(1, () -> pose(mc, Phase.RELEASE, focus, type, 0));
            then(3, () -> photo(mc, "fuera-suelta-" + focus.id));
            then(16, () -> { inside(mc); pose(mc, Phase.CHARGE, focus, type, 24); });
            then(45, () -> photo(mc, "ojos-carga-" + focus.id));
            then(1, () -> pose(mc, Phase.RELEASE, focus, type, 0));
            then(3, () -> photo(mc, "ojos-suelta-" + focus.id));
            then(16, () -> { });
        }
        then(5, () -> { inside(mc); pose(mc, Phase.ARM, CastFocus.FIST, NenType.ENHANCER, 0); });
        then(8, () -> photo(mc, "ojos-ko"));
        then(1, () -> outside(mc, 1.7, 1.5, 2.0));
        then(8, () -> photo(mc, "fuera-ko"));
        then(1, () -> pose(mc, Phase.DISARM, CastFocus.FIST, NenType.ENHANCER, 0));

        // Por la red de verdad: el jugador carga un golpe, el servidor lo cuenta y lo suelta.
        then(10, () -> {
            outside(mc, -1.7, 1.5, 2.0);
            PacketDistributor.sendToServer(new StartChargePacket("nen_ball"));
        });
        then(20, () -> {
            CastPoses.Frame f = CastPoses.frame(mc.player, 0.0F);
            if (f == null || f.phase() != Phase.CHARGE || f.focus() != CastFocus.PALMS) error("El servidor no anuncia la carga");
            photo(mc, "red-carga");
            PacketDistributor.sendToServer(new ChargedHatsuPacket("nen_ball", 20));
        });
        then(4, () -> {
            CastPoses.Frame f = CastPoses.frame(mc.player, 0.0F);
            if (f == null || f.phase() != Phase.RELEASE) error("El servidor no anuncia el lanzamiento");
            photo(mc, "red-suelta");
        });
        then(40, () -> {
            if (CastPoses.frame(mc.player, 0.0F) != null) error("La postura no se quita después de lanzar");
        });

        // Pantallas.
        for (NenTechnique stance : new NenTechnique[] {NenTechnique.TEN, NenTechnique.REN, NenTechnique.KEN,
                NenTechnique.RYU, NenTechnique.ZETSU}) {
            then(2, () -> {
                outside(mc, 1.7, 1.5, 2.0);
                server(p -> {
                    INenCapability cap = NenCapabilityProvider.get(p);
                    if (stance == NenTechnique.REN) RenHandler.activate(p, cap);
                    else if (stance == NenTechnique.ZETSU) ZetsuHandler.activate(p, cap);
                    else Stances.enter(p, cap, stance);
                    NenCapabilityProvider.sync(p);
                });
            });
            then(30, () -> photo(mc, "postura-" + stance.getSerialName()));
        }
        then(1, () -> { inside(mc); server(p -> Stances.rest(p, NenCapabilityProvider.get(p))); });
        then(10, () -> photo(mc, "hud"));
        // La vida en una sola fila: 23 corazones, 6 y medio, y muchos con absorción.
        float[][] hearts = {{46, 37, 0}, {46, 13, 0}, {150, 131, 8}};
        for (int k = 0; k < hearts.length; k++) {
            float[] h = hearts[k];
            int shot = k + 1;
            then(1, () -> server(p -> {
                p.setGameMode(GameType.SURVIVAL); // en creativo no se pinta la vida
                var max = p.getAttribute(Attributes.MAX_HEALTH);
                max.removeModifier(MyHunterXH.id("photo"));
                max.addTransientModifier(new AttributeModifier(MyHunterXH.id("photo"), h[0] - max.getValue(), AttributeModifier.Operation.ADD_VALUE));
                p.setHealth(h[1]);
                p.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(h[2]);
                p.setAbsorptionAmount(h[2]);
            }));
            then(25, () -> photo(mc, "hud-corazones-" + shot));
        }
        then(1, () -> server(p -> {
            p.getAttribute(Attributes.MAX_HEALTH).removeModifier(MyHunterXH.id("photo"));
            p.setAbsorptionAmount(0);
            p.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(0);
            p.setHealth(p.getMaxHealth());
            p.setGameMode(GameType.CREATIVE);
        }));
        // Quien te habla en la historia: llamando, en 3D, sin cara, una voz, un cuaderno, una acotación y lo que toca.
        String[][] said = {{"corredor", "§8[Corredor] §fEs el §cCorazón Carmesí§f. El núcleo viste de rojo; su gente, de púrpura. No roban oro: roban §baura§f."},
                {"primero", "§5[El Primero] §fLadrones, reyes, hormigas. Todos lo usaron para ser más. Tú también. No pasa nada."},
                {"voz", "§7[Voz de la isla] §fHas tardado."}, {"cuaderno", "§e[Cuaderno de Dorn] §rDía 1. Somos ciento cuarenta y nueve. Beyra dice que las Puertas ya estaban abiertas."},
                {"acotacion", "§8§o(Se apagan las luces. Cuando vuelven, todos los guardias visten de púrpura.)"},
                {"toca", "§8[Objetivo] §fLlama a Killua Zoldyck para que venga. Pasa su prueba y te enseñará tu primer Hatsu."},
                {"netero", "§6[Netero] §fHola. No nos conocemos, creo. Pero esa mirada sí la he visto antes. Nadie va a acordarse de ti. Es lo más parecido a la libertad que conozco."}};
        for (String[] line : said) {
            then(1, () -> { ClientSpeech.clear(); server(p -> Speech.tell(p, line[1])); });
            if (line[0].equals("netero")) then(14, () -> photo(mc, "habla-llamada"));
            then(line[0].equals("netero") ? 62 : 45, () -> photo(mc, "habla-" + line[0]));
            then(line[0].equals("netero") ? 130 : 0, () -> { if (line[0].equals("netero")) photo(mc, "habla-netero-fin"); });
        }
        then(1, ClientSpeech::clear);
        // El cartel grande con el nombre más largo del Continente: entero, no cortado por los lados.
        then(1, () -> {
            mc.gui.setTimes(0, 14, 0);
            mc.gui.setSubtitle(Component.translatable("site.myhunterxh.guarida_dunas_hueso"));
            mc.gui.setTitle(Component.translatable("site.myhunterxh.sello_dunas_hueso_2"));
        });
        then(8, () -> {
            photo(mc, "hud-cartel");
            if (TitleFit.last() >= 1.0F) error("un cartel largo no se encoge");
        });
        then(10, () -> { });
        then(1, () -> server(p -> { // gastando, con dos cosas a la vez y un mensaje en el chat
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.setRenCooldownTicks(0);
            cap.setCurrentAura(cap.getMaxAura() * 0.6F);
            RenHandler.activate(p, cap);
            cap.setGyoActiveTicks(300);
            cap.setKoCooldownTicks(180);
            p.sendSystemMessage(Component.literal("[Gon] ¡Aguanta el Ren un poco más, que ya casi lo tienes!"));
            NenCapabilityProvider.sync(p);
        }));
        then(70, () -> photo(mc, "hud-ren"));
        then(1, () -> server(p -> {
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.setGyoActiveTicks(0);
            cap.setKoCooldownTicks(0);
            Stances.rest(p, cap);
            cap.setCurrentAura(cap.getMaxAura());
            NenCapabilityProvider.sync(p);
        }));
        then(1, () -> server(p -> {
            p.getInventory().clearContent();
            int slot = 0;
            for (var item : ModItems.ITEMS.getEntries()) {
                String id = item.getId().getPath();
                if (slot < 36 && !id.contains("spawn_egg") && !id.startsWith("essence_") && !id.startsWith("boss_card")
                        && !id.startsWith("talisman_")) {
                    p.getInventory().setItem(slot++, new ItemStack(item.get()));
                }
            }
        }));
        then(10, () -> mc.setScreen(new InventoryScreen(mc.player)));
        then(10, () -> photo(mc, "gui-inventario"));
        then(1, () -> mc.setScreen(null));
        screen(mc, "tarjeta", HunterCardScreen::new);
        screen(mc, "equipar", HatsuLoadoutScreen::new);
        screen(mc, "creador", HatsuCreatorScreen::new);
        screen(mc, "creador-efectos", () -> creator(HatsuCreatorScreen.Tab.EFFECTS, 53, HatsuCastMode.CHARGE,
                List.of(CustomEffect.PROJECTILE, CustomEffect.IMPACT), List.of(Counterpart.NIGHT_ONLY, Counterpart.LONG_COOLDOWN)));
        screen(mc, "creador-ajustes", () -> creator(HatsuCreatorScreen.Tab.DIALS, 15, HatsuCastMode.CHANNELED,
                List.of(CustomEffect.BEAM, CustomEffect.ZONE, CustomEffect.CHAIN), List.of(Counterpart.LOW_HP_ONLY, Counterpart.NEN_FAST)));
        screen(mc, "creador-contrapartes", () -> creator(HatsuCreatorScreen.Tab.OATHS, 40, HatsuCastMode.CAST_TIME,
                List.of(CustomEffect.PULL, CustomEffect.ENSNARE), List.of(Counterpart.SNIPER, Counterpart.ONCE_PER_FIGHT, Counterpart.IMPRECISE)));
        screen(mc, "creador-atrapa", () -> creator(HatsuCreatorScreen.Tab.OATHS, 52, HatsuCastMode.CAST_TIME,
                List.of(CustomEffect.PULL, CustomEffect.ENSNARE), List.of(Counterpart.SNIPER, Counterpart.ONCE_PER_FIGHT)));
        // Con las cinco Calamidades: la semilla, los tres ajustes nuevos y el pacto de sangre.
        Craft master = new Craft(60, EnumSet.allOf(Teaching.class), Craft.VOW_POINTS);
        screen(mc, "creador-semilla", () -> creator(HatsuCreatorScreen.Tab.EFFECTS, 60, HatsuCastMode.CHARGE,
                List.of(CustomEffect.SEED, CustomEffect.PROJECTILE), List.of(), master));
        screen(mc, "creador-calamidades", () -> creator(HatsuCreatorScreen.Tab.DIALS, 20, HatsuCastMode.CHARGE,
                List.of(CustomEffect.SEED), List.of(), master));
        screen(mc, "creador-sangre", () -> creator(HatsuCreatorScreen.Tab.OATHS, 40, HatsuCastMode.CHARGE,
                List.of(CustomEffect.BEAM), List.of(Counterpart.BLOOD, Counterpart.LONG_CHARGE), master));
        screen(mc, "creador-cadena", () -> creator(HatsuCreatorScreen.Tab.EFFECTS, 17, HatsuCastMode.INSTANT,
                List.of(CustomEffect.CHAIN, CustomEffect.DASH), List.of(Counterpart.NEN_FAST, Counterpart.LOW_HP_ONLY)));
        screen(mc, "logros", AchievementsScreen::new);
        String[] tabs = {"telefono", "telefono-mensajes", "telefono-gps", "telefono-encargo", "telefono-tarjeta", "telefono-jugadores", "telefono-bestiario", "telefono-coliseo"};
        for (int i = 0; i < tabs.length; i++) {
            int tab = i;
            screen(mc, tabs[i], () -> phone().tab(tab));
        }
        screen(mc, "mapa", () -> new IslandMapScreen(new OpenIslandMapPacket(0x7F, 1, 0b10, "palacio", 200)));
        screen(mc, "mapa-lejos", () -> new IslandMapScreen(new OpenIslandMapPacket(0x7F, 1, 0b10, "", 200)));
        screen(mc, "pregunta", () -> new StoryChoiceScreen(new OpenStoryChoicePacket(1, "kurapika", "Kurapika",
                "¿Qué haces con el Ojo de Aura?", List.of(Component.literal("Sellarlo"), Component.literal("Conservarlo")),
                List.of(Component.literal("Más seguro, menos poder."), Component.literal("Más poder, y tú pagas.")))));
        then(1, () -> server(p -> {
            for (var item : List.of(ModItems.GACHA_TOKEN, ModItems.AURA_VIAL, ModItems.AURA_MAX_VIAL, ModItems.RAW_NEN_CRYSTAL, ModItems.NEN_GEM)) {
                p.getInventory().add(new ItemStack(item.get(), 3));
            }
        }));
        then(6, () -> { });
        screen(mc, "gacha", GachaScreen::new);
        screen(mc, "gacha-premio", () -> {
            GachaScreen.reveal(new GachaPrize.Won(Component.translatable("item.myhunterxh.card_beast_guardian"), new ItemStack(ModItems.UTILITY_CARDS.get("beast_guardian").get()), 0xFFFFC94A));
            return new GachaScreen();
        });
        // Arco 4: lo que se va, el eco y las tres habilidades natas.
        RebornPacket lost = new RebornPacket(new int[] {82, 64, 71, 90, 55, 48}, 63, 14, 25_000, "Hatsu propio", 1);
        screen(mc, "cero-antes", () -> new ZeroScreen(lost, 5_500));
        screen(mc, "cero-encoge", () -> new ZeroScreen(lost, 12_200));
        screen(mc, "cero-final", () -> new ZeroScreen(lost, 17_500));
        screen(mc, "cero-eco", () -> new ZeroScreen(lost, 25_000));
        screen(mc, "nata-devorador", () -> new InnateCreatorScreen(new InnateBuild(InnateAbility.DEVORADOR, new int[] {2, 1, 0},
                Set.of(), ElementAffinity.NONE)));
        screen(mc, "nata-elemento", () -> new InnateCreatorScreen(new InnateBuild(InnateAbility.ELEMENTO, new int[] {2, 1, 2},
                Set.of(InnateOath.FRAGIL), ElementAffinity.HIELO)));
        screen(mc, "nata-pulso", () -> new InnateCreatorScreen(new InnateBuild(InnateAbility.PULSO, new int[] {3, 2, 0},
                Set.of(InnateOath.SIN_ZETSU, InnateOath.AURA_LENTA), ElementAffinity.NONE)));
        for (InnateAbility a : List.of(InnateAbility.OJOS, InnateAbility.LADRONA, InnateAbility.HILO, InnateAbility.SANGRE)) {
            screen(mc, "nata-" + a.id(), () -> new InnateCreatorScreen(new InnateBuild(a, new int[] {2, 1, 0}, Set.of(), ElementAffinity.NONE)));
        }
        then(1, () -> server(p -> {
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.innate().setRebirths(1);
            cap.innate().setBuild(new InnateBuild(InnateAbility.PULSO, new int[] {2, 2, 0}, Set.of(InnateOath.SIN_ZETSU), ElementAffinity.NONE));
            NenCapabilityProvider.sync(p);
        }));
        screen(mc, "tarjeta-renacido", HunterCardScreen::new);
        then(10, () -> { inside(mc); mc.player.setXRot(-20.0F); });
        then(9, () -> photo(mc, "hud-pulso"));
        then(1, () -> mc.player.setXRot(0.0F));
        // El In preparado: el ojo sobre quien lo descubriría, y nada sobre quien no.
        then(1, () -> server(p -> {
            NenMentor guard = ModEntities.NEFERPITOU.get().create(p.serverLevel());
            guard.moveTo(p.getX() - 1.2, p.getY(), p.getZ() + 4.5, 180, 0);
            guard.setNoAi(true);
            p.serverLevel().addFreshEntity(guard);
            npc(p, ModWorldNpcs.MATON.get(), 1.2, 4.5, 180.0F, AbstractNenNpc.Posture.NONE);
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.getHatsuCooldowns().clear();
            if (!InHandler.toggle(p, cap)) error("El In no se prepara");
            NenCapabilityProvider.sync(p);
        }));
        then(24, () -> photo(mc, "in-preparado"));
        then(1, () -> server(p -> {
            InHandler.toggle(p, NenCapabilityProvider.get(p));
            NenCapabilityProvider.sync(p);
            p.serverLevel().getEntitiesOfClass(AbstractNenNpc.class, p.getBoundingBox().inflate(12)).forEach(net.minecraft.world.entity.Entity::discard);
        }));
        // El Primero sentado y dos Guardianes de rodillas, de frente y de lado.
        then(1, () -> server(p -> {
            npc(p, ModWorldNpcs.EL_PRIMERO.get(), 0.0, 4.0, 180.0F, AbstractNenNpc.Posture.SIT);
            npc(p, ModWorldNpcs.PORPORA_CENTINELA.get(), -2.0, 4.0, 180.0F, AbstractNenNpc.Posture.KNEEL);
            npc(p, ModWorldNpcs.PORPORA_VIDENTE.get(), 2.0, 4.0, 90.0F, AbstractNenNpc.Posture.KNEEL);
        }));
        then(30, () -> mc.options.hideGui = true);
        then(10, () -> photo(mc, "posturas-palacio"));
        then(1, () -> mc.options.hideGui = false);
        screen(mc, "contratos", MissionBoardScreen::new);
        screen(mc, "ordenador", HunterComputerScreen::new);
        screen(mc, "mafia", MafiaMissionScreen::new);
        screen(mc, "sitio-peaje", () -> new GroundScreen(new OpenGroundPacket(-1, Place.BRIDGE, Faction.ASSOCIATION, Stance.STRANGER, 120, 450, 12, false)));
        screen(mc, "sitio-amigo", () -> new GroundScreen(new OpenGroundPacket(-1, Place.FORTRESS, Faction.FAMILY, Stance.FRIEND, 120, 450, 64, false)));
        then(1, () -> server(p -> HunterContracts.accept(p, HunterContracts.Category.MASS)));
        then(6, () -> { });
        screen(mc, "contrato-en-curso", MissionBoardScreen::new);
        screen(mc, "telefono-encargo-activo", () -> phone().tab(3));
        screen(mc, "roles", RoleSelectScreen::new);
        screen(mc, "personaje", CharacterCreationScreen::new);
        screen(mc, "personaje-clan", () -> new CharacterCreationScreen().step(1, 1));
        screen(mc, "personaje-resumen", () -> new CharacterCreationScreen().step(2, 1));
        screen(mc, "personaje-camino", () -> new CharacterCreationScreen().step(3, 1));
        screen(mc, "libro", () -> new CardBookScreen(0, "mirror"));
        then(1, () -> server(p -> {
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.setHatsuCooldown(CardUse.rechargeKey("mirror"), 7000);
            cap.setHatsuCooldown(CardUse.rechargeKey("swiftness"), 700);
            NenCapabilityProvider.sync(p);
        }));
        then(6, () -> { });
        screen(mc, "libro-recarga", () -> new CardBookScreen(0, "mirror"));
        screen(mc, "libro-jefe", () -> new CardBookScreen(1, "boss_hisoka"));
        screen(mc, "libro-falta", () -> new CardBookScreen(3, "beast_guardian"));
        for (String page : List.of("you", "types", "techniques", "keys", "elements", "living", "clan", "bosses", "hunt", "minerals", "nen_ball")) {
            screen(mc, "guia-" + page, () -> new NenGuideScreen(NenType.ENHANCER).page(page));
        }
        screen(mc, "guia-buscar", () -> new NenGuideScreen(NenType.ENHANCER).find("talism"));
        screen(mc, "guia-buscar-hatsu", () -> new NenGuideScreen(NenType.ENHANCER).find("cadena"));
        screen(mc, "revelacion", () -> new NenRevealScreen(NenType.TRANSMUTER));
        screen(mc, "banco", BankScreen::new);
        then(1, () -> ShopScreen.unexplained().forEach(id -> error("Se vende sin decir para qué sirve: " + id)));
        screen(mc, "tienda", () -> new ShopScreen("mercado_negro"));
        screen(mc, "tienda-tematica", () -> new ShopScreen("tematico").at(ModItems.ESSENCE_STATUE_EMITTER_MASTER.get()));
        screen(mc, "tienda-cartas", () -> new ShopScreen("naipe"));
        screen(mc, "mau", MauSelectScreen::new);
        screen(mc, "shu", ShuSelectScreen::new);
        screen(mc, "alquimia", AlchemyTableScreen::new);
        then(1, () -> server(p -> {
            for (Item basic : List.of(ModItems.BASE_RICE.get(), ModItems.AURA_WHEAT.get(), ModItems.JASMINE_CRYSTAL.get(), ModItems.SILVER_DISC.get())) {
                p.getInventory().add(new ItemStack(basic, 4));
            }
            p.getInventory().add(new ItemStack(ModItems.AURA_VIAL.get(), 2));
            Preps.take(p, Prep.LENTE);
        }));
        screen(mc, "alquimia-preparados", () -> new AlchemyTableScreen().at(Prep.PAN.id));
        screen(mc, "alquimia-vendas", () -> new AlchemyTableScreen().at(Prep.VENDA_TRANSMUTADOR.id));
        screen(mc, "alquimia-cebo", () -> new AlchemyTableScreen().at("beast_bait"));
        then(1, () -> inside(mc));
        then(20, () -> photo(mc, "hud-preparado"));
        screen(mc, "paraguas", UmbrellaTreeScreen::new);
        screen(mc, "paraguas-abierto", () -> new UmbrellaTreeScreen().open("killua"));
        mentors(mc);
        screen(mc, "examen", () -> new ExamQuizScreen(List.of(0, 1), List.of(QuestionBank.get(0), QuestionBank.get(1))));
        hunt(mc);
        prestige(mc);
        mirror(mc);
        robe(mc);
        // Los siete jefes en su arena, cada uno con un ataque a punto de caer.
        String[][] shots = {{"illumi", "needle_fan"}, {"illumi", "shadow_needle"}, {"hisoka", "feint"}, {"razor", "serve"},
                {"pouf", "decoys"}, {"uvogin", "big_bang"}, {"uvogin", "bull_charge"}, {"neferpitou", "doctor_blythe"},
                {"meruem", "aura_beam"}, {"meruem", "gungi"}, {"meruem", "supernova"}};
        for (String[] shot : shots) boss(mc, shot[0], shot[1], BossMode.NORMAL);
        boss(mc, "razor", "ball_rain", BossMode.EMPOWERED);
        // Lo escondido, primero sin mirar y luego con el Gyo.
        hidden(mc, "illumi", "buried_needles");
        hidden(mc, "pouf", "hidden_pollen");
        clash(mc);
        then(5, () -> server(p -> {
            if (BossArena.isInFight(p.getUUID())) BossArena.forfeit(p);
        }));
        then(40, () -> { });
    }

    /** La caza: las seis alfas y sus cuerpos en el mundo, el despiece con sus cinco minijuegos, el cuaderno y la forja. */
    private static void hunt(Minecraft mc) {
        then(5, () -> server(p -> {
            p.server.setDifficulty(Difficulty.EASY, true); // en Pacífico se van solas
            p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(40), e -> !(e instanceof ServerPlayer))
                    .forEach(net.minecraft.world.entity.Entity::discard); // los de las fotos de antes
            int n = 0;
            for (AlphaKind kind : AlphaKind.values()) {
                AlphaEntity alpha = ModEntities.ALPHAS.get(kind).get().create(p.serverLevel());
                alpha.setNoAi(true);
                alpha.moveTo(p.getX() - 9 + n % 3 * 5.5, p.getY(), p.getZ() + 4 + n / 3 * 6, 160, 0);
                alpha.yBodyRot = alpha.yHeadRot = 160;
                alpha.tune(60);
                p.serverLevel().addFreshEntity(alpha);
                n++;
            }
            String[] dead = {"minecraft:cow", "minecraft:spider", "myhunterxh:cazador_renegado", "myhunterxh:alpha_tiger", "myhunterxh:alpha_turtle"};
            for (int i = 0; i < dead.length; i++) {
                Prey prey = PreyBook.byId(dead[i]);
                if (prey.type().create(p.serverLevel()) instanceof LivingEntity body) {
                    CarcassEntity.leave(p.serverLevel(), body, prey, 60, p, p.position().add(6 + i % 3 * 3.4, 0.2, 3 + i / 3 * 4), 1);
                }
            }
        }));
        then(30, () -> look(mc, new Vec3(-3.5, 4.2, -2), new Vec3(-3.5, 0.8, 7)));
        then(20, () -> photo(mc, "caza-alfas"));
        then(1, () -> look(mc, new Vec3(9.4, 3.8, -1), new Vec3(9.4, 0.2, 5)));
        then(20, () -> photo(mc, "caza-cuerpos"));
        // La marca de caza: dos marcadas, una a medio mirar y una sin marcar.
        then(1, () -> server(p -> {
            for (int i = 0; i < 4; i++) {
                net.minecraft.world.entity.animal.Cow cow = net.minecraft.world.entity.EntityType.COW.create(p.serverLevel());
                cow.setNoAi(true);
                cow.moveTo(p.getX() - 3.6 + i * 2.4, p.getY(), p.getZ() - 8 - i % 2, 20, 0);
                cow.yBodyRot = cow.yHeadRot = 20;
                p.serverLevel().addFreshEntity(cow);
                if (i < 2) Marks.mark(p, cow);
                if (i == 2) PacketDistributor.sendToPlayer(p, new PreyMarkPacket(cow.getId(), 80, false));
            }
        }));
        then(20, () -> look(mc, new Vec3(0, 2.2, -2), new Vec3(0, 1.4, -8)));
        then(25, () -> photo(mc, "caza-marca"));
        then(1, () -> {
            inside(mc);
            server(p -> {
                p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, p.getBoundingBox().inflate(40),
                        e -> e instanceof LivingEntity && !(e instanceof ServerPlayer) || e instanceof CarcassEntity).forEach(net.minecraft.world.entity.Entity::discard);
                p.server.setDifficulty(Difficulty.PEACEFUL, true);
                p.getInventory().clearContent();
                p.setGameMode(GameType.SURVIVAL);
                for (PartKind kind : new PartKind[] {PartKind.HIDE, PartKind.CLAW, PartKind.FANG, PartKind.BONE, PartKind.CORE}) {
                    p.getInventory().add(HuntPartItem.create(kind, "myhunterxh:alpha_tiger", Grade.S, 3));
                    p.getInventory().add(HuntPartItem.create(kind, "minecraft:hoglin", Grade.B, 4));
                }
                p.getInventory().add(new ItemStack(ModItems.WHITE_TIGER_CLAWS.get()));
                HuntState hunt = NenCapabilityProvider.get(p).hunt();
                int i = 0;
                for (Prey prey : PreyBook.all()) {
                    for (PartKind part : prey.parts()) {
                        if (i++ % 4 != 3) hunt.record(prey.id(), part, Grade.of(Math.min(5, prey.goal().ordinal() + (i % 7 == 0 ? 1 : 0))));
                    }
                }
                for (PartKind part : PreyBook.byId("myhunterxh:alpha_tiger").parts()) hunt.record("myhunterxh:alpha_tiger", part, Grade.S);
                HuntSyncPacket.send(p);
            });
        });
        ItemStack knife = new ItemStack(ModItems.NEN_KNIFE.get());
        float[] fell = {30, 62, 0, 10, 0, 0};
        int no = CarcassEntity.UNTOUCHED;
        OpenHarvestPacket tiger = new OpenHarvestPacket(-1, "myhunterxh:alpha_tiger", 46, fell, false, new int[] {3, no, no, no, no}, 77L, 0.2, knife, 134, true, 0.6);
        OpenHarvestPacket thug = new OpenHarvestPacket(-1, "myhunterxh:mercenario_elite", 30, new float[] {0, 20, 5, 0, 60, 15}, true,
                new int[] {no, no, no}, 78L, 0, new ItemStack(ModItems.HUNTING_KNIFE.get()), 21, true, 0.6);
        OpenHarvestPacket cow = new OpenHarvestPacket(-1, "minecraft:cow", 5, new float[] {10, 0, 0, 0, 0, 0}, false, new int[] {0, -1, no}, 79L, 0,
                new ItemStack(ModItems.HUNTING_KNIFE.get()), 200, true, 0.6);
        screen(mc, "despiece", () -> new HarvestScreen(tiger));
        screen(mc, "despiece-vaca", () -> new HarvestScreen(cow));
        screen(mc, "despiece-persona", () -> new HarvestScreen(thug));
        screen(mc, "minijuego-corte", () -> new HarvestScreen(thug).demo(2, 2.0));
        screen(mc, "minijuego-palanca", () -> new HarvestScreen(tiger).demo(1, 2.6));
        screen(mc, "minijuego-aguja", () -> new HarvestScreen(tiger).demo(3, 4.0));
        screen(mc, "minijuego-latido", () -> new HarvestScreen(tiger).demo(4, 3.4));
        screen(mc, "minijuego-nodos", () -> new HarvestScreen(thug).demo(0, 3.6));
        screen(mc, "despiece-resultado", () -> {
            HarvestScreen s = new HarvestScreen(tiger).demo(1, 0.5);
            s.result(new HarvestResultPacket(1, 93, Grade.A.ordinal(), 0, true, false));
            return s;
        });
        screen(mc, "cuaderno", () -> new HuntBookScreen().at(2, 2));
        screen(mc, "cuaderno-bestias", () -> new HuntBookScreen().at(0, 4));
        screen(mc, "forja", () -> new ForgeScreen().at(1, 1, Grade.B));
        screen(mc, "forja-armas", () -> new ForgeScreen().at(0, 1, Grade.S));
        then(1, () -> server(p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getInventory().clearContent();
            net.minecraft.world.entity.EquipmentSlot[] slots = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                    net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
            String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
            int n = 0;
            for (HuntSet set : HuntSet.values()) {
                ArmorStand stand = new ArmorStand(p.serverLevel(), p.getX() - 2.25 + n++ * 1.5, p.getY(), p.getZ() + 4);
                for (int i = 0; i < 4; i++) stand.setItemSlot(slots[i], HuntForge.byId(set.id + "_" + pieces[i]).preview(Grade.S));
                stand.setYRot(180);
                p.serverLevel().addFreshEntity(stand);
            }
        }));
        then(10, () -> look(mc, new Vec3(0, 2.0, 0.2), new Vec3(0, 0.9, 4)));
        then(15, () -> photo(mc, "caza-armaduras"));
        then(1, () -> {
            inside(mc);
            server(p -> p.serverLevel().getEntitiesOfClass(ArmorStand.class, p.getBoundingBox().inflate(20)).forEach(net.minecraft.world.entity.Entity::discard));
        });
    }

    /** Los minerales: la ofrenda, el Equipo del Cazador, el temple, las menas con y sin disfraz y el Ojo rastreador. */
    private static void prestige(Minecraft mc) {
        then(1, () -> server(p -> {
            p.setGameMode(GameType.SURVIVAL);
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.innate().setRebirths(3);
            cap.setHunterXP(Math.max(cap.getHunterXP(), 40_000));
            for (PrestigeTool tool : List.of(PrestigeTool.ZURRON, PrestigeTool.BALIZA, PrestigeTool.FAJA, PrestigeTool.FRAGUA, PrestigeTool.MEMORIA)) cap.prestige().add(tool);
            cap.prestige().flip(PrestigeTool.FRAGUA);
            cap.prestige().setBeacon(0, new PrestigeState.Beacon(p.level().dimension().location(), p.blockPosition(), 0));
            cap.prestige().setBeacon(1, new PrestigeState.Beacon(com.myhunterxh.dimension.Porpora.DIM.location(), new BlockPos(420, 70, -310), 0));
            for (Mineral m : List.of(Mineral.ECOLITA, Mineral.BRASALMA, Mineral.PURPURITA)) p.getInventory().add(new ItemStack(m.item(), 9));
            p.getInventory().add(HuntPartItem.create(PartKind.CLAW, "myhunterxh:alpha_tiger", Grade.S, 1));
            p.getInventory().add(HuntPartItem.create(PartKind.CORE, "myhunterxh:alpha_wolf", Grade.S, 2));
            p.getInventory().add(HuntPartItem.create(PartKind.EYE, "minecraft:spider", Grade.A, 1));
            p.getInventory().add(HuntForge.temperTo(HuntForge.byId("scale_chestplate").preview(Grade.S), 2));
            p.getInventory().add(HuntForge.byId("fang_dagger").preview(Grade.A));
            NenCapabilityProvider.sync(p);
            PrestigeSyncPacket.send(p);
        }));
        then(8, () -> { });
        screen(mc, "equipo", () -> new GearScreen().at(PrestigeTool.FAJA));
        screen(mc, "equipo-baliza", () -> new GearScreen().at(PrestigeTool.BALIZA));
        screen(mc, "equipo-memoria", () -> new GearScreen().at(PrestigeTool.MEMORIA));
        screen(mc, "equipo-fabricar", () -> new GearScreen().at(PrestigeTool.OJO));
        screen(mc, "equipo-sellado", () -> new GearScreen().at(PrestigeTool.BOTAS));
        screen(mc, "ofrenda", OfferingScreen::new);
        screen(mc, "forja-temple", () -> new ForgeScreen().at(HuntSet.values().length + 1, 0, Grade.D));
        screen(mc, "cero-segunda", () -> new ZeroScreen(new RebornPacket(new int[] {82, 64, 71, 90, 55, 48}, 63, 14, 25_000, "", 2), 5_500));
        // Con tres renaceres se ven tres menas; las otras dos son piedra. Debajo, su piedra al lado para comparar.
        then(1, () -> server(p -> {
            for (Mineral m : Mineral.values()) {
                BlockPos at = p.blockPosition().offset(m.ordinal() * 2 - 4, 1, 5);
                p.level().setBlockAndUpdate(at, m.ore().defaultBlockState());
                p.level().setBlockAndUpdate(at.below(), m.base().defaultBlockState());
            }
        }));
        then(20, () -> look(mc, new Vec3(0, 2.6, 0.6), new Vec3(0, 1.2, 5)));
        then(20, () -> photo(mc, "minerales"));
        then(1, () -> server(p -> { // encerrados en roca: solo se ven con Gyo
            for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-4, 0, 6), p.blockPosition().offset(4, 3, 8))) {
                p.level().setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.DEEPSLATE.defaultBlockState());
            }
            for (int i = 0; i < 3; i++) p.level().setBlockAndUpdate(p.blockPosition().offset(-2 + i * 2, 1 + i % 2, 7), Mineral.of(i + 1).ore().defaultBlockState());
            for (Mineral m : Mineral.values()) for (int y = 0; y < 2; y++) p.level().removeBlock(p.blockPosition().offset(m.ordinal() * 2 - 4, y, 5), false);
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.prestige().add(PrestigeTool.OJO);
            cap.setGyoActiveTicks(400);
            NenCapabilityProvider.sync(p);
            PrestigeSyncPacket.send(p);
            if (EntityType.COW.create(p.serverLevel()) instanceof LivingEntity cow) {
                cow.moveTo(p.getX() + 3, p.getY(), p.getZ() + 4, 90, 0);
                ((Mob) cow).setNoAi(true);
                p.serverLevel().addFreshEntity(cow);
                cow.hurt(p.damageSources().playerAttack(p), 3);
                p.setLastHurtMob(cow);
            }
        }));
        then(1, () -> {
            inside(mc);
            mc.player.setYRot(0);
            mc.player.setXRot(4);
        });
        then(40, () -> {
            photo(mc, "minerales-gyo");
            int marked = com.myhunterxh.client.render.NenOreRevealHandler.marked(), seen = pixels(mc, Mineral.BRASALMA.color);
            MyHunterXH.LOGGER.info("CLIENTE: con Gyo se marcan {} menas y se ven {} píxeles de Brasalma", marked, seen);
            if (marked != 3 || seen < 40) error("La mena no se ve a través de la roca: " + marked + " marcadas, " + seen + " píxeles");
        });
        then(1, () -> server(p -> {
            for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-4, 0, 6), p.blockPosition().offset(4, 3, 8))) p.level().removeBlock(at, false);
            p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(40), e -> !(e instanceof ServerPlayer)).forEach(net.minecraft.world.entity.Entity::discard);
            p.getInventory().clearContent();
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.setGyoActiveTicks(0);
            cap.innate().setRebirths(1);
            NenCapabilityProvider.sync(p);
            p.setGameMode(GameType.CREATIVE);
        }));
    }

    /** El tercer acto hasta las puertas de un distrito, con todo lo de antes andado y dos de sus tres sellos. */
    private static void reach(ServerPlayer p, Realm realm) {
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.innate().setRebirths(Districts.isOuter(realm) ? Districts.ACT_FOUR : Districts.ACT_THREE);
        ExpeditionState state = cap.expedition();
        state.load(new net.minecraft.nbt.CompoundTag());
        state.beginLap(Districts.ACT_THREE);
        Districts.reach(state, realm);
        Districts.seals(realm).stream().limit(2).forEach(state::light);
        for (ContinentSite s : ContinentSite.all()) {
            if (s == ContinentSite.GATE || Districts.isReached(state, s.realm)) state.explore(s.x, s.z, 5);
        }
        for (int z = IslandShape.CENTER_Z; z < ContinentSite.GATE.z; z += 400) state.explore(IslandShape.CENTER_X, z, 3);
        NenCapabilityProvider.sync(p);
        ExpeditionSyncPacket.send(p);
    }

    /** El árbol del aliento con sus cinco brotes, y el mapa grande de lejos, de cerca y por lo que aún no se ha pisado. */
    private static void expedition(Minecraft mc) {
        then(5, () -> server(p -> {
            if (BossArena.isInFight(p.getUUID())) BossArena.forfeit(p);
        }));
        then(40, () -> server(p -> {
            reach(p, Realm.SELVA);
            BreathTree.grow(p.serverLevel(), p.blockPosition().offset(0, 0, 9));
            for (int i = 0; i < 5; i++) {
                p.level().setBlockAndUpdate(p.blockPosition().offset(i * 2 - 4, 0, 3),
                        ContinentBlocks.BREATH_SAPLING.get().defaultBlockState().setValue(BreathSaplingBlock.FED, i));
            }
        }));
        then(20, () -> {
            Vec3 at = mc.player.position();
            camera = new ArmorStand(mc.level, at.x, at.y, at.z);
            look(mc, new Vec3(-3, 3.4, -4.5), new Vec3(0, 3.6, 9));
        });
        then(20, () -> photo(mc, "arbol-aliento"));
        then(1, () -> inside(mc));
        ContinentMapScreen[] map = {null};
        BooleanSupplier drawn = () -> map[0].isReady();
        then(4, () -> mc.setScreen(map[0] = new ContinentMapScreen(new OpenContinentMapPacket(ContinentSite.CAMP.id))));
        when(drawn, GROUND_WAIT, () -> {
            if (!map[0].isReady()) error("El mapa del Continente no se dibuja");
        });
        then(8, () -> photo(mc, "gui-continente"));
        then(1, () -> map[0].look(Realm.SELVA, 2.6F));
        when(drawn, GROUND_WAIT, () -> { });
        then(4, () -> photo(mc, "gui-continente-distrito"));
        then(1, () -> map[0].look(Realm.FRAGUAS, 2.0F));
        when(drawn, GROUND_WAIT, () -> { });
        then(4, () -> photo(mc, "gui-continente-lejos"));
        then(1, () -> mc.setScreen(null));
    }

    /** La presión junto a un sello, y dos Calamidades a media prueba. */
    private static void trials(Minecraft mc) {
        ContinentSite seal = Districts.seals(Realm.SELVA).get(2);
        then(5, () -> server(p -> {
            reach(p, Realm.SELVA);
            ExpeditionAccess.travel(p, seal);
        }));
        when(() -> isGroundLoaded(mc, seal), GROUND_WAIT, () -> server(p -> {
            NenCapabilityProvider.get(p).expedition().setGuest(false);
            p.setGameMode(GameType.SURVIVAL);
            p.setInvulnerable(true);
            Landing.to(p, p.serverLevel(), seal.x + 0.5, seal.floor, seal.z + 5, 180, -12);
        }));
        // Primero sin Gyo, para que la presión suba un poco; luego, con él, se va encendiendo el sello.
        when(drawn(mc), DRAW_WAIT, () -> server(p -> {
            NenCapabilityProvider.get(p).setGyoActiveTicks(600);
            NenCapabilityProvider.sync(p);
        }));
        then(90, () -> {
            inside(mc);
            photo(mc, "presion");
        });
        trial(mc, Realm.TIERRA_ROJA, 108);
        trial(mc, Realm.SELVA, 60);
    }

    /** El cuarto acto: una puerta que enseña su serie, el mapa del otro lado, las tres guaridas de fuera, un recuerdo y la pregunta de Beyra. */
    private static void wall(Minecraft mc) {
        ContinentSite door = Districts.door(Realm.FRAGUAS);
        then(5, () -> server(p -> {
            reach(p, Realm.FRAGUAS);
            ExpeditionState state = NenCapabilityProvider.get(p).expedition();
            state.load(new net.minecraft.nbt.CompoundTag());
            Districts.reachDoor(state, Realm.FRAGUAS);
            state.see(ExpeditionState.SEEN_WALL | ExpeditionState.SEEN_KNOCK); // sin lo que se habla antes
            ExpeditionAccess.travel(p, door);
        }));
        double back = Math.hypot(IslandShape.CENTER_X - door.x, IslandShape.CENTER_Z - door.z);
        double dx = (IslandShape.CENTER_X - door.x) / back, dz = (IslandShape.CENTER_Z - door.z) / back;
        when(() -> isGroundLoaded(mc, door), GROUND_WAIT, () -> server(p -> {
            NenCapabilityProvider.get(p).expedition().setGuest(false);
            p.setGameMode(GameType.SURVIVAL);
            p.setInvulnerable(true);
            Landing.to(p, p.serverLevel(), door.x + 0.5 + dx * 20, door.floor, door.z + 0.5 + dz * 20, (float) Math.toDegrees(Math.atan2(dx, -dz)), -14);
        }));
        when(drawn(mc), DRAW_WAIT, () -> {
            inside(mc);
            server(p -> {
                StoryDialogue.clear(p);
                WallCall.touch(p, door);
                if (!WallCall.isCalling(p)) error("La puerta de las Fraguas no contesta");
            });
        });
        then(34, () -> photo(mc, "llamada"));
        ContinentMapScreen[] map = {null};
        BooleanSupplier drawn = () -> map[0].isReady();
        then(5, () -> server(p -> reach(p, Realm.MAR_COLGANTE)));
        then(10, () -> mc.setScreen(map[0] = new ContinentMapScreen(new OpenContinentMapPacket(""))));
        when(drawn, GROUND_WAIT, () -> { });
        then(1, () -> map[0].look(Realm.MAR_COLGANTE, 2.0F));
        when(drawn, GROUND_WAIT, () -> { });
        then(4, () -> photo(mc, "gui-continente-muralla"));
        then(1, () -> mc.setScreen(null));
        trial(mc, Realm.FRAGUAS, 90);
        trial(mc, Realm.MAR_COLGANTE, 90);
        trial(mc, Realm.TIERRA_VIVA, 90);
        then(1, () -> see(mc, 10)); // para que quepa el terreno que pide la foto
        place(mc, Districts.seals(Realm.FRAGUAS).getFirst().id, new Vec3(-5, 4, 9), new Vec3(0, 2, 0));
        place(mc, Districts.seals(Realm.MAR_COLGANTE).getFirst().id, new Vec3(-34, -16, 38), new Vec3(4, -8, 0));
        then(1, () -> see(mc, 4));
        screen(mc, "pregunta-beyra", () -> new StoryChoiceScreen(new OpenStoryChoicePacket(1, "", "Beyra", "¿Qué hago con la cuenta?",
                List.of(Component.literal("Dámela. Los cuento yo"), Component.literal("Déjalos descansar"), Component.literal("Sigue tú. Vendré a verte")),
                List.of(Component.literal("Beyra descansa. La cuenta la llevas tú."), Component.literal("Nadie vuelve a contar. Ya se sabe quiénes eran."),
                        Component.literal("Ella sigue contando. Tú sabes dónde encontrarla.")))));
    }

    /** Una guarida {@code at} ticks después de empezar a aguantar, desde los ojos y desde arriba. */
    private static void trial(Minecraft mc, Realm realm, int at) {
        ContinentSite lair = ContinentSite.of(realm, ContinentSite.Kind.LAIR);
        BreathEncounter[] now = {null};
        then(5, () -> server(p -> {
            reach(p, realm);
            Districts.seals(realm).forEach(NenCapabilityProvider.get(p).expedition()::light);
            ExpeditionAccess.travel(p, lair);
        }));
        when(() -> isGroundLoaded(mc, lair), GROUND_WAIT, () -> server(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.setInvulnerable(true);
            NenCapabilityProvider.get(p).setGyoActiveTicks(1200);
            ExpeditionEvents.challenge(p, lair);
            now[0] = StoryEncounters.current(p) instanceof BreathEncounter b ? b : null;
        }));
        when(() -> now[0] != null && now[0].hasBegun(), 20 * 60, () -> {
            if (now[0] == null || !now[0].hasBegun()) error("La guarida de " + realm.id + " no empieza");
            mc.setScreen(null);
            mc.player.setYRot(180);
            mc.player.setXRot(10);
        });
        then(at, () -> photo(mc, "aliento-" + realm.calamity));
        then(1, () -> {
            Vec3 me = mc.player.position(), middle = new Vec3(lair.x + 0.5, lair.floor, lair.z + 0.5).subtract(me);
            camera = new ArmorStand(mc.level, me.x, me.y, me.z);
            look(mc, middle.add(7, 10, 8), middle);
        });
        then(2, () -> photo(mc, "aliento-" + realm.calamity + "-arriba"));
        then(1, () -> {
            inside(mc);
            server(StoryEncounters::forget);
        });
        then(60, () -> { }); // que se le pase la espera de haber perdido
    }

    /** El Continente Oscuro tal como lo dibuja el juego, desde lejos: hace falta más distancia de visión que en el resto. */
    private static void continent(Minecraft mc) {
        then(5, () -> server(p -> {
            if (BossArena.isInFight(p.getUUID())) BossArena.forfeit(p);
        }));
        then(40, () -> see(mc, 12));
        place(mc, "puertas", new Vec3(-52, 34, -84), new Vec3(4, 34, 40));
        place(mc, "campamento", new Vec3(-30, 26, 44), new Vec3(2, 6, -6));
        place(mc, "maravilla_tierra_roja", new Vec3(-74, 40, 40), new Vec3(0, 40, -70));
        place(mc, "guarida_dunas_hueso", new Vec3(-52, 26, 44), new Vec3(0, 24, -10));
        place(mc, "maravilla_selva_muda", new Vec3(-60, 34, 66), new Vec3(0, 60, -70));
        place(mc, "faro_grieta", new Vec3(-17, 50, 36), new Vec3(0, 6, -10));
        place(mc, "maravilla_blanco_sin_fin", new Vec3(-20, 66, 40), new Vec3(0, 0, -70));
        place(mc, "maravilla_fraguas", new Vec3(-60, 30, 40), new Vec3(0, 30, -70));
        place(mc, "maravilla_mar_colgante", new Vec3(-66, -34, 78), new Vec3(4, -14, 0));
        place(mc, "maravilla_tierra_viva", new Vec3(-60, 50, 30), new Vec3(0, 0, -70));
        then(1, () -> see(mc, 4));
    }

    // ── El Sin Nombre ─────────────────────────────────────────────────────────

    /** El sitio, los ecos y la grieta más cercana, y después sus pantallas con algo ya ganado. */
    private static void nameless(Minecraft mc) {
        then(1, () -> see(mc, 8));
        spot(mc, "llegada", p -> NamelessDebug.go(p, 0), new Vec3(-24, 17, 26), new Vec3(2, 3, -12));
        spot(mc, "honda", p -> NamelessDebug.go(p, 6), new Vec3(-26, 24, 26), new Vec3(20, 0, -30));
        spot(mc, "grieta", p -> NamelessDebug.rift(p, ""), new Vec3(-15, 9, 13), new Vec3(1, 4, -6));
        then(5, () -> server(p -> {
            NamelessDebug.riches(p);
            Echoes.Kind[] kinds = {Echoes.Kind.GUARDIA, Echoes.Kind.MERCENARIO, Echoes.Kind.ALQUIMISTA, Echoes.Kind.CENTINELA, Echoes.Kind.VIDENTE};
            for (int i = 0; i < kinds.length; i++) {
                WorldNpcEntity foe = kinds[i].type().create(p.serverLevel());
                Echoes.make(foe, kinds[i], 6, i == 2);
                foe.setNoAi(true);
                double x = p.getX() - 4 + i * 2, z = p.getZ() + 6 + (i % 2) * 1.5;
                foe.moveTo(x, p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z)), z, 180, 0);
                foe.setYHeadRot(180);
                p.serverLevel().addFreshEntity(foe);
            }
        }));
        then(5, () -> {
            see(mc, 6);
            look(mc, new Vec3(0, 2.4, -1.5), new Vec3(0, 1.2, 7));
        });
        then(30, () -> photo(mc, "sin-nombre-ecos"));
        then(1, () -> {
            inside(mc);
            mc.player.setYRot(150);
            mc.player.setXRot(-6);
        });
        then(30, () -> photo(mc, "sin-nombre-hud"));
        String[] tabs = {"viaje", "fila", "titulos", "ceniza"};
        for (int i = 0; i < tabs.length; i++) {
            int tab = i;
            screen(mc, "sin-nombre-" + tabs[i], () -> new NamelessScreen(tab));
        }
        then(1, () -> {
            CompoundTag data = ClientNenData.nameless().copy(), row = new CompoundTag(), have = new CompoundTag();
            row.putString("mode", Row.Mode.TWISTED.id);
            row.putInt("beaten", 4);
            row.putInt("ticks", 6_340);
            row.putInt("wait", 38 * 20);
            row.putString("next", "neferpitou");
            row.putString("burden", com.myhunterxh.nameless.Burden.SIN_KEN.id);
            net.minecraft.nbt.ListTag offer = new net.minecraft.nbt.ListTag();
            for (Favor f : new Favor[] {Favor.CORAZA, Favor.ALIENTO, Favor.GRIETA}) offer.add(net.minecraft.nbt.StringTag.valueOf(f.id));
            row.put("offer", offer);
            have.putInt(Favor.CORAZA.id, 1);
            have.putInt(Favor.BRASAS.id, 2);
            have.putInt(Favor.SED.id, 1);
            row.put("favors", have);
            data.put("row", row);
            ClientNenData.applyNameless(data);
        });
        screen(mc, "sin-nombre-favor", FavorScreen::new);
        then(4, () -> inside(mc));
        then(10, () -> photo(mc, "sin-nombre-fila-hud"));
        then(1, () -> server(p -> NamelessTrip.handle(p, "leave")));
        then(20, () -> see(mc, 4));
    }

    /** Una vista de allí, contada desde donde se queda el jugador. */
    private static void spot(Minecraft mc, String name, java.util.function.Consumer<ServerPlayer> go, Vec3 from, Vec3 to) {
        then(5, () -> server(p -> {
            p.setGameMode(GameType.CREATIVE);
            go.accept(p);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }));
        then(20, () -> { });
        when(() -> com.myhunterxh.dimension.Nameless.isHere(mc.level) && isGroundLoaded(mc), GROUND_WAIT, () -> {
            if (!com.myhunterxh.dimension.Nameless.isHere(mc.level)) error("sin-nombre-" + name + ": no se llega");
            if (mc.player.isInWall()) error("sin-nombre-" + name + ": se aparece dentro de un bloque");
            mc.setScreen(null);
            Vec3 at = mc.player.position();
            camera = new ArmorStand(mc.level, at.x, at.y, at.z);
            look(mc, from, to);
        });
        when(drawn(mc), DRAW_WAIT, () -> photo(mc, "sin-nombre-" + name));
        then(1, () -> inside(mc));
    }

    /**
     * Hasta dónde se ve. Cambiar el ajuste no basta, porque el menú de opciones además avisa: sin eso, el servidor sigue mandando el
     * terreno de antes y lo que falta no llega nunca.
     */
    static void see(Minecraft mc, int chunks) {
        mc.options.renderDistance().set(chunks);
        mc.options.broadcastOptions();
    }

    /** Cuánto se espera a que llegue todo el terreno que se ve. */
    private static final int GROUND_WAIT = 20 * 40;

    /** Cuánto se espera, como mucho, al suelo del propio sitio. Una máquina lenta de la CI tarda más que lo de arriba. */
    static final int SITE_WAIT = 20 * 120;

    /** Tiempo que se le da a dibujar todo lo que se ve: aquí no hay tarjeta gráfica. */
    static final int DRAW_WAIT = 20 * 45;

    /** ¿Lleva un segundo sin tener nada pendiente de dibujar? A veces se queda sin trabajo un instante antes de acabar. */
    static BooleanSupplier drawn(Minecraft mc) {
        int[] calm = {0};
        return () -> {
            calm[0] = mc.levelRenderer.hasRenderedAllSections() ? calm[0] + 1 : 0;
            return calm[0] >= 20;
        };
    }

    /** A cuántos bloques de un sitio se puede aparecer. */
    private static final int AWAY = 130;

    private static boolean isGroundLoaded(Minecraft mc, ContinentSite site) {
        return site.distance(mc.player.getX(), mc.player.getZ()) <= AWAY && isGroundLoaded(mc);
    }

    /** ¿Ha llegado el terreno que sale en la foto, el de alrededor y el del sitio? Se ve hasta más lejos, pero solo para que la niebla no lo tape. */
    private static boolean hasGround(Minecraft mc, ContinentSite site) {
        return site.distance(mc.player.getX(), mc.player.getZ()) <= AWAY && isGroundLoaded(mc, mc.player.chunkPosition().x, mc.player.chunkPosition().z, 6)
                && isGroundLoaded(mc, site.x >> 4, site.z >> 4, 5);
    }

    private static boolean isGroundLoaded(Minecraft mc, int cx, int cz, int r) {
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (!mc.level.getChunkSource().hasChunk(cx + x, cz + z)) return false;
        return true;
    }

    /** ¿Ha llegado todo el terreno que se manda alrededor del jugador? Se manda en círculo: aquí se mira el cuadrado que cabe dentro. */
    static boolean isGroundLoaded(Minecraft mc) {
        return isGroundLoaded(mc, mc.player.chunkPosition().x, mc.player.chunkPosition().z, (int) Math.ceil(mc.options.renderDistance().get() / Math.sqrt(2)));
    }

    private static void place(Minecraft mc, String id, Vec3 from, Vec3 to) {
        ContinentSite site = ContinentSite.byId(id);
        then(5, () -> server(p -> {
            p.setGameMode(GameType.CREATIVE);
            if (!ExpeditionAccess.visit(p, site)) error("No se puede ir a " + id);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }));
        when(() -> hasGround(mc, site), SITE_WAIT, () -> {
            // Sin esto, la foto de otro sitio pasaba por buena.
            double away = site.distance(mc.player.getX(), mc.player.getZ());
            if (mc.player.isInWall()) error(id + ": se aparece dentro de un bloque");
            if (away > AWAY) error(id + ": la foto no es de ahí (a " + (int) away + " bloques)");
            else if (!hasGround(mc, site)) error(id + ": no llega todo el terreno");
            mc.setScreen(null);
            Vec3 at = mc.player.position();
            camera = new ArmorStand(mc.level, at.x, at.y, at.z);
            look(mc, from, to);
        });
        when(drawn(mc), DRAW_WAIT, () -> photo(mc, "continente-" + id));
        then(1, () -> inside(mc));
    }

    /** La cámara, donde esté el jugador. */
    static void standIn(Minecraft mc) {
        Vec3 at = mc.player.position();
        camera = new ArmorStand(mc.level, at.x, at.y, at.z);
    }

    /** La cámara en un punto y mirando a otro, los dos contados desde el jugador. */
    static void look(Minecraft mc, Vec3 from, Vec3 to) {
        mc.setScreen(null);
        mc.options.hideGui = true;
        mc.getToasts().clear();
        Vec3 at = mc.player.position().add(from).subtract(0, camera.getEyeHeight(), 0), dir = to.subtract(from);
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)), pitch = (float) -Math.toDegrees(Math.atan2(dir.y, Math.hypot(dir.x, dir.z)));
        camera.absMoveTo(at.x, at.y, at.z, yaw, pitch);
        camera.yHeadRot = camera.yHeadRotO = yaw;
        camera.yBodyRot = camera.yBodyRotO = yaw;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(camera);
    }

    /** Foto desde los ojos del jugador y desde arriba, con el aviso a medio llenar. */
    private static void boss(Minecraft mc, String id, String move, BossMode mode) {
        then(5, () -> {
            inside(mc);
            server(p -> {
                p.setGameMode(GameType.CREATIVE);
                if (BossArena.isInFight(p.getUUID())) BossArena.forfeit(p);
            });
        });
        then(25, () -> server(p -> {
            if (!BossArena.start(p, Bosses.byId(id), mode)) error(id + ": el combate no empieza");
        }));
        then(70, () -> {
            mc.setScreen(null);
            mc.player.setYRot(180.0F);
            mc.player.setXRot(8.0F);
            server(p -> {
                BossBrain b = BossArena.brainOf(p.getUUID());
                if (b == null || !b.force(move)) error(id + ": no se puede forzar " + move);
            });
        });
        then(LATE.getOrDefault(move, 13), () -> photo(mc, "jefe-" + id + "-" + move + (mode == BossMode.EMPOWERED ? "-pot" : "")));
        then(1, () -> { above(mc); });
        then(2, () -> photo(mc, "jefe-" + id + "-" + move + (mode == BossMode.EMPOWERED ? "-pot" : "") + "-arriba"));
        then(1, () -> inside(mc));
    }

    /** Un ataque escondido, con el aviso de la punzada, y otra vez el mismo visto con el Gyo desde dentro y desde arriba. */
    private static void hidden(Minecraft mc, String id, String move) {
        boss(mc, id, move, BossMode.NORMAL);
        for (boolean gyo : new boolean[] {false, true}) {
            String name = "in-" + id + (gyo ? "-gyo" : "");
            then(60, () -> server(p -> {
                INenCapability cap = NenCapabilityProvider.get(p);
                cap.setGyoCooldownTicks(0);
                cap.setGyoActiveTicks(gyo ? 600 : 0);
                NenCapabilityProvider.sync(p);
                BossBrain b = BossArena.brainOf(p.getUUID());
                if (b == null || !b.force(move)) error(id + ": no se puede forzar " + move);
            }));
            then(26, () -> photo(mc, name));
            then(1, () -> above(mc));
            then(2, () -> photo(mc, name + "-arriba"));
            then(1, () -> inside(mc));
        }
        then(1, () -> server(p -> NenCapabilityProvider.get(p).setGyoActiveTicks(0)));
    }

    /** Un choque de principio a fin: el aviso de que toca soltar, trabados desde los ojos y desde fuera, y cómo acaba. */
    private static void clash(Minecraft mc) {
        int window = NenConfig.COMMON.clashWindow.get();
        then(5, () -> {
            inside(mc);
            server(p -> { if (BossArena.isInFight(p.getUUID())) BossArena.forfeit(p); });
        });
        then(25, () -> server(p -> {
            p.setGameMode(GameType.CREATIVE);
            NenConfig.COMMON.clashWindow.set(200); // aquí el juego va a tirones: que dé tiempo a la foto
            if (!BossArena.start(p, Bosses.byId("uvogin"), BossMode.NORMAL)) error("choque: el combate no empieza");
        }));
        then(70, () -> server(p -> {
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.learnHatsu("nen_ball");
            cap.setHatsuCooldown("nen_ball", 0);
            cap.setCurrentAura(cap.getMaxAura());
            NenCapabilityProvider.sync(p);
            Clashes.rested(p);
            BossBrain b = BossArena.brainOf(p.getUUID());
            if (b != null) b.stagger(80);
            CastAnim.beginCharge(p, HatsuRegistry.get("nen_ball"));
        }));
        then(50, () -> server(p -> {
            BossBrain b = BossArena.brainOf(p.getUUID());
            if (b == null || !b.force("big_bang")) error("choque: no se puede forzar el ataque");
            else p.lookAt(EntityAnchorArgument.Anchor.EYES, b.boss.getEyePosition());
        }));
        when(() -> ClientClash.readyFor() >= 3, 60, () -> {
            if (ClientClash.readyFor() < 0) error("choque: no avisa de que se puede soltar");
            mc.gui.getChat().clearMessages(false);
            photo(mc, "choque-suelta");
            PacketDistributor.sendToServer(new ChargedHatsuPacket("nen_ball", 40));
        }, 0);
        for (int i = 1; i <= 4; i++) beat(mc, i); // y el quinto se deja pasar: las fotos paran un momento el juego
        then(4, () -> photo(mc, "choque"));
        then(1, () -> above(mc));
        then(2, () -> photo(mc, "choque-arriba"));
        then(0, () -> inside(mc));
        when(() -> ClientClash.state() == ClashPacket.State.WON, 60, () -> {
            if (ClientClash.state() != ClashPacket.State.WON) error("choque: acaba en " + ClientClash.state());
        }, 0);
        then(4, () -> {
            mc.gui.getChat().clearMessages(false);
            photo(mc, "choque-gana");
        });
        then(1, () -> NenConfig.COMMON.clashWindow.set(window));
    }

    /** Pulsa en ese compás. */
    private static void beat(Minecraft mc, int beat) { when(() -> ClientClash.isAt(beat), 60, () -> { if (ClientClash.isAt(beat)) ClientClash.press(); }, 0); }

    /** Los que se entienden mejor cuando ya han empezado. */
    private static final Map<String, Integer> LATE = Map.of("shadow_needle", 30, "decoys", 40, "doctor_blythe", 45, "serve", 28,
            "bull_charge", 16, "ball_rain", 34, "supernova", 28, "gungi", 20, "big_bang", 22);

    /** Desde una esquina alta de la arena, mirando al centro. */
    private static void above(Minecraft mc) {
        Vec3 c = mc.player.position().add(0, 0, -8);
        mc.options.hideGui = true;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        camera = new ArmorStand(mc.level, c.x, c.y, c.z);
        Vec3 at = c.add(11.5, 9.0, 11.5), look = c.subtract(at.add(0, camera.getEyeHeight(), 0));
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
        camera.absMoveTo(at.x, at.y, at.z, yaw, pitch);
        camera.yHeadRot = camera.yHeadRotO = yaw;
        camera.yBodyRot = camera.yBodyRotO = yaw;
        mc.setCameraEntity(camera);
    }

    /** El Creador con una técnica a medio montar y la animación parada en el tick {@code at}. */
    private static HatsuCreatorScreen creator(HatsuCreatorScreen.Tab tab, float at, HatsuCastMode mode, List<CustomEffect> effects,
                                              List<Counterpart> oaths) {
        return creator(tab, at, mode, effects, oaths, new Craft(40, Set.of(), 0));
    }

    private static HatsuCreatorScreen creator(HatsuCreatorScreen.Tab tab, float at, HatsuCastMode mode, List<CustomEffect> effects,
                                              List<Counterpart> oaths, Craft craft) {
        HatsuDraft d = new HatsuDraft(NenType.EMITTER, craft);
        d.setName("Estrella de Pórpora");
        d.setCastMode(mode);
        for (CustomEffect e : effects) if (!d.effects().contains(e)) d.toggle(e);
        if (!effects.contains(CustomEffect.PROJECTILE)) d.toggle(CustomEffect.PROJECTILE);
        for (Counterpart oath : oaths) d.toggle(oath);
        d.set(HatsuDial.DAMAGE, 9);
        d.set(HatsuDial.MULTISHOT, 2);
        d.set(HatsuDial.HOMING, 1);
        d.set(HatsuDial.CRATER, 1);
        d.set(HatsuDial.JUMPS, 3);
        d.set(HatsuDial.RADIUS, 5);
        d.set(HatsuDial.ECHO, 0.3);
        d.set(HatsuDial.MARK, 0.15);
        d.set(HatsuDial.SHIELD, 2);
        return new HatsuCreatorScreen(d, tab, at);
    }

    private static HunterPhoneScreen phone() {
        return new HunterPhoneScreen("gon,netero", "", "gon,killua,hisoka",
                "FF6FCF6FEl Examen del Cazador\nLlama a Killua Zoldyck para que venga. Pasa su prueba y te enseñará tu primer Hatsu.");
    }

    /** Los instructores: sin prueba, con ella, enseñando, cerrados, y en la agenda conocidos y por conocer. */
    private static void mentors(Minecraft mc) {
        then(1, () -> server(p -> {
            INenCapability cap = NenCapabilityProvider.get(p);
            for (Teacher t : List.of(Teacher.GON, Teacher.KILLUA, Teacher.BISCUIT)) cap.addMentorContact(t.id);
            cap.addMentorLoyalty("gon", 6);
            cap.addMentorLoyalty("killua", 58);
            cap.addCompletedTrust("killua");
            cap.unlockUmbrella(Teacher.KILLUA.umbrella().id());
            cap.learnHatsu(Teacher.KILLUA.umbrella().rootTechniqueId());
            cap.bonds().mark(Teacher.KILLUA, BondState.Daily.LESSON, Bonds.today(p));
            NenCapabilityProvider.sync(p);
        }));
        then(10, () -> { });
        for (Teacher t : List.of(Teacher.GON, Teacher.KILLUA, Teacher.ILLUMI, Teacher.RAZOR)) {
            screen(mc, "mentor-" + t.id, () -> new TrainingScreen(t.entity().create(mc.level)));
        }
        for (Teacher t : List.of(Teacher.GON, Teacher.KILLUA, Teacher.SHIZUKU, Teacher.MERUEM)) {
            screen(mc, "agenda-" + t.id, () -> phone().show(t));
        }
        clan(mc);
        trips(mc);
        stars(mc);
        lesson(mc, Teacher.PAIRO, "sombras");
        lesson(mc, Teacher.ILLUMI, "aguante");
        // Las bolas escondidas de Hisoka, que solo se ven con el Gyo.
        then(1, () -> server(p -> NenCapabilityProvider.get(p).setGyoActiveTicks(600)));
        lesson(mc, Teacher.HISOKA, "oculto");
        then(1, () -> server(p -> NenCapabilityProvider.get(p).setGyoActiveTicks(0)));
    }

    /** Un clan ya hecho: sus seis pestañas, colocar un edificio y el pueblo de día. */
    private static void clan(Minecraft mc) {
        then(1, () -> {
            see(mc, 8);
            server(p -> {
                INenCapability cap = NenCapabilityProvider.get(p);
                cap.innate().setRebirths(2);
                cap.addJenny(300_000);
                cap.addMentorLoyalty("gon", 100);
                cap.expedition().light(ContinentSite.all().stream().filter(s -> s.realm == Realm.UMBRAL).findFirst().orElseThrow());
                HunterAttributes.addEffort(cap, com.myhunterxh.nen.HunterAttribute.FUERZA, HunterAttributes.effortFor(40));
                NenCapabilityProvider.sync(p);
                Landing.to(p, p.serverLevel(), p.getX() + 400, p.getY(), p.getZ(), p.getYRot(), p.getXRot());
            });
        });
        // Recién fundado: la hoguera, quien ha venido a ver y lo primero que aconseja la guía.
        then(1, () -> server(p -> {
            p.serverLevel().setDayTime(3_000);
            Clan clan = ClanDebug.found(p, p.blockPosition().offset(3, 0, 0));
            clan.name = "Los del Puente";
            Clans.open(p, "");
        }));
        then(160, () -> photo(mc, "gui-clan-nuevo"));
        then(1, () -> mc.setScreen(null));
        then(1, () -> look(mc, new Vec3(-7, 5, -7), new Vec3(3, 0, 0)));
        then(60, () -> photo(mc, "clan-hoguera"));
        screen(mc, "clan-fundar", () -> new ClanNameScreen(mc.player.blockPosition(), net.minecraft.network.chat.CommonComponents.EMPTY));
        then(60, () -> server(p -> {
            Clan clan = ClanDebug.found(p, p.blockPosition().offset(3, 0, 0));
            clan.name = "Los del Puente";
            ClanDebug.town(p.serverLevel(), clan, 2);
            p.serverLevel().setDayTime(3_000);
            ClanDebug.pass(clan, 4, p.getRandom());
            for (Mission m : List.copyOf(clan.offers)) {
                List<Member> team = clan.members.stream().filter(Member::ready).skip(6).limit(2).toList();
                if (Dispatch.send(clan, m, team) == null) break;
            }
            Clans.open(p, "");
        }));
        for (ClanScreen.Tab tab : ClanScreen.Tab.values()) {
            then(20, () -> {
                if (mc.screen instanceof ClanScreen s) s.show(tab).row(tab == ClanScreen.Tab.OBRAS ? 1 : 0);
                else error("El clan no se abre: " + mc.screen);
            });
            then(20, () -> photo(mc, "gui-clan-" + tab.name().toLowerCase(java.util.Locale.ROOT)));
        }
        then(1, () -> { if (mc.screen instanceof ClanScreen s) s.show(ClanScreen.Tab.GENTE).row(s.rows() - 1); });
        then(20, () -> photo(mc, "gui-clan-candidato"));
        then(1, () -> { if (mc.screen instanceof ClanScreen s) s.show(ClanScreen.Tab.MISIONES).row(s.rows() - 1); });
        then(20, () -> photo(mc, "gui-clan-encargo"));
        then(1, () -> { if (mc.screen instanceof ClanScreen s) s.show(ClanScreen.Tab.OBRAS).row(0); });
        then(20, () -> photo(mc, "gui-clan-obra-sede"));
        then(1, () -> { if (mc.screen instanceof ClanScreen s) s.show(ClanScreen.Tab.OBRAS).row(s.rows() - 1); });
        then(20, () -> photo(mc, "gui-clan-obra-nueva"));
        // Un estandarte propio: elegirlo y verlo por todo el pueblo.
        then(1, () -> server(p -> p.getInventory().setItem(6, designed(p))));
        then(10, () -> {
            if (!(mc.screen instanceof ClanScreen s)) return;
            s.show(ClanScreen.Tab.SEDE);
            PacketDistributor.sendToServer(new ClanActionPacket("flag|6"));
        });
        then(20, () -> photo(mc, "gui-clan-sede-2"));
        then(1, () -> { if (mc.screen instanceof ClanScreen s) mc.setScreen(s.flags()); });
        then(20, () -> photo(mc, "gui-clan-estandarte"));
        then(1, () -> mc.setScreen(null));
        then(120, () -> look(mc, new Vec3(-30, 26, -30), new Vec3(6, 0, 2)));
        then(60, () -> photo(mc, "clan-pueblo"));
        then(1, () -> look(mc, new Vec3(34, 22, 26), new Vec3(-4, 2, -4)));
        then(40, () -> photo(mc, "clan-pueblo-2"));
        then(1, () -> look(mc, new Vec3(1, 3.2, 1), new Vec3(3, 2, -14)));
        then(40, () -> photo(mc, "clan-dojo"));
        then(1, () -> look(mc, new Vec3(-0.5, 2.6, -3.2), new Vec3(3.5, 1.2, 0.5)));
        then(40, () -> photo(mc, "clan-estandarte"));
        // El pabellón de Mauro, de frente y a media altura.
        Vec3[] lodge = new Vec3[2];
        then(1, () -> server(p -> {
            Clan clan = Clans.of(p.server).owned(p);
            Building b = clan == null ? null : clan.first(BuildingKind.PABELLON);
            if (b == null) return;
            lodge[0] = b.at(-5, 13, -11).getCenter();
            lodge[1] = b.at(b.kind.width / 2, 3, b.kind.depth / 2).getCenter();
        }));
        then(20, () -> {
            if (lodge[1] == null) error("El pueblo no tiene pabellón");
            else look(mc, lodge[0].subtract(mc.player.position()), lodge[1].subtract(mc.player.position()));
        });
        then(60, () -> photo(mc, "clan-pabellon"));
        // Los mismos, con la túnica de quien fundó el clan.
        then(1, () -> server(p -> {
            RobeState robe = NenCapabilityProvider.get(p).robe();
            robe.give();
            robe.setDesign(painted(RobeCut.HAIR).design());
            robe.share(true);
        }));
        then(5, () -> look(mc, new Vec3(2, 2.6, -5), new Vec3(3, 1.4, -14)));
        then(55, () -> photo(mc, "clan-tunica"));
        then(1, () -> server(p -> Clans.open(p, "")));
        then(30, () -> { if (mc.screen instanceof ClanScreen s) s.show(ClanScreen.Tab.GENTE).row(1); });
        then(20, () -> photo(mc, "gui-clan-tunica"));
        then(1, () -> {
            mc.setScreen(null);
            server(p -> {
                RobeState robe = NenCapabilityProvider.get(p).robe();
                robe.share(false);
                robe.wear(false);
            });
        });
        // Alguien se va contigo: a tu lado, en una pelea y su ficha.
        then(1, () -> server(p -> {
            Clan clan = Clans.of(p.server).owned(p);
            if (clan == null) return;
            Landing.to(p, p.serverLevel(), p.getX() + 300, p.getY(), p.getZ(), 180, 0);
            ClanDebug.company(p, clan, NenType.EMITTER);
        }));
        then(120, () -> server(p -> {
            net.minecraft.world.entity.monster.Husk foe = net.minecraft.world.entity.EntityType.HUSK.create(p.serverLevel());
            if (foe == null) return;
            foe.moveTo(p.getX(), p.getY(), p.getZ() - 7, 0, 0);
            foe.setNoAi(true);
            p.serverLevel().addFreshEntity(foe);
            foe.hurt(p.damageSources().playerAttack(p), 1);
        }));
        then(1, () -> look(mc, new Vec3(8, 3.4, -1), new Vec3(0, 1, -3)));
        then(24, () -> photo(mc, "clan-contigo"));
        then(1, () -> server(p -> {
            Escort with = Escort.of(p);
            if (with == null || with.body() == null) return;
            p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, p.getBoundingBox().inflate(20)).forEach(net.minecraft.world.entity.Entity::discard);
            Clans.open(p, "member:" + with.who().id);
        }));
        then(30, () -> {
            if (mc.screen instanceof ClanScreen) photo(mc, "gui-clan-contigo");
            else error("Nadie del clan ha venido: " + mc.screen);
        });
        then(1, () -> mc.setScreen(null));
        // Colocar un edificio: se ve entero antes de pagarlo.
        then(1, () -> server(p -> {
            ClanDebug.forget(p);
            Landing.to(p, p.serverLevel(), p.getX() + 300, p.getY(), p.getZ(), p.getYRot(), p.getXRot());
        }));
        then(60, () -> {
            Clan clan = new Clan(mc.player.getUUID(), "");
            clan.banner = mc.player.blockPosition().offset(-14, 0, 6);
            inside(mc);
            mc.player.setYRot(0);
            mc.player.setXRot(9);
            PlotPlacer.begin(clan, BuildingKind.CASA);
        });
        then(20, () -> photo(mc, "clan-colocar"));
        then(1, PlotPlacer::end);
        then(1, () -> see(mc, 4));
    }

    /** Llegar lejos antes que el terreno, que en la 1.21.1 puede pasar siempre. Se le quita a propósito: por su cuenta solo falta algunas veces. */
    private static void trips(Minecraft mc) {
        // Mirando desde un soporte, el cliente no le dice al servidor dónde está y nadie puede corregirlo. Tiene que bastar con GroundWait.
        then(1, () -> look(mc, new Vec3(0, 3, -6), new Vec3(0, 1, 0)));
        trip(mc, "desde fuera", true);
        // Y como se juega, pero sin GroundWait: ahí es el servidor quien no le deja bajar.
        then(1, () -> {
            inside(mc);
            NeoForge.EVENT_BUS.unregister(GroundWait.class);
        });
        trip(mc, "solo el servidor", false);
        then(1, () -> NeoForge.EVENT_BUS.register(GroundWait.class));
    }

    /** Tres segundos sin el trozo que se pisa, y otro viaje a donde sí llega. Con {@code waits}, ni el cliente baja; sin ella, no baja donde cuenta, que es el servidor. */
    private static void trip(Minecraft mc, String how, boolean waits) {
        Vec3[] from = {Vec3.ZERO};
        double[] seen = {0}, real = {0}; // lo más que baja en el cliente y en el servidor
        int[] ticks = {0};
        then(1, () -> {
            from[0] = mc.player.position();
            server(p -> {
                p.setGameMode(GameType.SURVIVAL);
                Landing.to(p, p.serverLevel(), from[0].x + 300, from[0].y, from[0].z, 0, 0);
            });
        });
        STEPS.add(new Step(0, () -> {
            if (mc.player.getX() < from[0].x + 200) return false;
            mc.level.getChunkSource().drop(mc.player.chunkPosition());
            seen[0] = Math.max(seen[0], from[0].y - mc.player.getY());
            server(p -> real[0] = Math.max(real[0], from[0].y - p.getY()));
            return ++ticks[0] >= 60;
        }, 20 * 30, () -> {
            MyHunterXH.LOGGER.info("VIAJE {} | {} ticks sin suelo | baja {} en el cliente y {} en el servidor", how, ticks[0], seen[0], real[0]);
            if (ticks[0] < 60) error("Viaje " + how + ": no se llega");
            if (waits ? seen[0] > 0.01 : real[0] > 1) error("Viaje " + how + ": se cae " + Math.max(seen[0], real[0]) + " bloques");
            server(p -> Landing.to(p, p.serverLevel(), from[0].x + 600, from[0].y, from[0].z, 0, 0));
        }));
        when(() -> mc.player.getX() > from[0].x + 500 && isGroundLoaded(mc, mc.player.chunkPosition().x, mc.player.chunkPosition().z, 1), SITE_WAIT, () -> {
            if (mc.player.getX() < from[0].x + 500 || Math.abs(mc.player.getY() - from[0].y) > 0.01) error("Viaje " + how + ": acaba en " + mc.player.position() + " y salía de " + from[0]);
            server(p -> p.setGameMode(GameType.CREATIVE));
        });
    }

    /** Pone algo en los datos que ve la pantalla, sin tocar los del servidor, y le hace la foto. */
    private static void pretend(Minecraft mc, String name, Consumer<INenCapability> with, Supplier<Screen> open) {
        Runnable apply = () -> {
            INenCapability cap = ClientNenData.localPlayer();
            if (cap != null) with.accept(cap);
        };
        then(4, () -> {
            apply.run();
            mc.setScreen(open.get());
        });
        then(14, () -> {
            apply.run();
            mc.getToasts().clear();
        });
        then(1, () -> photo(mc, "gui-" + name));
        then(1, () -> mc.setScreen(null));
    }

    /** La prueba de la segunda y la tercera estrella, la de la segunda vida, y Mauro: al llegar, enseñando y comprando. */
    private static void stars(Minecraft mc) {
        Consumer<INenCapability> first = cap -> {
            StarState s = cap.stars();
            s.load(new CompoundTag());
            s.setEnrolled(true);
            s.note(1, Pace.NORMAL);
            for (String id : List.of("cow", "zombie", "wolf")) s.hunted("minecraft:" + id, Grade.C);
            var u = Teacher.KILLUA.umbrella();
            s.practise(u.nodes().get(0).techniqueId(), 46);
            s.practise(u.nodes().get(1).techniqueId(), 17);
            cap.innate().setRebirths(0);
            cap.setArenaFloor(3);
            cap.setHunterXP(2_140);
            cap.setHunterRank(HunterRank.STAR_1);
        };
        Consumer<INenCapability> second = first.andThen(cap -> {
            cap.stars().pass(HunterRank.STAR_2);
            cap.setHunterRank(HunterRank.STAR_2);
            cap.setHunterXP(4_300);
            for (Trick t : List.of(Trick.PULSO, Trick.RASTRO)) cap.hunt().learn(t);
        });
        Consumer<INenCapability> again = second.andThen(cap -> cap.innate().setRebirths(1));
        for (int i = 0; i < 4; i++) {
            int row = i;
            pretend(mc, "prueba-" + List.of("clan", "caza", "instructor", "coliseo").get(i), first.andThen(cap -> { if (mc.screen instanceof StarTrialScreen s) s.row(row); }), () -> new StarTrialScreen(null).row(row));
        }
        pretend(mc, "prueba-tercera", second, () -> new StarTrialScreen(null));
        pretend(mc, "prueba-segunda-vida", again, () -> new StarTrialScreen(null));
        pretend(mc, "tarjeta-prueba", first, () -> new HunterCardScreen().at(2));
        then(1, () -> new HunterCardScreen().at(0));

        Consumer<INenCapability> hunter = cap -> {
            for (Trick t : List.of(Trick.PULSO, Trick.RASTRO)) cap.hunt().learn(t);
            while (cap.hunt().feat(Trick.Feat.CLEAN) < 3) cap.hunt().did(Trick.Feat.CLEAN);
            if (cap.hunt().feat(Trick.Feat.SURPRISE) < 1) cap.hunt().did(Trick.Feat.SURPRISE);
        };
        Supplier<Clan> clan = () -> {
            Clan c = new Clan(mc.player.getUUID(), "Los del Puente");
            c.banner = mc.player.blockPosition();
            c.hasMauro = true;
            Building b = new Building(c.nextId(), BuildingKind.PABELLON, c.banner, net.minecraft.world.level.block.Rotation.NONE);
            b.begin(1);
            b.finish();
            c.buildings.add(b);
            return c;
        };
        then(1, () -> server(p -> {
            p.getInventory().clearContent();
            p.getInventory().add(HuntPartItem.create(PartKind.HIDE, "minecraft:cow", Grade.C, 12));
            p.getInventory().add(HuntPartItem.create(PartKind.HORN, "minecraft:goat", Grade.D, 5));
            p.getInventory().add(HuntPartItem.create(PartKind.CLAW, "minecraft:wolf", Grade.B, 3));
        }));
        pretend(mc, "mauro-llega", cap -> { }, () -> {
            Clan c = clan.get();
            c.hasMauro = false;
            return new HuntmasterScreen(c);
        });
        pretend(mc, "mauro-trucos", hunter, () -> new HuntmasterScreen(clan.get()).at(false, 3));
        pretend(mc, "mauro-piezas", hunter, () -> new HuntmasterScreen(clan.get()).at(true, 0));
        then(1, () -> server(NenCapabilityProvider::sync));
        then(5, () -> server(HuntSyncPacket::send));
    }

    // ── El Coliseo ────────────────────────────────────────────────────────────

    /** Dónde está, cuando el servidor lo dice. */
    private static volatile BlockPos arena;

    /** La torre por fuera, el vestíbulo con su gente, un combate en la pista y lo que se ve en el mostrador y en el Teléfono. */
    private static void coliseum(Minecraft mc) {
        then(5, () -> server(p -> Coliseum.of(p.server).want()));
        when(() -> {
            server(p -> arena = Coliseum.of(p.server).site());
            return arena != null;
        }, SITE_WAIT, () -> {
            if (arena == null) error("El Coliseo no se levanta");
            see(mc, 9);
            server(p -> {
                p.setGameMode(GameType.CREATIVE);
                ColiseumTravel.bring(p);
            });
        });
        then(40, () -> { });
        when(() -> arena != null && mc.player.blockPosition().closerThan(arena, 40) && isGroundLoaded(mc), GROUND_WAIT, () -> {
            if (arena == null || !mc.player.blockPosition().closerThan(arena, 40)) error("No se llega al Coliseo");
            if (mc.player.isInWall()) error("Al Coliseo se llega dentro de un bloque");
            Vec3 at = mc.player.position();
            camera = new ArmorStand(mc.level, at.x, at.y, at.z);
            look(mc, new Vec3(-68, 30, 62), new Vec3(0, 46, -8));
        });
        when(drawn(mc), DRAW_WAIT, () -> photo(mc, "coliseo-fuera"));
        then(1, () -> look(mc, new Vec3(4.5, 3.4, 3.5), new Vec3(-1, 1.4, -14)));
        when(drawn(mc), DRAW_WAIT, () -> photo(mc, "coliseo-vestibulo"));
        then(1, () -> server(p -> {
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.setArenaFloor(11);
            cap.coliseum().setStreak(2);
            cap.coliseum().setBack(net.minecraft.core.GlobalPos.of(p.level().dimension(), p.blockPosition()));
            NenCapabilityProvider.sync(p);
        }));
        then(10, () -> inside(mc));
        screen(mc, "coliseo", ColiseumScreen::new);
        screen(mc, "telefono-coliseo-dentro", () -> phone().tab(7));
        then(5, () -> server(HeavensArena::requestBout));
        then(40, () -> {
            if (mc.player.getY() < arena.getY() + 10) error("En el Coliseo no se sube a la pista");
            look(mc, new Vec3(-2.5, 5.5, 8.5), new Vec3(6.5, 0.6, -1));
        });
        when(drawn(mc), DRAW_WAIT, () -> photo(mc, "coliseo-pista"));
        then(1, () -> {
            inside(mc);
            see(mc, 4);
            server(p -> {
                p.serverLevel().getEntitiesOfClass(com.myhunterxh.entity.MentorEntity.class, p.getBoundingBox().inflate(30)).forEach(net.minecraft.world.entity.Entity::discard);
                com.myhunterxh.nen.system.Sparring.remove(p.getUUID());
            });
        });
    }

    /** Una lección a medias, vista desde los ojos de quien aprende. */
    private static void lesson(Minecraft mc, Teacher t, String name) {
        then(5, () -> server(p -> {
            NenMentor mentor = t.entity().create(p.serverLevel());
            Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
            mentor.moveTo(at.x, p.getY(), at.z, p.getYRot() + 180, 0);
            p.serverLevel().addFreshEntity(mentor);
            if (!Lessons.start(p, mentor, t)) error("La lección de " + t + " no empieza");
        }));
        then(1, () -> inside(mc));
        then(100, () -> photo(mc, "leccion-" + name));
        then(2, () -> server(p -> {
            Lesson lesson = Lessons.of(p);
            Lessons.cancel(p);
            if (lesson != null) lesson.teacher.discard();
        }));
    }

    /** El espejo y las natas nuevas: sus pantallas, y cómo se ven puestas en el mundo. */
    private static void mirror(Minecraft mc) {
        then(1, () -> server(p -> {
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.innate().setRebirths(5);
            cap.innate().setBuild(new InnateBuild(InnateAbility.OJOS, new int[] {2, 1, 0}, Set.of(), ElementAffinity.NONE));
            Keepsakes.tickSecond(p, cap);
            for (Keepsake k : List.of(Keepsake.VOLVIO, Keepsake.BRAZOS, Keepsake.ASCUAS, Keepsake.FIRMA)) PrestigeGear.act(p, PrestigeActionPacket.Kind.WEAR, k.id);
            cap.setShuApp(ShuCategory.PICKAXE.key(), ShuApp.VEIN.id());
            cap.setShuApp(ShuCategory.PICKAXE.secondKey(), ShuApp.FORTUNE_PLUS.id());
            NenCapabilityProvider.sync(p);
        }));
        then(20, () -> { });
        for (Keepsake k : List.of(Keepsake.VOLVIO, Keepsake.AURORA, Keepsake.BRAZOS, Keepsake.SUELO, Keepsake.ASCUAS, Keepsake.RELAMPAGO, Keepsake.FIRMA, Keepsake.DOS_USOS)) {
            screen(mc, "espejo-" + k.name().toLowerCase(java.util.Locale.ROOT), () -> new MirrorScreen().at(k));
        }
        screen(mc, "shu-dos", ShuSelectScreen::new);
        for (Keepsake k : List.of(Keepsake.BRAZOS, Keepsake.ESPALDA, Keepsake.SUELO)) {
            then(1, () -> {
                outside(mc, 1.6, 1.4, 2.4);
                mc.player.setXRot(0);
                if (k != Keepsake.BRAZOS) server(p -> PrestigeGear.act(p, PrestigeActionPacket.Kind.WEAR, k.id));
            });
            then(90, () -> {
                CastPoses.Frame f = CastPoses.frame(mc.player, 0.0F);
                if (f == null || f.weight() < 1.0F) error("No se pone la postura de reposo " + k.id);
                photo(mc, "reposo-" + k.id);
            });
        }
        for (Keepsake k : List.of(Keepsake.ASCUAS, Keepsake.RELAMPAGO)) {
            for (int i = 0; i < 12; i++) then(1, () -> Trails.leave(mc, mc.player, k, 0x8CF0C8));
            then(1, () -> photo(mc, "estela-" + k.id));
            then(30, () -> { });
        }
        then(1, () -> HeraldText.receive(new HeraldPacket(mc.player.getId(), "Puño del alba", 0xFF8A3C)));
        then(10, () -> photo(mc, "firma"));
        // Los ojos, por la red de verdad: se encienden, se gasta vida y sale en el HUD.
        then(40, () -> {
            inside(mc);
            PacketDistributor.sendToServer(new InnateUsePacket());
        });
        then(20, () -> {
            photo(mc, "hud-ojos");
            if (NenCapabilityProvider.get(mc.player).innate().burn() <= 0) error("Los ojos no se encienden con la tecla");
        });
        then(1, () -> outside(mc, 0.5, 1.7, 1.4));
        then(10, () -> photo(mc, "ojos-encendidos"));
        then(1, () -> {
            inside(mc);
            server(p -> {
                INenCapability cap = NenCapabilityProvider.get(p);
                cap.innate().setRebirths(1);
                cap.innate().setBurn(0, 0, 0);
                cap.getHatsuCooldowns().clear();
                HunterAttributes.apply(p, cap);
                for (Keepsake k : List.of(Keepsake.VOLVIO, Keepsake.SUELO, Keepsake.ASCUAS, Keepsake.FIRMA)) {
                    if (k.isWorn(cap)) PrestigeGear.act(p, PrestigeActionPacket.Kind.WEAR, k.id);
                    cap.prestige().wear(k, false);
                }
                cap.nameless().setTitle("");
                PrestigeSyncPacket.send(p);
                NenCapabilityProvider.sync(p);
            });
        });
        then(10, () -> { });
    }

    /** La ficha de la pareja, la barra, las siluetas y los efectos de pantalla. Todo por la red, como en una partida. */
    private static void fusion(Minecraft mc) {
        then(1, () -> {
            inside(mc);
            if (FusionScreenFx.chain() == null) error("El sombreador de la fusión no se carga");
            server(p -> {
                p.server.setDifficulty(Difficulty.NORMAL, true); // en Pacífico no hay con quién pelear
                for (int i = 0; i < 3; i++) {
                    var foe = EntityType.HUSK.create(p.serverLevel());
                    foe.moveTo(p.getX() + 2.4 - 2.4 * i, p.getY(), p.getZ() + 5.5 + i % 2, 180, 0);
                    foe.setYHeadRot(180);
                    foe.setYBodyRot(180);
                    foe.setNoAi(true);
                    foe.setPersistenceRequired();
                    p.serverLevel().addFreshEntity(foe);
                    foe.setTarget(p);
                }
                pair(p, Pair.DRAGON, 70);
            });
        });
        then(20, () -> photo(mc, "fusion-tecla"));
        screen(mc, "pareja", () -> new FusionScreen(Pair.DRAGON).at(3));
        screen(mc, "pareja-cerrado", () -> new FusionScreen(Pair.DRAGON).at(4));
        then(1, () -> server(p -> pair(p, Pair.PEGASO, 100)));
        then(20, () -> { });
        screen(mc, "pareja-pegaso", () -> new FusionScreen(Pair.PEGASO).at(5));
        then(1, () -> server(p -> pair(p, Pair.DRAGON, 100)));
        then(20, () -> PacketDistributor.sendToServer(new InnateUsePacket()));
        then(12, () -> {
            if (!ClientFusion.isFused()) error("La tecla no funde");
            PacketDistributor.sendToServer(new FusionActionPacket(0, true));
        });
        then(14, () -> photo(mc, "fusion-llamarada"));
        then(1, () -> PacketDistributor.sendToServer(new FusionActionPacket(0, false)));
        then(2, () -> PacketDistributor.sendToServer(new FusionActionPacket(1, true)));
        then(28, () -> photo(mc, "fusion-lluvia"));
        then(10, () -> server(p -> pair(p, Pair.PEGASO, 100)));
        then(10, () -> PacketDistributor.sendToServer(new InnateUsePacket()));
        then(30, () -> PacketDistributor.sendToServer(new FusionActionPacket(0, true)));
        then(14, () -> photo(mc, "fusion-siluetas"));
        then(1, () -> PacketDistributor.sendToServer(new FusionActionPacket(0, true)));
        then(4, () -> server(p -> p.teleportTo(p.getX(), p.getY(), p.getZ() - 4)));
        then(12, () -> photo(mc, "fusion-un-paso-atras"));
        then(50, () -> server(p -> p.teleportTo(p.getX(), p.getY(), p.getZ() + 4)));
        then(4, () -> PacketDistributor.sendToServer(new FusionActionPacket(Pair.FINISH, true)));
        then(29, () -> photo(mc, "fusion-burbuja"));
        then(12, () -> photo(mc, "fusion-parado"));
        then(90, () -> {
            if (ClientFusion.isFused()) error("El remate no acaba con la fusión");
            photo(mc, "fusion-espera");
        });
        then(1, () -> server(p -> {
            pair(p, null, 0);
            for (var e : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, p.getBoundingBox().inflate(40))) e.discard();
            p.server.setDifficulty(Difficulty.PEACEFUL, true);
        }));
        then(20, () -> { });
    }

    /** Las siete combinaciones: uno que lleva el elemento, otro al lado, y lo que se ve al llegarle el segundo. */
    private static void elements(Minecraft mc) {
        for (Reaction r : Reaction.values()) {
            then(4, () -> {
                inside(mc);
                server(p -> {
                    p.server.setDifficulty(Difficulty.NORMAL, true);
                    for (int i = 0; i < 2; i++) {
                        var foe = EntityType.VINDICATOR.create(p.serverLevel());
                        foe.moveTo(p.getX() + 1.2 - 2.6 * i, p.getY(), p.getZ() + 5, 180, 0);
                        foe.setYHeadRot(180);
                        foe.setYBodyRot(180);
                        foe.setNoAi(true);
                        foe.setPersistenceRequired();
                        p.serverLevel().addFreshEntity(foe);
                        if (i == 0) Elements.touch(p, foe, r.on);
                    }
                });
            });
            then(14, () -> server(p -> vindicators(p).stream().filter(r.on::isOn).findFirst().ifPresentOrElse(
                    foe -> { if (Elements.touch(p, foe, r.by) != r) error("elementos: no sale " + r.id); }, () -> error("elementos: no se queda " + r.on.id))));
            then(6, () -> photo(mc, "combo-" + r.id));
            then(8, () -> server(p -> vindicators(p).forEach(Vindicator::discard)));
        }
        then(1, () -> server(p -> {
            p.removeAllEffects();
            p.server.setDifficulty(Difficulty.PEACEFUL, true);
        }));
        then(10, () -> { });
    }

    /** Tres personas de mentira en el grupo: una cerca, otra herida y lejos, y la tercera sin conexión. Las de verdad las mira {@link ConnectedCheck}. */
    private static void group(Minecraft mc) {
        then(2, () -> {
            inside(mc);
            ClientParty.receive(new PartyPacket("", true, List.of(
                    new PartyPacket.Member(mc.player.getGameProfile().getName(), true, true, 20, 20, 100, 100, 0xFFFFD700, 0, "overworld"),
                    new PartyPacket.Member("Marea", true, false, 31, 38, 210, 340, 0xFF1E90FF, 6, "overworld"),
                    new PartyPacket.Member("Brasa", true, false, 7, 34, 60, 290, 0xFFFF2020, 41, "overworld"),
                    new PartyPacket.Member("Ceniza", false, false, 0, 1, 0, 1, 0xFF808080, -1, ""))));
        });
        then(10, () -> {
            if (ClientParty.others().size() != 3 || !ClientParty.iLead()) error("el grupo no se cuenta bien");
            photo(mc, "grupo");
        });
        screen(mc, "telefono-grupo", () -> phone().tab(5));
        then(1, () -> ClientParty.receive(new PartyPacket("Marea", false, List.of())));
        screen(mc, "telefono-invitacion", () -> phone().tab(5));
        then(1, () -> ClientParty.receive(new PartyPacket("", false, List.of())));
    }

    /** Los cuatro sucesos recién llegados, y cómo se ven en el Teléfono, en la caravana y en el tablón. */
    private static void living(Minecraft mc) {
        for (HappeningKind kind : HappeningKind.values()) {
            then(4, () -> {
                inside(mc);
                server(p -> {
                    p.server.setDifficulty(Difficulty.NORMAL, true);
                    Happenings.open(p, kind, p.blockPosition().south(kind == HappeningKind.CARAVAN ? 6 : 8), true);
                });
            });
            then(6, () -> server(p -> p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24)).forEach(m -> {
                m.setNoAi(true);
                m.moveTo(m.getX(), m.getY(), m.getZ(), 180, 0);
                m.setYHeadRot(180);
                m.setYBodyRot(180);
            })));
            then(20, () -> mc.gui.getChat().clearMessages(false)); // el aviso taparía a quien sale en la foto
            then(2, () -> {
                if (ClientHappening.kind() != kind) error("el cliente no sabe que pasa " + kind.id);
                photo(mc, "suceso-" + kind.id);
            });
            if (kind == HappeningKind.WANTED) {
                then(1, () -> PacketDistributor.sendToServer(new PhoneActionPacket("gps:happening")));
                then(8, () -> { if (ClientNenData.gpsTarget() == null) error("el Teléfono no marca el suceso"); });
                screen(mc, "telefono-suceso", () -> phone().tab(2));
            }
            then(2, () -> server(Happenings::drop));
            then(6, () -> { if (ClientHappening.kind() != null || ClientNenData.gpsTarget() != null) error("el suceso se queda apuntado"); });
        }
        then(1, () -> server(p -> Happenings.say(p, Talk.Word.GOOD)));
        then(6, () -> { });
        screen(mc, "tienda-caravana", () -> new ShopScreen("caravana"));
        then(1, () -> server(p -> Happenings.say(p, Talk.Word.BAD)));
        then(6, () -> { });
        screen(mc, "tienda-mala-fama", () -> new ShopScreen("comerciante"));
        screen(mc, "contratos-mala-fama", MissionBoardScreen::new);
        then(1, () -> server(p -> {
            Happenings.say(p, Talk.Word.NONE);
            p.server.setDifficulty(Difficulty.PEACEFUL, true);
        }));
        then(10, () -> { });
    }

    /** Los tres campamentos, y el aura del grupo vista con el Gyo, de día y de noche. */
    private static void camps(Minecraft mc) {
        then(4, () -> {
            see(mc, 7);
            server(p -> {
                p.server.setDifficulty(Difficulty.NORMAL, true);
                p.setGameMode(GameType.CREATIVE); // que nadie se mueva por él
                p.serverLevel().setDayTime(3_000);
                // Solo ellos: en un mundo plano sale gente por todas partes, y tres juntos ya son un grupo.
                p.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, p.server);
                p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(200)).forEach(Entity::discard);
            });
        });
        for (SquadKind kind : SquadKind.values()) {
            int far = kind.reach + 12;
            then(10, () -> server(p -> Camps.summon(p, kind, p.blockPosition().south(far).below(), Rotation.NONE)));
            when(() -> !mc.level.getEntitiesOfClass(WorldNpcEntity.class, mc.player.getBoundingBox().inflate(64)).isEmpty(), SITE_WAIT, () -> {
                standIn(mc);
                look(mc, new Vec3(-0.9 * kind.reach, 0.75 * kind.reach + 1, far - 1.15 * kind.reach), new Vec3(0, 0.5, far));
            }, 40);
            when(drawn(mc), DRAW_WAIT, () -> photo(mc, "campamento-" + kind.id));
            if (kind == SquadKind.COMPANY) {
                then(1, () -> server(p -> {
                    NenCapabilityProvider.get(p).setGyoActiveTicks(4000);
                    NenCapabilityProvider.sync(p);
                }));
                when(() -> GroupAuraRenderer.seen().size() == 1, 400, () -> {
                    if (GroupAuraRenderer.seen().size() != 1) error("con el Gyo se ven " + GroupAuraRenderer.seen().size() + " grupos y hay uno");
                    look(mc, new Vec3(-7, 6, -16), new Vec3(0, 4, far));
                });
                then(40, () -> photo(mc, "aura-grupo"));
                then(1, () -> server(p -> p.serverLevel().setDayTime(15_000)));
                then(40, () -> photo(mc, "aura-grupo-noche"));
                then(1, () -> server(p -> {
                    NenCapabilityProvider.get(p).setGyoActiveTicks(0);
                    NenCapabilityProvider.sync(p);
                    p.serverLevel().setDayTime(3_000);
                }));
            }
            then(4, () -> server(Camps::drop));
            then(20, () -> { if (!mc.level.getEntitiesOfClass(WorldNpcEntity.class, mc.player.getBoundingBox().inflate(64)).isEmpty()) error("al recoger " + kind.id + " queda gente"); });
        }
        then(1, () -> {
            see(mc, 4);
            inside(mc);
            server(p -> {
                p.setGameMode(GameType.SURVIVAL);
                p.server.setDifficulty(Difficulty.PEACEFUL, true);
                p.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, p.server);
            });
        });
        then(10, () -> { });
    }

    private static List<Vindicator> vindicators(ServerPlayer p) { return p.serverLevel().getEntitiesOfClass(Vindicator.class, p.getBoundingBox().inflate(24)); }

    private static void pair(ServerPlayer p, Pair pair, int harmony) {
        INenCapability cap = NenCapabilityProvider.get(p);
        Fusions.separate(p);
        cap.fusion().setPair(pair);
        if (pair != null) cap.fusion().setHarmony(pair, harmony);
        cap.fusion().setWait(0);
        Fusions.sync(p);
    }

    /** Una túnica con de todo: motivo, filo, un dibujo a mano y tres pegatinas. */
    private static RobeDraft painted(RobeCut cut) {
        RobeDraft d = new RobeDraft(RobeDesign.BLANK);
        byte red = RobePalette.pixel(1, 2), gold = RobePalette.pixel(3, 2);
        d.apply(RobeMotif.NUBES, (byte) 0, red);
        for (int x = 0; x < RobeZone.BODY.w; x++) d.dab(RobeZone.BODY, x, RobeZone.BODY.h - 1, 1, gold, false, false);
        d.stroke(RobeZone.BODY, 8, 0, 15, 14, 1, gold, true, false);
        for (int x = 0; x < RobeZone.RIGHT_SLEEVE.w; x++) d.dab(RobeZone.RIGHT_SLEEVE, x, 20, 1, gold, false, true);
        d.setCut(cut);
        d.stick(Sticker.HISOKA, 10, 16);
        d.stick(Sticker.PAP, 34, 4);
        d.stick(Sticker.CLAN, 34, 24);
        return d;
    }

    /** El vestuario, y la túnica puesta en el mundo haciendo de todo: si algo atraviesa la tela, se ve aquí. */
    private static void robe(Minecraft mc) {
        then(1, () -> { inside(mc); mc.setScreen(new RobeScreen().at(RobeScreen.Tab.WARDROBE, RobeZone.BODY, null, 0).without()); });
        then(8, () -> photo(mc, "gui-tunica-sin"));
        then(1, () -> mc.setScreen(null));
        then(1, () -> server(p -> {
            Robes.give(p);
            for (Sticker s : Sticker.values()) if (s != Sticker.MERUEM && s != Sticker.HONDURA) NenCapabilityProvider.get(p).robe().earn(s);
            NenCapabilityProvider.get(p).robe().setDesign(painted(RobeCut.FACE).design());
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        }));
        then(30, () -> { mc.setScreen(null); });
        screen(mc, "tunica-pintar", () -> new RobeScreen().at(RobeScreen.Tab.PAINT, RobeZone.BODY, painted(RobeCut.FACE), -25));
        screen(mc, "tunica-capucha", () -> new RobeScreen().at(RobeScreen.Tab.PAINT, RobeZone.HOOD, painted(RobeCut.EYES), 0));
        screen(mc, "tunica-manga", () -> new RobeScreen().at(RobeScreen.Tab.MOTIF, RobeZone.RIGHT_SLEEVE, painted(RobeCut.HAIR), 90));
        screen(mc, "tunica-pegatinas", () -> new RobeScreen().at(RobeScreen.Tab.STICKERS, RobeZone.BODY, painted(RobeCut.FACE), 180));
        screen(mc, "tunica-ver", () -> new RobeScreen().at(RobeScreen.Tab.WARDROBE, RobeZone.BODY, painted(RobeCut.FACE), 20));
        // En el mundo, con la armadura encima y sin ella.
        then(4, () -> outside(mc, 0.9, 1.3, 2.2));
        then(6, () -> photo(mc, "tunica-con-armadura"));
        then(1, () -> server(p -> NenCapabilityProvider.get(p).robe().hide(EnumSet.of(RobeExtra.HELMET, RobeExtra.CHEST))));
        then(25, () -> photo(mc, "tunica-delante"));
        then(1, () -> outside(mc, -0.9, 1.3, -2.2));
        then(4, () -> photo(mc, "tunica-detras"));
        then(1, () -> { outside(mc, 2.2, 1.2, 0.8); mc.options.keyShift.setDown(true); });
        then(8, () -> photo(mc, "tunica-agachado"));
        then(1, () -> { mc.options.keyShift.setDown(false); mc.options.keyUp.setDown(true); });
        then(9, () -> { outside(mc, 2.2, 1.2, 0.8); photo(mc, "tunica-andando"); });
        then(2, () -> { outside(mc, 2.2, 1.2, 0.8); photo(mc, "tunica-andando-2"); });
        then(1, () -> mc.options.keyUp.setDown(false));
        for (CastFocus focus : List.of(CastFocus.PALMS, CastFocus.GROUND, CastFocus.SKY)) {
            then(12, () -> { outside(mc, 1.3, 1.3, 2.0); pose(mc, Phase.CHARGE, focus, NenType.TRANSMUTER, 60); });
            then(24, () -> photo(mc, "tunica-carga-" + focus.name().toLowerCase(java.util.Locale.ROOT)));
            then(1, () -> pose(mc, Phase.STOP, focus, NenType.TRANSMUTER, 0));
        }
        then(12, () -> server(p -> NenCapabilityProvider.get(p).robe().setDesign(painted(RobeCut.EYES).design())));
        then(25, () -> { outside(mc, 0.5, 1.7, 1.4); photo(mc, "tunica-ojos"); });
        // En primera persona, la manga.
        then(1, () -> { inside(mc); mc.player.getInventory().selected = 8; });
        then(12, () -> photo(mc, "tunica-manga-yo"));
        then(1, () -> server(p -> {
            RobeState robe = NenCapabilityProvider.get(p).robe();
            robe.wear(false);
            robe.hide(Set.of());
            p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        }));
        then(25, () -> {
            if (NenCapabilityProvider.get(mc.player).robe().isWorn()) error("El cliente no se entera de que se ha quitado la túnica");
        });
    }

    /** Un estandarte hecho en el telar. */
    private static ItemStack designed(ServerPlayer p) {
        var patterns = p.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
        ItemStack stack = new ItemStack(Items.BLACK_BANNER);
        stack.set(DataComponents.BANNER_PATTERNS, new BannerPatternLayers.Builder()
                .add(patterns.getOrThrow(BannerPatterns.GRADIENT_UP), DyeColor.RED)
                .add(patterns.getOrThrow(BannerPatterns.STRIPE_DOWNRIGHT), DyeColor.WHITE)
                .add(patterns.getOrThrow(BannerPatterns.CIRCLE_MIDDLE), DyeColor.WHITE)
                .add(patterns.getOrThrow(BannerPatterns.CREEPER), DyeColor.BLACK)
                .add(patterns.getOrThrow(BannerPatterns.TRIANGLES_BOTTOM), DyeColor.ORANGE).build());
        return stack;
    }

    private static void screen(Minecraft mc, String name, Supplier<Screen> open) {
        then(4, () -> mc.setScreen(open.get()));
        then(14, () -> { mc.getToasts().clear(); }); // un aviso de receta taparía la esquina
        then(1, () -> photo(mc, "gui-" + name));
        then(1, () -> mc.setScreen(null));
    }

    private static void npc(ServerPlayer p, EntityType<WorldNpcEntity> type, double dx, double dz, float yaw, AbstractNenNpc.Posture posture) {
        WorldNpcEntity e = type.create(p.serverLevel());
        e.moveTo(p.getX() + dx, p.getY(), p.getZ() + dz, yaw, 0.0F);
        e.setYHeadRot(yaw);
        e.setYBodyRot(yaw);
        e.setNoAi(true);
        e.setPosture(posture);
        p.serverLevel().addFreshEntity(e);
    }

    /** Un gesto rápido: cogiendo impulso y en su momento fuerte, desde fuera y desde los ojos. El del Shu lleva una espada. */
    private static void quick(Minecraft mc, CastFocus focus, NenType type) {
        boolean edge = focus == CastFocus.EDGE;
        int first = edge ? 5 : 2, second = focus.peak + 1 - first;
        if (edge) then(1, () -> {
            mc.player.getInventory().selected = 7;
            server(p -> p.getInventory().setItem(7, new ItemStack(Items.DIAMOND_SWORD)));
        });
        then(edge ? 30 : 6, () -> { outside(mc, edge ? 0.9 : 1.7, 1.5, 2.0); pose(mc, Phase.RELEASE, focus, type, 0); });
        then(first, () -> photo(mc, "fuera-impulso-" + focus.id));
        then(second, () -> photo(mc, "fuera-suelta-" + focus.id));
        then(18, () -> { inside(mc); pose(mc, Phase.RELEASE, focus, type, 0); });
        then(first, () -> photo(mc, "ojos-impulso-" + focus.id));
        then(second, () -> photo(mc, "ojos-suelta-" + focus.id));
        then(18, () -> {
            if (CastPoses.frame(mc.player, 0.0F) != null) error("El gesto " + focus.id + " no se quita solo");
            if (edge) server(p -> p.getInventory().setItem(7, ItemStack.EMPTY));
            mc.player.getInventory().selected = 0;
        });
    }

    private static void pose(Minecraft mc, Phase phase, CastFocus focus, NenType type, int ticks) {
        CastPoses.receive(new CastPosePacket(mc.player.getId(), phase, focus, type, type.getColor(), ticks));
    }

    private static void inside(Minecraft mc) {
        mc.options.hideGui = false; // con la interfaz oculta no se dibujan las manos
        mc.getToasts().clear();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(mc.player);
    }

    /** Mira al jugador desde un punto a su alrededor, con una cámara puesta en un soporte que no existe en el mundo. */
    private static void outside(Minecraft mc, double dx, double dy, double dz) {
        mc.options.hideGui = true;
        mc.getToasts().clear();
        Vec3 at = mc.player.position().add(dx, dy - camera.getEyeHeight(), dz);
        Vec3 look = mc.player.position().add(0, 1.0, 0).subtract(at.add(0, camera.getEyeHeight(), 0));
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
        camera.absMoveTo(at.x, at.y, at.z, yaw, pitch);
        camera.yHeadRot = camera.yHeadRotO = yaw;
        camera.yBodyRot = camera.yBodyRotO = yaw;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(camera);
    }

    // ── Fotos ─────────────────────────────────────────────────────────────────

    static void photo(Minecraft mc, String name) {
        File file = new File(mc.gameDirectory, "foto.png");
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(file);
            BufferedImage png = ImageIO.read(file);
            BufferedImage rgb = new BufferedImage(png.getWidth(), png.getHeight(), BufferedImage.TYPE_INT_RGB);
            rgb.createGraphics().drawImage(png, 0, 0, Color.BLACK, null);
            if (isBlank(rgb)) error("La foto " + name + " sale de un solo color");
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(rgb, "jpg", bytes);
            String text = Base64.getEncoder().encodeToString(bytes.toByteArray());
            for (int i = 0; i < text.length(); i += 4000) {
                MyHunterXH.LOGGER.info("CLIENTE_JPG:{}:{}", name, text.substring(i, Math.min(text.length(), i + 4000)));
            }
        } catch (Exception e) {
            error("Sin foto de " + name + ": " + e);
        }
    }

    /** Una pantalla negra o de un color liso es un fallo, no una foto. */
    private static boolean isBlank(BufferedImage image) {
        int min = 255, max = 0;
        for (int y = 8; y < image.getHeight(); y += 16) {
            for (int x = 8; x < image.getWidth(); x += 16) {
                int c = image.getRGB(x, y), l = ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255)) / 3;
                min = Math.min(min, l);
                max = Math.max(max, l);
            }
        }
        return max - min < 12;
    }

    /** Píxeles de un color, más o menos, en el centro de la imagen: donde no llega la interfaz. */
    private static int pixels(Minecraft mc, int color) {
        int found = 0;
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            for (int y = image.getHeight() / 7; y < image.getHeight() * 3 / 5; y++) {
                for (int x = image.getWidth() / 5; x < image.getWidth() * 7 / 10; x++) {
                    int c = Pixels.get(image, x, y);
                    if (Math.abs((c >> 16 & 255) - (color >> 16 & 255)) < 45 && Math.abs((c >> 8 & 255) - (color >> 8 & 255)) < 30
                            && Math.abs((c & 255) - (color & 255)) < 30) found++;
                }
            }
        }
        return found;
    }

    /** Sale de un servidor y se queda en el título. */
    static void quit(Minecraft mc) {
        leaving = true;
        mc.level.disconnect();
        mc.disconnect();
        mc.setScreen(new TitleScreen());
        leaving = false;
    }

    static void finish(Minecraft mc) {
        Wire.problems().forEach(ClientCheck::error);
        MyHunterXH.LOGGER.info("RED en {}: {}", PART, Wire.summary());
        leaving = true; // lo que quede de este tick ya no cuenta
        if (ERRORS.isEmpty()) MyHunterXH.LOGGER.info("CLIENTE OK");
        else MyHunterXH.LOGGER.error("CLIENTE con {} fallos", ERRORS.size());
        STEPS.clear();
        if (mc.getSingleplayerServer() != null) ClosingWatch.start(mc.getSingleplayerServer(), "CLIENTE");
        mc.stop();
    }
}
