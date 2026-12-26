package com.myhunterxh.story;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.network.GpsTargetPacket;
import com.myhunterxh.worldgen.SitePiece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Lugares de la historia: encontrarlos con el GPS, saber si estás dentro y dónde cabe alguien. */
public final class StoryPlaces {

    /** Guaridas de la mafia (capítulo 3). */
    public static final TagKey<Structure> LAIR = tag("mafia_lair");
    /** Refugios reforzados: el taller (capítulo 7). */
    public static final TagKey<Structure> WORKSHOP = tag("workshop");
    /** Casas de subastas (capítulos 8 y 10). */
    public static final TagKey<Structure> AUCTION = tag("auction_house");

    /** Altura habitable desde el suelo de la sala: por encima ya es el tejado. */
    private static final int INDOOR_HEIGHT = 7;

    /** Último sitio encontrado por jugador y etiqueta, para no repetir la búsqueda en cada llamada. */
    private static final Map<UUID, Map<TagKey<Structure>, BlockPos>> FOUND = new HashMap<>();

    private StoryPlaces() {}

    private static TagKey<Structure> tag(String id) {
        return TagKey.create(Registries.STRUCTURE, MyHunterXH.id(id));
    }

    /** Marca en la brújula el lugar más cercano. False si no hay ninguno al alcance. */
    public static boolean guide(ServerPlayer p, TagKey<Structure> tag, String label) {
        ServerLevel level = p.serverLevel();
        Map<TagKey<Structure>, BlockPos> known = FOUND.computeIfAbsent(p.getUUID(), id -> new HashMap<>());
        BlockPos pos = known.get(tag);
        if (pos == null) {
            BlockPos corner = level.findNearestMapStructure(tag, p.blockPosition(),
                    NenConfig.COMMON.gpsSearchRadiusChunks.get(), false);
            if (corner == null) return false;
            pos = corner.offset(8, 0, 8); // la búsqueda da la esquina del chunk y se construye en el centro
            known.put(tag, pos);
        }
        PacketDistributor.sendToPlayer(p, new GpsTargetPacket(pos, false, label));
        p.sendSystemMessage(Component.literal("§b[GPS] §fRumbo a " + label + " (" + pos.getX() + ", " + pos.getZ()
                + "). Sigue la brújula."));
        return true;
    }

    public static void stopGuiding(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new GpsTargetPacket(BlockPos.ZERO, true, ""));
    }

    static void forget(ServerPlayer p) {
        FOUND.remove(p.getUUID());
    }

    static void forgetAll() {
        FOUND.clear();
    }

    /** Caja del lugar si el jugador está dentro (ni en el tejado ni en el muro), o null. */
    public static BoundingBox insideOf(ServerPlayer p, TagKey<Structure> tag) {
        BlockPos pos = p.blockPosition();
        StructureStart start = p.serverLevel().structureManager().getStructureWithPieceAt(pos, tag);
        // La caja de la pieza, no la de la estructura: esa va hinchada para adaptar el terreno.
        BoundingBox box = start.getPieces().stream().map(StoryPlaces::room)
                .filter(b -> b != null && b.isInside(pos)).findFirst().orElse(null);
        if (box == null) return null;
        boolean indoors = pos.getX() > box.minX() && pos.getX() < box.maxX()
                && pos.getZ() > box.minZ() && pos.getZ() < box.maxZ()
                && pos.getY() <= box.minY() + INDOOR_HEIGHT;
        return indoors ? box : null;
    }

    /** La sala de un edificio. En los de antes de rehacerlos, todo el edificio. */
    private static BoundingBox room(StructurePiece piece) {
        return piece instanceof SitePiece site ? site.hall() : piece.getBoundingBox();
    }

    /** Centro de una sala, a la altura del suelo que pisa el jugador. */
    public static BlockPos centerOf(BoundingBox box, ServerPlayer p) {
        return new BlockPos((box.minX() + box.maxX()) / 2, p.getBlockY(), (box.minZ() + box.maxZ()) / 2);
    }

    /** Sitio donde quepa, cerca del pedido: ni dentro de una pared ni en el aire. Si no hay, {@code fallback}. */
    public static BlockPos freeSpot(ServerLevel level, EntityType<?> type, BlockPos wanted, BlockPos fallback) {
        for (int ring = 0; ring <= 2; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3, 4, -4}) {
                        BlockPos p = wanted.offset(dx, dy, dz);
                        if (!level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()
                                && level.noCollision(type.getSpawnAABB(p.getX() + 0.5, p.getY(), p.getZ() + 0.5))) {
                            return p;
                        }
                    }
                }
            }
        }
        return fallback;
    }

    /** Punto a {@code distance} bloques de {@code center}, en grados. */
    public static BlockPos around(BlockPos center, double degrees, double distance) {
        double a = Math.toRadians(degrees);
        return center.offset((int) Math.round(Math.cos(a) * distance), 0, (int) Math.round(Math.sin(a) * distance));
    }
}
