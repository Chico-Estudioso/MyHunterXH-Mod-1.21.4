package com.myhunterxh.boss;

import com.myhunterxh.boss.fight.ArenaGuard;
import com.myhunterxh.boss.fight.ArenaPlan;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.boss.fight.BossKit;
import com.myhunterxh.card.CardDef;
import com.myhunterxh.card.CardEvents;
import com.myhunterxh.card.CardRarity;
import com.myhunterxh.card.Cards;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.GreedIsland;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.island.IslandAccess;
import com.myhunterxh.island.IslandStory;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Los combates de jefe en marcha: entrar, ganar, perder y salir. En {@code NORMAL} se pelea en Greed Island y cuenta para la
 * historia; en {@code EMPOWERED}, en una arena de Pórpora, a máximo poder y todas las veces que se quiera. Cómo pelea el
 * jefe lo decide su {@link BossBrain}. Perder no mata: se vuelve a donde se estaba.
 */
public final class BossArena {

    private BossArena() {}

    /** Marca de un jefe en su combate. */
    static final String BOSS = "myhunterxh_boss";

    private static final Map<UUID, BossFight> ACTIVE = new HashMap<>();
    /** Entre un combate y el siguiente de una serie: siguen en la arena. */
    private static final Set<UUID> BETWEEN = new HashSet<>();

    public static boolean isInFight(UUID playerId) {
        return ACTIVE.containsKey(playerId) || BETWEEN.contains(playerId);
    }

    /** Las condiciones del combate en el que está, o {@code null} si es uno de los de siempre. */
    static BossTerms termsOf(ServerPlayer player) {
        BossFight fight = ACTIVE.get(player.getUUID());
        return fight == null ? null : fight.terms;
    }

    /** El cerebro del jefe contra el que pelea, o {@code null}. */
    public static BossBrain brainOf(UUID playerId) {
        BossFight fight = ACTIVE.get(playerId);
        return fight == null ? null : fight.brain;
    }

    /** El cerebro de un jefe concreto, o de quien creó esta copia o marioneta. */
    static BossBrain brainOf(Entity entity) {
        for (BossFight fight : ACTIVE.values()) {
            if (fight.boss == entity || fight.brain.spawned().contains(entity)) return fight.brain;
        }
        return null;
    }

    /** Inicia el combate contra {@code def} en el modo dado. Devuelve false si no se pudo. */
    public static boolean start(ServerPlayer player, BossDef def, BossMode mode) { return start(player, def, mode, null); }

    /** Lo mismo, con las condiciones de quien lo encarga. */
    public static boolean start(ServerPlayer player, BossDef def, BossMode mode, BossTerms terms) {
        if (ACTIVE.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.translatable("boss.myhunterxh.already"), true);
            return false;
        }
        ServerLevel dim = player.server.getLevel(arenaDim(mode));
        if (dim == null) {
            player.displayClientMessage(Component.translatable("boss.myhunterxh.no_dim"), true);
            return false;
        }
        ArenaPlan arena = ArenaPlan.build(dim, mode == BossMode.EMPOWERED ? Porpora.nextArena() : GreedIsland.nextArena(),
                def.id(), mode);
        // En una serie se vuelve a donde se empezó, no a la arena anterior.
        if (terms == null || !BETWEEN.remove(player.getUUID())) BossReturn.save(player);
        Vec3 in = arena.playerSpawn(), at = arena.bossSpawn();
        player.teleportTo(dim, in.x, in.y, in.z, Set.<Relative>of(), 180.0F, 0.0F, true);

        MentorEntity boss = def.type().get().spawn(dim, BlockPos.containing(at), EntitySpawnReason.EVENT);
        if (boss == null) {
            BossReturn.restore(player);
            return false;
        }
        boss.getPersistentData().putBoolean(BOSS, true);
        BossKit kit = BossKit.of(def.id());
        // Quien ya ha renacido los ha vencido antes, y algo de eso se les queda.
        double memory = terms != null ? 1 : com.myhunterxh.island.IslandFoes.memory(player);
        boss.startBossFight(player, def.hpMult(mode) * (terms == null ? memory : terms.health()),
                def.atk(mode) * (terms == null ? memory : terms.attack()), kit.speed(), kit.scale());
        BossBrain brain = new BossBrain(def.id(), boss, player, kit, mode, arena);
        if (terms != null) brain.hurry(terms.tempo());

        BossEvent.BossBarColor color = mode == BossMode.EMPOWERED
                ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED;
        ServerBossEvent bar = new ServerBossEvent(boss.getDisplayName(), color, BossEvent.BossBarOverlay.NOTCHED_10);
        bar.addPlayer(player);
        ACTIVE.put(player.getUUID(), new BossFight(player.getUUID(), def, mode, boss, brain, bar, terms));

        player.resetFallDistance();
        // Lo demás ya lo dicen su frase y la barra; así el chat no tapa las posturas.
        if (mode == BossMode.EMPOWERED && terms == null) {
            player.displayClientMessage(Component.translatable("boss.myhunterxh.start_emp", boss.getDisplayName()), false);
        }
        if (memory > 1) player.sendSystemMessage(Component.translatable("boss.myhunterxh.remember", boss.getDisplayName(), Component.translatable("boss.myhunterxh.remember." + def.id())));
        dim.playSound(null, player.blockPosition(),
                ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.HOSTILE, 0.8F, 0.7F);
        return true;
    }

    /** Ha entrado gastando esta carta: si no gana, la recupera. */
    public static void paidWith(ServerPlayer player, String cardId) {
        BossReturn.setCard(player, cardId);
    }

    /** Cartas del Libro que aún puede usar en su combate. */
    public static int cardsLeft(ServerPlayer player) {
        BossFight fight = ACTIVE.get(player.getUUID());
        if (fight == null) return BETWEEN.contains(player.getUUID()) ? 0 : Integer.MAX_VALUE;
        int most = NenConfig.COMMON.cardBossLimit.get();
        return (fight.terms == null ? most : fight.terms.cards(most)) - fight.cardsUsed;
    }

    public static void cardUsed(ServerPlayer player) {
        BossFight fight = ACTIVE.get(player.getUUID());
        if (fight != null) fight.cardsUsed++;
    }

    /** Avanza todos los combates activos. Llamado cada tick de servidor. */
    public static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;
        for (BossFight fight : List.copyOf(ACTIVE.values())) {
            ServerPlayer player = server.getPlayerList().getPlayer(fight.playerId);
            if (player == null) {
                close(fight);               // desconectado: al volver a entrar, BossReturn lo devuelve.
            } else if (fight.leaving >= 0) {
                if (--fight.leaving < 0) {
                    close(fight);
                    if (fight.terms == null) {
                        BossReturn.restore(player);
                    } else {
                        BETWEEN.add(player.getUUID());
                        fight.terms.won(player, fight.ticks, fight.cardsUsed);
                    }
                }
            } else if (fight.fallen || player.level().dimension() != arenaDim(fight.mode)) {
                lose(player, fight);
            } else if (!fight.boss.isAlive()) {
                win(player, fight);
            } else if (awake(fight)) {
                fight.ticks++;
                fight.brain.tick(player);
                if (fight.terms != null) fight.terms.tick(player);
                fight.bar.setProgress(Mth.clamp(fight.boss.getHealth() / fight.boss.getMaxHealth(), 0F, 1F));
                fight.bar.setName(fight.brain.title());
                if (fight.boss.getTarget() != player) fight.boss.setTarget(player);
            }
        }
    }

    /**
     * Si el combate puede avanzar. Recién llegado a una arena, el terreno de alrededor aún se está generando y Minecraft
     * no mueve al jefe: si sus ataques empezaran ya, pegaría sin que los golpes que recibe le contaran.
     */
    private static boolean awake(BossFight fight) {
        if (!fight.running) fight.running = fight.brain.arena.isAwake(fight.brain.level);
        return fight.running;
    }

    /** Si el combate de este jugador ya está en marcha. */
    public static boolean isRunning(UUID player) {
        BossFight fight = ACTIVE.get(player);
        return fight != null && fight.running;
    }

    private static ResourceKey<Level> arenaDim(BossMode mode) {
        return mode == BossMode.EMPOWERED ? Porpora.DIM : GreedIsland.DIM;
    }

    /** El jefe empieza ya tocado: con esa parte de su vida. */
    public static void wound(ServerPlayer player, float part) {
        BossFight fight = ACTIVE.get(player.getUUID());
        if (fight != null) fight.boss.setHealth(fight.boss.getMaxHealth() * part);
    }

    /** Se acabó la serie: a donde estaba antes de empezarla. */
    public static void goBack(ServerPlayer player) {
        if (BETWEEN.remove(player.getUUID())) BossReturn.restore(player);
    }

    /** El jefe ha caído: su frase y un rato para respirar antes de salir. */
    private static void bow(ServerPlayer player, BossFight fight) {
        BossReturn.setCard(player, "");
        fight.brain.say("defeat");
        fight.brain.close();
        fight.bar.setProgress(0.0F);
        fight.leaving = BossFight.LEAVE;
        player.level().playSound(null, player.blockPosition(),
                ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    private static void win(ServerPlayer player, BossFight fight) {
        if (fight.terms != null) {
            bow(player, fight);
            return;
        }
        INenCapability cap = NenCapabilityProvider.get(player);
        BossMode mode = fight.mode;

        boolean milestone = false;
        if (mode == BossMode.NORMAL) {
            boolean allBefore = Bosses.allDefeated(cap);
            cap.markBossDefeated(fight.def.id());
            milestone = Bosses.allDefeated(cap) && !allBefore;
        }
        int xp = CardEvents.lesson(player, fight.def.xp(mode));
        cap.addHunterXP(xp);
        cap.addJenny(fight.def.jenny(mode));
        giveItem(player, new ItemStack(ModItems.NEN_ESSENCE.get()));
        MutableComponent cards = giveCards(player, cap, mode);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(player);

        bow(player, fight);
        player.displayClientMessage(Component.translatable("boss.myhunterxh.win",
                fight.boss.getDisplayName(), fight.def.jenny(mode), xp), false);

        if (cards != null) player.displayClientMessage(Component.translatable("boss.myhunterxh.cards", cards), false);

        // A máximo poder (Pórpora) el jefe entrega su reliquia única, una vez por jefe.
        if (mode == BossMode.EMPOWERED) {
            var relicHolder = ModItems.RELICS.get(fight.def.id());
            if (relicHolder != null) {
                ItemStack relic = new ItemStack(relicHolder.get());
                if (!player.getInventory().contains(relic)) {
                    giveItem(player, relic);
                    player.displayClientMessage(Component.translatable("relic.myhunterxh.dropped",
                            fight.boss.getDisplayName()), false);
                }
            }
        }
        if (milestone) {
            // Hito: derrotar al último jefe nerfeado desbloquea y entrega la Llave de la Pórpora.
            player.displayClientMessage(Component.translatable("boss.myhunterxh.all_done"), false);
            player.displayClientMessage(Component.translatable("porpora.myhunterxh.welcome"), false);
            IslandStory.afterMeruem(player);
        }
        if (mode == BossMode.NORMAL) {
            // Cada jefe abre una zona de la isla, y con el primero se tiene ya la llave.
            for (IslandZone zone : IslandZone.sectors()) {
                if (fight.def.id().equals(zone.boss)) {
                    player.displayClientMessage(Component.translatable("island.myhunterxh.zone_opened",
                            Component.translatable(zone.key())), false);
                }
            }
            com.myhunterxh.mentor.Bonds.bossBeaten(player, cap, fight.def.id());
            if (IslandAccess.giveKey(player)) {
                player.displayClientMessage(Component.translatable("porpora.myhunterxh.unlocked"), false);
            }
        }
    }

    /** Mete en el Libro las cartas que da el jefe. Las de máximo poder son mejores. Devuelve sus nombres, o null si no da. */
    private static MutableComponent giveCards(ServerPlayer player, INenCapability cap, BossMode mode) {
        MutableComponent names = null;
        for (int i = 0; i < NenConfig.COMMON.cardBossReward.get(); i++) {
            CardDef card = Cards.random(player.getRandom(), mode == BossMode.EMPOWERED ? CardRarity.C : CardRarity.E);
            cap.addCard(card.id(), 1);
            Component name = Cards.name(card);
            names = names == null ? Component.empty().append(name) : names.append(", ").append(name);
        }
        return names;
    }

    /**
     * El jugador ha caído, o se ha ido de la arena. Perder no mata ni cuesta la carta: se le cura, vuelve a donde estaba y se
     * lleva un consejo contra ese jefe.
     */
    private static void lose(ServerPlayer player, BossFight fight) {
        close(fight);
        player.setHealth(player.getMaxHealth());
        player.removeAllEffects();
        player.clearFire();
        player.displayClientMessage(Component.translatable("boss.myhunterxh.lose", fight.boss.getDisplayName()), false);
        String tip = "boss.myhunterxh.tip." + fight.def.id() + "." + (1 + player.getRandom().nextInt(TIPS));
        player.displayClientMessage(Component.translatable("boss.myhunterxh.tip", Component.translatable(tip)), false);
        boolean left = player.level().dimension() != arenaDim(fight.mode);
        if (left) BossReturn.giveBackCard(player);
        else BossReturn.restore(player);
        if (fight.terms != null) fight.terms.lost(player);
    }

    /** Da el combate por perdido en el siguiente tick. */
    public static void forfeit(ServerPlayer player) {
        BossFight fight = ACTIVE.get(player.getUUID());
        if (fight != null && fight.leaving < 0) fight.fallen = true;
    }

    /** Consejos por jefe. */
    public static final int TIPS = 2;

    /** Un golpe mortal: la vida con la que se queda, o 0 si no está en un combate. Si cae, termina en el siguiente tick. */
    static float saves(ServerPlayer player) {
        BossFight fight = ACTIVE.get(player.getUUID());
        if (fight == null) return BETWEEN.contains(player.getUUID()) ? 1 : 0;
        float left = fight.leaving < 0 && fight.terms != null ? fight.terms.rescue(player) : 0;
        fight.fallen = left <= 0 && fight.leaving < 0;
        return Math.max(1, left);
    }

    /** Se ha desconectado: al volver a entrar, {@link BossReturn} lo devuelve. */
    static void forget(ServerPlayer player) { BETWEEN.remove(player.getUUID()); }

    private static void close(BossFight fight) {
        fight.brain.close();
        if (fight.boss.isAlive()) fight.boss.discard();
        fight.bar.removeAllPlayers();
        ACTIVE.remove(fight.playerId);
    }

    /** Al cerrar el servidor: que ningún jefe se guarde con el mundo. */
    static void closeAll() {
        for (BossFight fight : List.copyOf(ACTIVE.values())) close(fight);
        BETWEEN.clear();
        ArenaGuard.clear();
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
