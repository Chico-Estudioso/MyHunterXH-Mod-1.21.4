package com.myhunterxh.hatsu.element;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.AttributeBonuses;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** De dónde sale un elemento: un Hatsu que acierta, un golpe bien dado, una botella de agua, una bola de nieve. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ElementEvents {

    private ElementEvents() {}

    @SubscribeEvent
    public static void onDamaged(final LivingDamageEvent.Post event) {
        // Lo que se lleva la absorción también es haberle dado: los corazones dorados no libran de mojarse.
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || event.getNewDamage() + event.getReduction(DamageContainer.Reduction.ABSORPTION) <= 0) return;
        LivingEntity target = event.getEntity();
        if (HatsuTechnique.isCasting()) Elements.touch(p, target, Elements.of(HatsuTechnique.casting(), NenCapabilityProvider.getOrNull(p)));
        else if (AttributeBonuses.isMelee(p, target, event.getSource()) && AttributeBonuses.isCharged(p)) Elements.touch(p, target, Element.GOLPE);
    }

    /** Mojar con una botella de agua y enfriar con nieve: lo que ya hay en Minecraft también vale. */
    @SubscribeEvent
    public static void onImpact(final ProjectileImpactEvent event) {
        if (!(event.getProjectile().getOwner() instanceof ServerPlayer p)) return;
        if (event.getProjectile() instanceof ThrownPotion potion) {
            PotionContents what = potion.getItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            if (!what.is(Potions.WATER)) return;
            for (LivingEntity e : potion.level().getEntitiesOfClass(LivingEntity.class, potion.getBoundingBox().inflate(NenConfig.COMMON.reactBottle.get()))) {
                Elements.touch(p, e, Element.AGUA);
            }
        } else if (event.getProjectile() instanceof Snowball && event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity e) {
            Elements.touch(p, e, Element.HIELO);
        }
    }

    /** Que se note quién va mojado o helado. Arder y estar envenenado ya se ven. */
    @SubscribeEvent
    public static void onTick(final EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity e) || e.tickCount % 8 != 0 || !(e.level() instanceof ServerLevel level)) return;
        boolean wet = e.hasEffect(ModEffects.SOAKED), cold = e.hasEffect(ModEffects.CHILLED);
        if (!wet && !cold) return;
        level.sendParticles(wet ? ParticleTypes.FALLING_WATER : ParticleTypes.SNOWFLAKE, e.getX(), e.getY(0.6), e.getZ(), 4, e.getBbWidth() * 0.35, e.getBbHeight() * 0.25, e.getBbWidth() * 0.35, 0.0);
    }
}
