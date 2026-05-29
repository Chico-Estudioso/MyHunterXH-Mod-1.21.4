package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.worldgen.HunterPostPiece;
import com.myhunterxh.worldgen.HunterPostStructure;
import com.myhunterxh.worldgen.MafiaLairPiece;
import com.myhunterxh.worldgen.MafiaLairStructure;
import com.myhunterxh.worldgen.MentorPiece;
import com.myhunterxh.worldgen.MentorStructure;
import com.myhunterxh.worldgen.MilitaryCampPiece;
import com.myhunterxh.worldgen.MilitaryCampStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Registro del tipo de estructura procedural de mentores y de su pieza. Las instancias
 * de estructura concretas (Dojo, Arena, etc.) son data (JSON worldgen) que referencian
 * este {@code StructureType} con distintos parametros (mentor + estilo).
 */
public final class ModStructures {

    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MyHunterXH.MOD_ID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, MyHunterXH.MOD_ID);

    public static final Supplier<StructureType<MentorStructure>> MENTOR =
            STRUCTURE_TYPES.register("mentor", () -> {
                StructureType<MentorStructure> type = () -> MentorStructure.CODEC;
                return type;
            });

    public static final Supplier<StructurePieceType> MENTOR_PIECE =
            STRUCTURE_PIECES.register("mentor", () -> (StructurePieceType.ContextlessType) MentorPiece::new);

    public static final Supplier<StructureType<MafiaLairStructure>> MAFIA_LAIR =
            STRUCTURE_TYPES.register("mafia_lair", () -> {
                StructureType<MafiaLairStructure> type = () -> MafiaLairStructure.CODEC;
                return type;
            });

    public static final Supplier<StructurePieceType> MAFIA_LAIR_PIECE =
            STRUCTURE_PIECES.register("mafia_lair", () -> (StructurePieceType.ContextlessType) MafiaLairPiece::new);

    public static final Supplier<StructureType<HunterPostStructure>> HUNTER_POST =
            STRUCTURE_TYPES.register("hunter_post", () -> {
                StructureType<HunterPostStructure> type = () -> HunterPostStructure.CODEC;
                return type;
            });

    public static final Supplier<StructurePieceType> HUNTER_POST_PIECE =
            STRUCTURE_PIECES.register("hunter_post", () -> (StructurePieceType.ContextlessType) HunterPostPiece::new);

    public static final Supplier<StructureType<MilitaryCampStructure>> MILITARY_CAMP =
            STRUCTURE_TYPES.register("military_camp", () -> {
                StructureType<MilitaryCampStructure> type = () -> MilitaryCampStructure.CODEC;
                return type;
            });

    public static final Supplier<StructurePieceType> MILITARY_CAMP_PIECE =
            STRUCTURE_PIECES.register("military_camp", () -> (StructurePieceType.ContextlessType) MilitaryCampPiece::new);

    private ModStructures() {}

    public static void register(IEventBus modBus) {
        STRUCTURE_TYPES.register(modBus);
        STRUCTURE_PIECES.register(modBus);
    }
}
