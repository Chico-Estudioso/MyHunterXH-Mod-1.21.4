package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.worldgen.MentorPiece;
import com.myhunterxh.worldgen.MentorStructure;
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

    private ModStructures() {}

    public static void register(IEventBus modBus) {
        STRUCTURE_TYPES.register(modBus);
        STRUCTURE_PIECES.register(modBus);
    }
}
