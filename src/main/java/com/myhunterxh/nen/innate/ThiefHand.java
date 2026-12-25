package com.myhunterxh.nen.innate;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Mano ladrona: le quita una técnica a un rival tocado y la usa hasta robar otra. */
final class ThiefHand {

    private ThiefHand() {}

    /** Robar no espera a que la técnica robada se recargue: si no, con una larga entre manos no se podría cambiar. */
    static boolean wantsToSteal(ServerPlayer p, INenCapability cap) {
        return cap.innate().is(InnateAbility.LADRONA) && (p.isShiftKeyDown() || HatsuRegistry.get(cap.innate().stolen()) == null);
    }

    static boolean use(ServerPlayer p, INenCapability cap) {
        if (wantsToSteal(p, cap)) return steal(p, cap);
        HatsuTechnique tech = HatsuRegistry.get(cap.innate().stolen());
        return Innate.castKept(p, cap, tech, (float) Innate.value(cap, 1) / 100.0F, () ->
                cap.setHatsuCooldown(Innate.COOLDOWN, Math.max(NenConfig.COMMON.thiefSeconds.get() * 20, tech.cooldownTicks())));
    }

    private static boolean steal(ServerPlayer p, INenCapability cap) {
        LivingEntity target = Aim.target(p, NenConfig.COMMON.thiefRange.get());
        if (target == null) return no(p, "nobody");
        NenType type = Innate.nenOf(target);
        if (type == null) return no(p, "no_nen");
        // Quien enseña no se deja: si no, sería aprender saltándose todo lo que se pide.
        if (target instanceof NenMentor mentor && !mentor.isBoss()) return no(p, "teacher");
        double part = Innate.value(cap, 0);
        if (target.getHealth() > target.getMaxHealth() * part / 100.0) return no(p, "strong", Math.round(part));
        HatsuTechnique tech = Innate.techniqueOf(p, target, type);
        if (tech == null) return no(p, "no_nen");

        cap.innate().setStolen(tech.id());
        cap.setHatsuCooldown(Innate.COOLDOWN, NenConfig.COMMON.thiefStealSeconds.get() * 20);
        NenControl.silence(target, (int) Math.round(Innate.value(cap, 2) * 20));
        Innate.thread(p.serverLevel(), target, p, type.getColor());
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.5F, 0.7F);
        p.displayClientMessage(Component.translatable("innate.myhunterxh.ladrona.took", Component.translatable(tech.nameKey())), true);
        return true;
    }

    private static boolean no(ServerPlayer p, String why, Object... args) {
        p.displayClientMessage(Component.translatable("innate.myhunterxh.ladrona." + why, args), true);
        return false;
    }
}
