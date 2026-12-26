package com.myhunterxh.hunt;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.StarTrials;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;
import java.util.List;

/** Seguir el rastro, que enseña Mauro: ilumina un momento las presas de alrededor que faltan en el cuaderno. */
public final class Trails {

    private static final int REACH = 48, MOST = 8, SHOWN_TICKS = 200;
    public static final int REST_TICKS = 400;

    private Trails() {}

    /** Con una prueba de estrella a medias falta lo que no se haya cazado en esta vida; si no, lo que quede por estudiar. */
    public static boolean isMissing(Player p, Prey prey) {
        INenCapability cap = NenCapabilityProvider.get(p);
        return StarTrials.next(cap) != null ? !cap.stars().prey().containsKey(prey.id()) : !cap.hunt().isStudied(prey);
    }

    /** Las ilumina. Devuelve cuántas. */
    public static int follow(ServerPlayer p) {
        List<LivingEntity> near = p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(REACH), e -> {
            Prey prey = e == p || !e.isAlive() ? null : PreyBook.of(e);
            return prey != null && isMissing(p, prey);
        }).stream().sorted(Comparator.comparingDouble(p::distanceToSqr)).limit(MOST).toList();
        for (LivingEntity e : near) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, SHOWN_TICKS, 0, false, false));
        p.playNotifySound(near.isEmpty() ? SoundEvents.FOX_AMBIENT : SoundEvents.FOX_SNIFF, SoundSource.PLAYERS, 1.0F, 0.9F);
        p.displayClientMessage(near.isEmpty() ? Component.translatable("trick.myhunterxh.rastro.none")
                : Component.translatable("trick.myhunterxh.rastro.found", near.size(), near.get(0).getType().getDescription(), (int) p.distanceTo(near.get(0))), true);
        return near.size();
    }
}
