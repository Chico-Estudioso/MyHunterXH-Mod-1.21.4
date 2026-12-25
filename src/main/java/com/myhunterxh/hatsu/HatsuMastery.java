package com.myhunterxh.hatsu;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Maestría de un Hatsu: de 0 a 5, según las veces que lo has usado en esta vida. Morir no la quita; renacer, sí.
 * Da sobre todo comodidad: menos recarga y menos aura, y algo más de daño. A nivel {@link #FAR} llega más lejos y sus mejoras
 * duran más; a nivel {@link #MAX_LEVEL}, de vez en cuando sale sin gastar aura.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class HatsuMastery {

    public static final int MAX_LEVEL = 5;
    /** Desde este nivel llega más lejos. */
    public static final int FAR = 3;
    /** Con esta marca delante, el tiempo que falta para que vuelva a salir gratis va con las recargas. */
    private static final String FREE = "memory_";

    private HatsuMastery() {}

    /** Nivel de maestría a partir de los usos de una técnica. */
    public static int level(int uses) {
        int lvl = 0;
        while (lvl < MAX_LEVEL && uses >= NenConfig.COMMON.masteryUses[lvl].get()) lvl++;
        return lvl;
    }

    public static int level(INenCapability cap, String id) { return level(cap.getAbilityUsage(id)); }

    /** Usos que hacen falta para el siguiente nivel, o -1 si ya no hay más. */
    public static int usesForNext(int level) { return level >= MAX_LEVEL ? -1 : NenConfig.COMMON.masteryUses[level].get(); }

    public static float cooldownMult(int level) { return 1.0F - NenConfig.COMMON.masteryCooldown.get().floatValue() * level; }
    public static float damageMult(int level) { return 1.0F + NenConfig.COMMON.masteryDamage.get().floatValue() * level; }
    static float costMult(int level) { return 1.0F - NenConfig.COMMON.masteryCost.get().floatValue() * level; }

    /** Lo que multiplica el aura que gasta ahora mismo: nada, si le toca salir gratis. */
    public static float costMult(INenCapability cap, String id) { return isFree(cap, id) ? 0.0F : costMult(level(cap, id)); }

    /** Dominada del todo, y ha pasado el tiempo desde la última vez que salió gratis. */
    public static boolean isFree(INenCapability cap, String id) {
        return level(cap, id) >= MAX_LEVEL && NenConfig.COMMON.masteryFree.get() > 0 && cap.getHatsuCooldown(FREE + id) <= 0;
    }

    /** Ha salido: si era gratis, empieza a contar hasta la próxima. */
    public static void spent(INenCapability cap, String id) {
        if (isFree(cap, id)) cap.setHatsuCooldown(FREE + id, NenConfig.COMMON.masteryFree.get() * 20);
    }

    /** Cuánto más lejos llega lo que está lanzando {@code p}. Fuera de un lanzamiento, 1. */
    static double reach(ServerPlayer p) {
        String id = HatsuTechnique.casting();
        if (id.isEmpty()) return 1;
        return level(NenCapabilityProvider.get(p), id) >= FAR ? 1 + NenConfig.COMMON.masteryReach.get() : 1;
    }

    /** Se ha lanzado: cuenta el uso, y avisa si sube de nivel. */
    public static void used(ServerPlayer player, INenCapability cap, HatsuTechnique tech) {
        String id = tech.id();
        spent(cap, id);
        int before = level(cap, id);
        cap.incrementAbilityUsage(id);
        int now = level(cap, id);
        if (now <= before) return;
        Component name = Component.translatable(tech.nameKey());
        player.displayClientMessage(Component.translatable("mastery.myhunterxh.level_up", name, now), true);
        if (now == FAR || now == MAX_LEVEL) player.sendSystemMessage(Component.translatable("mastery.myhunterxh.perk", name, perk(now)));
        player.level().playSound(null, player.blockPosition(), ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    /** Lo que se gana al llegar a {@link #FAR} o a {@link #MAX_LEVEL}. */
    public static Component perk(int level) {
        return level >= MAX_LEVEL ? Component.translatable("mastery.myhunterxh.perk.free", NenConfig.COMMON.masteryFree.get())
                : Component.translatable("mastery.myhunterxh.perk.far", Math.round(NenConfig.COMMON.masteryReach.get() * 100));
    }

    /** Lo que un Hatsu dominado te pone encima dura más. */
    @SubscribeEvent
    public static void onEffect(final MobEffectEvent.Added event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        MobEffectInstance e = event.getEffectInstance();
        if (e == null || e.isInfiniteDuration() || !e.getEffect().value().isBeneficial()) return;
        double more = reach(p);
        if (more > 1) e.update(new MobEffectInstance(e.getEffect(), (int) (e.getDuration() * more), e.getAmplifier(), e.isAmbient(), e.isVisible(), e.showIcon()));
    }
}
