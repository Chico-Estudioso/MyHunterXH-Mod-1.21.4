package com.myhunterxh.entity;

import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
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
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 6.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
    }

    private String mentorName() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();
    }

    /** Mentores hostiles (Uvogin) atacan a jugadores por debajo de cierto rango. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || isSparring() || isBoss() || this.tickCount % 20 != 0) return;
        HunterRank threshold = ModEntities.mentorHostileBelow(mentorName());
        if (threshold == null) return;
        Player near = level().getNearestPlayer(this, 16.0);
        if (near instanceof ServerPlayer sp) {
            boolean weak = NenCapabilityProvider.get(sp).getHunterRank().ordinal() < threshold.ordinal();
            if (weak) {
                setTarget(sp);
            } else if (getTarget() == sp) {
                setTarget(null);
            }
        }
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

    @Override
    public boolean requiresAccessCard() {
        return ModEntities.mentorRequiresCard(mentorName());
    }

    @Override
    protected ModEntities.CombatProfile getCombatProfile() {
        return ModEntities.combatProfile(mentorName());
    }
}
