package com.myhunterxh.entity;

import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.NenType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Entidad mentor generica y data-driven: su rango, tipo, textura y tecnicas las define
 * un {@link ModEntities.MentorDef} asociado a su EntityType. Asi, anadir un mentor nuevo
 * es solo registrar su EntityType + def (sin clase nueva por mentor).
 */
public class MentorEntity extends NenMentor {

    public MentorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractNenNpc.createBaseAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    private ModEntities.MentorDef def() {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(getType());
        return ModEntities.mentorDef(key.getPath());
    }

    @Override
    public MentorRank getMentorRank() {
        return def().rank();
    }

    @Override
    public NenType getMentorType() {
        return def().type();
    }

    @Override
    public List<String> getTaughtTechniqueIds() {
        return def().techniqueIds();
    }

    @Override
    public ResourceLocation getTextureLocation() {
        return def().texture();
    }

    @Override
    public com.myhunterxh.nen.HunterRank getMinInteractRank() {
        return def().minInteractRank();
    }
}
