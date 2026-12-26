package com.myhunterxh.common.registry;

import com.mojang.serialization.MapCodec;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.worldgen.OldPiece;
import com.myhunterxh.worldgen.SitePiece;
import com.myhunterxh.worldgen.SiteStructure;
import com.myhunterxh.worldgen.continent.ContinentPiece;
import com.myhunterxh.worldgen.continent.ContinentStructure;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import com.myhunterxh.worldgen.island.IslandSiteStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** Clases de estructura y sus piezas. Las estructuras concretas son archivos de {@code data/myhunterxh/worldgen/structure}. */
public final class ModStructures {

    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MyHunterXH.MOD_ID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, MyHunterXH.MOD_ID);

    /** Los edificios del mundo: de la Asociación, del hampa, de los instructores, los yacimientos y lo salvaje de Pórpora. */
    public static final Supplier<StructureType<SiteStructure>> SITE = type("site", SiteStructure.CODEC);
    public static final Supplier<StructurePieceType> SITE_PIECE = piece("site", SitePiece::new);

    /** Santuario, poblaciones y campos de entrenamiento de la isla. */
    public static final Supplier<StructureType<IslandSiteStructure>> ISLAND_SITE = type("island_site", IslandSiteStructure.CODEC);
    public static final Supplier<StructurePieceType> ISLAND_SITE_PIECE = piece("island_site", IslandSitePiece::new);

    /** Lugares, maravillas y restos del Continente Oscuro. */
    public static final Supplier<StructureType<ContinentStructure>> CONTINENT = type("continent", ContinentStructure.CODEC);
    public static final Supplier<StructurePieceType> CONTINENT_PIECE = piece("continent", ContinentPiece::new);

    static {
        for (String id : OldPiece.IDS) STRUCTURE_PIECES.register(id, OldPiece::type);
    }

    private ModStructures() {}

    private static <S extends Structure> Supplier<StructureType<S>> type(String id, MapCodec<S> codec) {
        StructureType<S> type = () -> codec;
        return STRUCTURE_TYPES.register(id, () -> type);
    }

    private static Supplier<StructurePieceType> piece(String id, StructurePieceType.ContextlessType loader) {
        return STRUCTURE_PIECES.register(id, () -> loader);
    }

    public static void register(IEventBus modBus) {
        STRUCTURE_TYPES.register(modBus);
        STRUCTURE_PIECES.register(modBus);
    }
}
