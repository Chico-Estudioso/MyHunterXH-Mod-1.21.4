package com.myhunterxh.story;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Cinemática de introducción (Fase 10.1): si el jugador elige "Seguir la historia" tras la
 * creación de personaje, se construye una sala sellada a su alrededor con Gon y Netero
 * (estáticos) y se reproduce una secuencia de diálogos con pausas. Al terminar, la sala se
 * restaura (no atrapa al jugador) y Gon indica la dirección hacia el Puesto del Examinador.
 *
 * <p>Todo es servidor y transitorio (mapa en memoria por jugador). La rotura de bloques dentro
 * de la sala se cancela en {@link StoryEvents}.</p>
 */
public final class IntroSequence {

    private IntroSequence() {}

    private static final int START_DELAY = 40;   // ~2s antes de la 1ª línea
    private static final int LINE_DELAY = 60;    // ~3s entre líneas
    private static final int HALF = 4;           // semianchura de la sala (interior 7x7)
    private static final int CEIL = 5;           // altura del techo sobre el suelo del jugador

    /** Tag de estructura para localizar el Puesto del Examinador al terminar la intro. */
    public static final TagKey<Structure> EXAM_POST_TAG =
            TagKey.create(Registries.STRUCTURE, MyHunterXH.id("exam_post"));

    private static final Map<UUID, Session> ACTIVE = new HashMap<>();

    private static final class Session {
        ServerLevel level;
        BlockPos origin;
        final Map<BlockPos, BlockState> saved = new HashMap<>();
        UUID gon, netero;
        Component[] lines;
        int index = -1;
        int timer = START_DELAY;
    }

    public static boolean isActive(UUID id) {
        return ACTIVE.containsKey(id);
    }

    // ── Inicio ───────────────────────────────────────────────────────────────

    public static void begin(ServerPlayer player) {
        if (ACTIVE.containsKey(player.getUUID())) return;
        if (!(player.level() instanceof ServerLevel level)) return;

        Session s = new Session();
        s.level = level;
        s.origin = player.blockPosition();
        buildRoom(s);
        spawnActors(s, player);
        buildDialogue(s, player);
        ACTIVE.put(player.getUUID(), s);

        player.sendSystemMessage(Component.literal("§8« Una sala silenciosa se materializa a tu alrededor. »"));
    }

    private static void buildRoom(Session s) {
        BlockPos o = s.origin;
        ServerLevel lvl = s.level;
        BlockState wall = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState light = Blocks.SEA_LANTERN.defaultBlockState();

        for (int x = -HALF; x <= HALF; x++) {
            for (int y = -1; y <= CEIL; y++) {
                for (int z = -HALF; z <= HALF; z++) {
                    BlockPos p = o.offset(x, y, z).immutable();
                    boolean shell = (x == -HALF || x == HALF || z == -HALF || z == HALF || y == -1 || y == CEIL);
                    s.saved.put(p, lvl.getBlockState(p));
                    lvl.setBlock(p, shell ? (y == -1 ? floor : wall) : Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        // Iluminación del techo (ya guardado el estado original arriba).
        lvl.setBlock(o.offset(0, CEIL, 0), light, 2);
        lvl.setBlock(o.offset(HALF - 1, CEIL, HALF - 1), light, 2);
        lvl.setBlock(o.offset(-(HALF - 1), CEIL, -(HALF - 1)), light, 2);
    }

    private static void spawnActors(Session s, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(0, 0, 1);
        flat = flat.normalize();
        Vec3 perp = new Vec3(-flat.z, 0, flat.x);
        Vec3 base = Vec3.atBottomCenterOf(s.origin).add(flat.scale(2.5));

        s.gon = spawnActor(s.level, ModEntities.GON.get().spawn(s.level,
                BlockPos.containing(base.add(perp.scale(-1.0))), EntitySpawnReason.EVENT),
                base.add(perp.scale(-1.0)), player, "§aGon");
        s.netero = spawnActor(s.level, ModEntities.NETERO.get().spawn(s.level,
                BlockPos.containing(base.add(perp.scale(1.0))), EntitySpawnReason.EVENT),
                base.add(perp.scale(1.0)), player, "§6Isaac Netero");
    }

    private static UUID spawnActor(ServerLevel level, Mob actor, Vec3 pos, ServerPlayer player, String name) {
        if (actor == null) return null;
        actor.setPos(pos.x, pos.y, pos.z);
        actor.setNoAi(true);
        actor.setPersistenceRequired();
        actor.setInvulnerable(true);
        actor.setSilent(true);
        actor.setNoGravity(true);
        actor.setCustomName(Component.literal(name));
        actor.setCustomNameVisible(true);
        float yaw = (float) (Mth.atan2(player.getZ() - pos.z, player.getX() - pos.x) * (180.0 / Math.PI)) - 90.0F;
        actor.setYRot(yaw);
        actor.setYHeadRot(yaw);
        return actor.getUUID();
    }

    private static void buildDialogue(Session s, ServerPlayer player) {
        String name = player.getGameProfile().getName();
        s.lines = new Component[] {
                Component.literal("§a[Gon] §fNetero-san, este es el que te mencioné. Siento en él un potencial diferente."),
                Component.literal("§6[Netero] §fMmm... interesante. ¿Y si su destino lo lleva por un camino oscuro? ¿Y si decide unirse a la Brigada Fantasma o convertirse en alguien temido?"),
                Component.literal("§a[Gon] §fSea cual sea el camino que elija... sé que su juicio lo guiará. Siempre lo hace."),
                Component.literal("§6[Netero] §fBien. Entonces que demuestre de lo que es capaz. El Examen Hunter no espera a nadie. §e" + name + "§f, búscate un examinador.")
        };
    }

    // ── Tick (desde StoryEvents) ─────────────────────────────────────────────

    public static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;
        Iterator<Map.Entry<UUID, Session>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Session> e = it.next();
            Session s = e.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            if (player == null) { // desconexión: limpia el mundo y descarta la sesión.
                cleanup(s);
                it.remove();
                continue;
            }
            if (--s.timer > 0) continue;
            s.index++;
            if (s.index < s.lines.length) {
                player.sendSystemMessage(s.lines[s.index]);
                player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.0F);
                s.timer = LINE_DELAY;
            } else {
                finish(player, s);
                it.remove();
            }
        }
    }

    private static void finish(ServerPlayer player, Session s) {
        cleanup(s);
        INenCapability cap = NenCapabilityProvider.get(player);
        if (cap.getStoryStage() < 1) cap.setStoryStage(1);
        NenCapabilityProvider.sync(player);

        BlockPos target = examPostPos(s.level, s.origin);
        String dir = target == null ? null : direction(s.origin, target);
        if (dir != null) {
            player.sendSystemMessage(Component.literal(
                    "§6Gon te ha indicado la dirección. El Examen Hunter te espera al §e" + dir
                            + "§6. Sigue la brújula."));
            // Activa la brújula del GPS hacia el Puesto del Examinador.
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                    new com.myhunterxh.network.GpsTargetPacket(target, false, "Examinador"));
        } else {
            player.sendSystemMessage(Component.literal(
                    "§6Gon te ha indicado que busques a un Examinador. Explora para hallar su puesto."));
        }
    }

    private static String direction(BlockPos from, BlockPos target) {
        int dx = target.getX() - from.getX();
        int dz = target.getZ() - from.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0 ? "Este" : "Oeste";
        return dz >= 0 ? "Sur" : "Norte";
    }

    private static BlockPos examPostPos(ServerLevel level, BlockPos from) {
        try {
            return level.findNearestMapStructure(EXAM_POST_TAG, from, 100, false);
        } catch (Exception e) {
            return null;
        }
    }

    /** Restaura los bloques originales de la sala y descarta a los actores. */
    private static void cleanup(Session s) {
        for (Map.Entry<BlockPos, BlockState> entry : s.saved.entrySet()) {
            s.level.setBlock(entry.getKey(), entry.getValue(), 2);
        }
        discard(s.level, s.gon);
        discard(s.level, s.netero);
    }

    private static void discard(ServerLevel level, UUID id) {
        if (id == null) return;
        Entity e = level.getEntity(id);
        if (e != null) e.discard();
    }
}
