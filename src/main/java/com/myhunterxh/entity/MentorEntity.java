package com.myhunterxh.entity;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.NenType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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

    /** Cara prestada: la de un luchador del Coliseo. Vacío = la suya. */
    private static final EntityDataAccessor<String> GUISE =
            SynchedEntityData.defineId(MentorEntity.class, EntityDataSerializers.STRING);

    public MentorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractNenNpc.createBaseAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 6.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(GUISE, "");
    }

    private String mentorName() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();
    }

    /** Lo convierte en otra persona: con otra cara y otro nombre. */
    public void disguise(String texture, Component name) {
        entityData.set(GUISE, texture);
        setCustomName(name);
    }

    private ModEntities.MentorDef def() {
        return ModEntities.mentorDef(mentorName());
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
        String guise = entityData.get(GUISE);
        return guise.isEmpty() ? def().texture() : MyHunterXH.id("textures/entity/" + guise + ".png");
    }

    @Override
    protected ModEntities.CombatProfile getCombatProfile() {
        return ModEntities.combatProfile(mentorName());
    }
}
