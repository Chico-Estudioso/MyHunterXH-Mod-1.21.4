package com.myhunterxh.card;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.particle.GlowParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Las cartas que duran un rato: qué hace cada efecto mientras está puesto. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class CardEvents {

    private CardEvents() {}

    /** Muro de un golpe: el siguiente golpe de alguien no entra, y se acaba. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHit(final LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !p.hasEffect(ModEffects.CARD_WARD)) return;
        // Uno que no iba a entrar (acaba de recibir otro) no gasta el muro. Las caídas y el veneno, tampoco.
        if (!(event.getSource().getEntity() instanceof LivingEntity) || p.invulnerableTime > 10) return;
        event.setCanceled(true);
        p.removeEffect(ModEffects.CARD_WARD);
        p.invulnerableTime = 20;
        sound(p, "item.shield.break", 1.0F);
        p.serverLevel().sendParticles(new GlowParticleOptions(0x88B4FF, 0.7F), p.getX(), p.getY() + 1, p.getZ(), 40, 0.6, 0.8, 0.6, 0.1);
        p.displayClientMessage(Component.translatable("card.myhunterxh.ward_used"), true);
    }

    /** Espejo: quien te hace daño se lleva una parte. Lo que devuelve un espejo no lo devuelve otro. */
    @SubscribeEvent
    public static void onHurt(final LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !p.hasEffect(ModEffects.CARD_MIRROR)) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity foe) || foe == p || event.getSource().is(DamageTypes.THORNS)) return;
        float back = event.getNewDamage() * NenConfig.COMMON.cardMirror.get().floatValue();
        if (back <= 0.0F) return;
        foe.hurtServer(p.serverLevel(), p.damageSources().thorns(p), back);
        p.serverLevel().sendParticles(ParticleTypes.ENCHANTED_HIT, foe.getX(), foe.getY() + foe.getBbHeight() * 0.6, foe.getZ(),
                14, 0.3, 0.4, 0.3, 0.2);
        sound(p, "block.glass.hit", 1.5F);
    }

    /** Fénix: una vez, en lugar de morir. En un combate de jefe no hace falta: ahí no se muere. */
    @SubscribeEvent
    public static void onDeath(final LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !p.hasEffect(ModEffects.CARD_PHOENIX)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        event.setCanceled(true);
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth() * NenConfig.COMMON.cardPhoenix.get().floatValue());
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 3));
        p.serverLevel().sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 80, 0.6, 1.0, 0.6, 0.12);
        p.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 1.0, 0.5, 0.3);
        sound(p, "item.totem.use", 1.1F);
        p.displayClientMessage(Component.translatable("card.myhunterxh.phoenix_used"), false);
    }

    /** Lección del maestro: la experiencia de Cazador de una victoria, con lo que añade la carta. */
    public static int lesson(ServerPlayer p, int xp) {
        return p.hasEffect(ModEffects.CARD_LESSON) ? (int) Math.round(xp * NenConfig.COMMON.cardLesson.get()) : xp;
    }

    @SubscribeEvent
    public static void onTick(final PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        ServerLevel level = p.serverLevel();
        if (p.tickCount % 4 == 0 && p.hasEffect(ModEffects.CARD_PETALS)) {
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 2.6, p.getZ(), 3, 0.9, 0.3, 0.9, 0);
        }
        if (p.tickCount % 3 == 0 && p.hasEffect(ModEffects.CARD_CROWN)) {
            // Seis puntas que giran despacio sobre la cabeza.
            double turn = p.tickCount * 0.06;
            for (int i = 0; i < 6; i++) {
                double a = turn + i * Math.PI / 3;
                level.sendParticles(new GlowParticleOptions(i % 2 == 0 ? 0xF0C038 : 0xB05CFF, 0.32F),
                        p.getX() + Math.cos(a) * 0.42, p.getY() + p.getBbHeight() + 0.35, p.getZ() + Math.sin(a) * 0.42, 1, 0, 0, 0, 0);
            }
        }
    }

    private static void sound(ServerPlayer p, String id, float pitch) {
        p.serverLevel().playSound(null, p.blockPosition(), ModSounds.vanilla(id), SoundSource.PLAYERS, 0.9F, pitch);
    }
}
