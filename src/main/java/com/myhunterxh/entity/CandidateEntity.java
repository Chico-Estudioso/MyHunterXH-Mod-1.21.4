package com.myhunterxh.entity;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * NPC "Candidato al Examen": combatiente sin Nen usado en la Fase 2 (Arena de
 * Resistencia). Ataca al jugador cuerpo a cuerpo. Sus estadisticas se escalan al
 * generarlo por oleadas.
 */
public class CandidateEntity extends AbstractNenNpc {

    private static final ResourceLocation TEXTURE =
            MyHunterXH.id("textures/entity/candidate.png");

    public CandidateEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractNenNpc.createBaseAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.33);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, false));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /**
     * Escala las estadisticas del Candidato segun el numero de oleada (1-based) de la
     * Arena de Resistencia: cada oleada sube vida, dano y velocidad para que el examen
     * sea progresivamente mas exigente.
     */
    public void applyWaveScaling(int wave) {
        // Valores en config (exam.arena.*): dificultad media, superable con hierro/diamante.
        double health = NenConfig.COMMON.examMobBaseHealth.get()
                + (wave - 1) * NenConfig.COMMON.examMobHealthPerWave.get();
        double attack = NenConfig.COMMON.examMobBaseAttack.get()
                + (wave - 1) * NenConfig.COMMON.examMobAttackPerWave.get();
        double speed = Math.min(0.33 + (wave - 1) * 0.02, 0.45);

        var maxHealth = getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(health);
            setHealth((float) health);
        }
        var atk = getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) atk.setBaseValue(attack);
        var spd = getAttribute(Attributes.MOVEMENT_SPEED);
        if (spd != null) spd.setBaseValue(speed);
    }

    @Override
    public ResourceLocation getTextureLocation() {
        return TEXTURE;
    }
}
