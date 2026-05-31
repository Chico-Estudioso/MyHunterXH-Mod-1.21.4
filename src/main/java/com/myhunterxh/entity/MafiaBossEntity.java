package com.myhunterxh.entity;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.mission.MafiaMissions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Jefe Mafioso: mini-boss sin Nen. Mucha vida, golpea fuerte y llama refuerzos
 * (Guardias de la Mafia) al recibir dano.
 */
public class MafiaBossEntity extends WorldNpcEntity {

    private int reinforcementWaves = 0;

    public MafiaBossEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 120.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean result = super.hurtServer(level, source, amount);
        if (result && reinforcementWaves < 3 && getHealth() < getMaxHealth() * (0.75F - reinforcementWaves * 0.2F)) {
            summonGuards(level);
            reinforcementWaves++;
        }
        return result;
    }

    /** Con reputaciónMafia suficiente, el Jefe ofrece misiones alternativas en vez de atacar. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide() && player instanceof ServerPlayer sp) {
            int repMafia = sp.getData(ModCapabilities.NEN).getReputationMafia();
            if (repMafia > NenConfig.COMMON.repMafiaMissionsUnlock.get()) {
                MafiaMissions.interact(sp);
                return InteractionResult.SUCCESS;
            }
        }
        return super.mobInteract(player, hand);
    }

    private void summonGuards(ServerLevel level) {
        EntityType<WorldNpcEntity> guard = ModWorldNpcs.MAFIA_GUARD.get();
        for (int i = 0; i < 2; i++) {
            BlockPos pos = blockPosition().offset(level.random.nextInt(5) - 2, 0, level.random.nextInt(5) - 2);
            guard.spawn(level, pos, EntitySpawnReason.MOB_SUMMONED);
        }
    }
}
