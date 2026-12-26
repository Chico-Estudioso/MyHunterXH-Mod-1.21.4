package com.myhunterxh.entity;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.mission.MafiaMissions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Jefe Mafioso: mini-boss, al principio sin Nen. Mucha vida, golpea fuerte y llama refuerzos
 * (Guardias de la Mafia) al recibir dano.
 */
public class MafiaBossEntity extends WorldNpcEntity {

    private int reinforcementWaves = 0;

    public MafiaBossEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        ModWorldNpcs.NpcDef def = ModWorldNpcs.npcDef("jefe_mafioso");
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, def.health())
                .add(Attributes.MOVEMENT_SPEED, def.speed())
                .add(Attributes.ATTACK_DAMAGE, def.damage())
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);
        if (result && squad() == null && level() instanceof ServerLevel level && reinforcementWaves < 3 && getHealth() < getMaxHealth() * (0.75F - reinforcementWaves * 0.2F)) {
            summonGuards(level);
            reinforcementWaves++;
        }
        return result;
    }

    /** Con reputaciónMafia suficiente, el Jefe ofrece misiones alternativas en vez de atacar. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide() && player instanceof ServerPlayer sp) {
            if (MafiaMissions.welcomes(sp.getData(ModCapabilities.NEN))) {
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
            guard.spawn(level, pos, MobSpawnType.MOB_SUMMONED);
        }
    }
}
