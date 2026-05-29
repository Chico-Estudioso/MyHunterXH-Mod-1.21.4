package com.myhunterxh.entity;

import com.myhunterxh.common.registry.ModWorldNpcs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * NPC generico del mundo (civiles y mafiosos sin Nen), data-driven via
 * {@link ModWorldNpcs.NpcDef}: textura, hostilidad, melee/distancia y atributos.
 */
public class WorldNpcEntity extends AbstractNenNpc implements RangedAttackMob {

    public WorldNpcEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes(ModWorldNpcs.NpcDef def) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, def.health())
                .add(Attributes.MOVEMENT_SPEED, def.speed())
                .add(Attributes.ATTACK_DAMAGE, def.damage())
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    protected ModWorldNpcs.NpcDef def() {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(getType());
        return ModWorldNpcs.npcDef(key.getPath());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        ModWorldNpcs.NpcDef def = def();
        if (def == null) return;
        if (def.hostile()) {
            this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
            this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
            if (def.ranged()) {
                this.goalSelector.addGoal(3, new RangedAttackGoal(this, 1.0, 30, 15.0F));
            } else {
                this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, false));
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation() {
        ModWorldNpcs.NpcDef def = def();
        return def != null ? def.texture() : com.myhunterxh.MyHunterXH.id("textures/entity/examiner.png");
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !isPersistenceRequired();
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        Arrow arrow = new Arrow(level(), this, new ItemStack(Items.ARROW), null);
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.3333) - arrow.getY();
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        arrow.shoot(dx, dy + horiz * 0.2, dz, 1.6F, 10.0F);
        level().addFreshEntity(arrow);
    }
}
