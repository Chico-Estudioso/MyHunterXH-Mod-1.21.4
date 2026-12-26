package com.myhunterxh.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

import java.util.List;

/**
 * Un edificio de antes de rehacerlos (0.7.1 o anterior) que ya estaba en la partida. Se queda como está: solo se recuerda dónde, para que
 * el GPS y la historia lo sigan encontrando.
 */
public class OldPiece extends StructurePiece {

    /** Con qué nombre se guardaban sus piezas. */
    public static final List<String> IDS = List.of("mentor", "mafia_lair", "hunter_post", "exam_post", "military_camp", "porpora_camp",
            "porpora_mine", "nen_deposit", "association_hq", "training_ground", "reinforced_mafia", "auction_house");

    public OldPiece(StructurePieceType type, CompoundTag tag) {
        super(type, tag);
    }

    /** El tipo de una de ellas: al guardar tiene que salir con el mismo nombre. */
    public static StructurePieceType type() {
        StructurePieceType[] self = new StructurePieceType[1];
        self[0] = (StructurePieceType.ContextlessType) tag -> new OldPiece(self[0], tag);
        return self[0];
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {}

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos origin) {}
}
