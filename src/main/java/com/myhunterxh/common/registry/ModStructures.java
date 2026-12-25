package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.worldgen.AssociationHqPiece;
import com.myhunterxh.worldgen.AssociationHqStructure;
import com.myhunterxh.worldgen.AuctionHousePiece;
import com.myhunterxh.worldgen.AuctionHouseStructure;
import com.myhunterxh.worldgen.ExamPostPiece;
import com.myhunterxh.worldgen.ExamPostStructure;
import com.myhunterxh.worldgen.HunterPostPiece;
import com.myhunterxh.worldgen.HunterPostStructure;
import com.myhunterxh.worldgen.MafiaLairPiece;
import com.myhunterxh.worldgen.MafiaLairStructure;
import com.myhunterxh.worldgen.MentorPiece;
import com.myhunterxh.worldgen.MentorStructure;
import com.myhunterxh.worldgen.MilitaryCampPiece;
import com.myhunterxh.worldgen.MilitaryCampStructure;
import com.myhunterxh.worldgen.PorporaCampPiece;
import com.myhunterxh.worldgen.PorporaCampStructure;
import com.myhunterxh.worldgen.PorporaMinePiece;
import com.myhunterxh.worldgen.PorporaMineStructure;
import com.myhunterxh.worldgen.NenDepositPiece;
import com.myhunterxh.worldgen.NenDepositStructure;
import com.myhunterxh.worldgen.ReinforcedMafiaPiece;
import com.myhunterxh.worldgen.ReinforcedMafiaStructure;
import com.myhunterxh.worldgen.TrainingGroundPiece;
import com.myhunterxh.worldgen.TrainingGroundStructure;
import com.myhunterxh.worldgen.continent.ContinentPiece;
import com.myhunterxh.worldgen.continent.ContinentStructure;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import com.myhunterxh.worldgen.island.IslandSiteStructure;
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

    public static final Supplier<StructureType<ExamPostStructure>> EXAM_POST =
            STRUCTURE_TYPES.register("exam_post", () -> {
                StructureType<ExamPostStructure> type = () -> ExamPostStructure.CODEC;
                return type;
            });

    public static final Supplier<StructurePieceType> EXAM_POST_PIECE =
            STRUCTURE_PIECES.register("exam_post", () -> (StructurePieceType.ContextlessType) ExamPostPiece::new);

    public static final Supplier<StructureType<MilitaryCampStructure>> MILITARY_CAMP =
            STRUCTURE_TYPES.register("military_camp", () -> {
                StructureType<MilitaryCampStructure> type = () -> MilitaryCampStructure.CODEC;
                return type;
            });

    public static final Supplier<StructurePieceType> MILITARY_CAMP_PIECE =
            STRUCTURE_PIECES.register("military_camp", () -> (StructurePieceType.ContextlessType) MilitaryCampPiece::new);

    // --- Estructuras de Pórpora (endgame) ---
    public static final Supplier<StructureType<PorporaCampStructure>> PORPORA_CAMP =
            STRUCTURE_TYPES.register("porpora_camp", () -> {
                StructureType<PorporaCampStructure> type = () -> PorporaCampStructure.CODEC;
                return type;
            });
    public static final Supplier<StructurePieceType> PORPORA_CAMP_PIECE =
            STRUCTURE_PIECES.register("porpora_camp", () -> (StructurePieceType.ContextlessType) PorporaCampPiece::new);

    public static final Supplier<StructureType<PorporaMineStructure>> PORPORA_MINE =
            STRUCTURE_TYPES.register("porpora_mine", () -> {
                StructureType<PorporaMineStructure> type = () -> PorporaMineStructure.CODEC;
                return type;
            });
    public static final Supplier<StructurePieceType> PORPORA_MINE_PIECE =
            STRUCTURE_PIECES.register("porpora_mine", () -> (StructurePieceType.ContextlessType) PorporaMinePiece::new);

    /** Santuario, poblaciones y campos de entrenamiento de la isla. */
    public static final Supplier<StructureType<IslandSiteStructure>> ISLAND_SITE =
            STRUCTURE_TYPES.register("island_site", () -> {
                StructureType<IslandSiteStructure> type = () -> IslandSiteStructure.CODEC;
                return type;
            });
    public static final Supplier<StructurePieceType> ISLAND_SITE_PIECE =
            STRUCTURE_PIECES.register("island_site", () -> (StructurePieceType.ContextlessType) IslandSitePiece::new);

    /** Lugares, maravillas y restos del Continente Oscuro. */
    public static final Supplier<StructureType<ContinentStructure>> CONTINENT =
            STRUCTURE_TYPES.register("continent", () -> {
                StructureType<ContinentStructure> type = () -> ContinentStructure.CODEC;
                return type;
            });
    public static final Supplier<StructurePieceType> CONTINENT_PIECE =
            STRUCTURE_PIECES.register("continent", () -> (StructurePieceType.ContextlessType) ContinentPiece::new);

    // --- Estructuras de Fase 8 ---
    public static final Supplier<StructureType<NenDepositStructure>> NEN_DEPOSIT =
            STRUCTURE_TYPES.register("nen_deposit", () -> {
                StructureType<NenDepositStructure> type = () -> NenDepositStructure.CODEC;
                return type;
            });

    public static final Supplier<StructurePieceType> NEN_DEPOSIT_PIECE =
            STRUCTURE_PIECES.register("nen_deposit", () -> (StructurePieceType.ContextlessType) NenDepositPiece::new);

    public static final Supplier<StructureType<AssociationHqStructure>> ASSOCIATION_HQ =
            STRUCTURE_TYPES.register("association_hq", () -> {
                StructureType<AssociationHqStructure> type = () -> AssociationHqStructure.CODEC;
                return type;
            });

    public static final Supplier<StructurePieceType> ASSOCIATION_HQ_PIECE =
            STRUCTURE_PIECES.register("association_hq", () -> (StructurePieceType.ContextlessType) AssociationHqPiece::new);

    public static final Supplier<StructureType<TrainingGroundStructure>> TRAINING_GROUND =
            STRUCTURE_TYPES.register("training_ground", () -> {
                StructureType<TrainingGroundStructure> type = () -> TrainingGroundStructure.CODEC;
                return type;
            });

    public static final Supplier<StructurePieceType> TRAINING_GROUND_PIECE =
            STRUCTURE_PIECES.register("training_ground", () -> (StructurePieceType.ContextlessType) TrainingGroundPiece::new);

    public static final Supplier<StructureType<ReinforcedMafiaStructure>> REINFORCED_MAFIA =
            STRUCTURE_TYPES.register("reinforced_mafia", () -> {
                StructureType<ReinforcedMafiaStructure> type = () -> ReinforcedMafiaStructure.CODEC;
                return type;
            });

    public static final Supplier<StructurePieceType> REINFORCED_MAFIA_PIECE =
            STRUCTURE_PIECES.register("reinforced_mafia", () -> (StructurePieceType.ContextlessType) ReinforcedMafiaPiece::new);

    public static final Supplier<StructureType<AuctionHouseStructure>> AUCTION_HOUSE =
            STRUCTURE_TYPES.register("auction_house", () -> {
                StructureType<AuctionHouseStructure> type = () -> AuctionHouseStructure.CODEC;
                return type;
            });

    public static final Supplier<StructurePieceType> AUCTION_HOUSE_PIECE =
            STRUCTURE_PIECES.register("auction_house", () -> (StructurePieceType.ContextlessType) AuctionHousePiece::new);

    private ModStructures() {}

    public static void register(IEventBus modBus) {
        STRUCTURE_TYPES.register(modBus);
        STRUCTURE_PIECES.register(modBus);
    }
}
