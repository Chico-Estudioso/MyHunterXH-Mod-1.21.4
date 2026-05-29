package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModStructures;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Estructura procedural de mentor: genera un edificio por codigo (sin .nbt) segun un
 * "estilo" y spawnea al mentor indicado en su interior. Los parametros (mentor, estilo)
 * vienen del JSON de worldgen que define cada estructura concreta.
 */
public class MentorStructure extends Structure {

    public enum Style implements StringRepresentable {
        DOJO("dojo"), ARENA("arena"), LIGHTHOUSE("lighthouse"),
        MOUNTAIN("mountain"), THRONE("throne"), TOWER("tower");

        private final String name;
        Style(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    public static final MapCodec<MentorStructure> CODEC = RecordCodecBuilder.mapCodec(inst ->
            inst.group(
                    settingsCodec(inst),
                    com.mojang.serialization.Codec.STRING.fieldOf("mentor").forGetter(s -> s.mentorId),
                    StringRepresentable.fromEnum(Style::values).fieldOf("style").forGetter(s -> s.style)
            ).apply(inst, MentorStructure::new));

    private final String mentorId;
    private final Style style;

    public MentorStructure(StructureSettings settings, String mentorId, Style style) {
        super(settings);
        this.mentorId = mentorId;
        this.style = style;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos cp = context.chunkPos();
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();
        int y = context.chunkGenerator().getFirstFreeHeight(x, z,
                Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        BlockPos pos = new BlockPos(x, y, z);
        return Optional.of(new GenerationStub(pos,
                builder -> builder.addPiece(new MentorPiece(pos, mentorId, style))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.MENTOR.get();
    }
}
