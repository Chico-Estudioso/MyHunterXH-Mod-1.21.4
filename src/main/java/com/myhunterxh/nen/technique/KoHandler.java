package com.myhunterxh.nen.technique;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ko: concentra todo el Nen en un punto. Consume una fraccion del aura actual y deja
 * "armado" el proximo golpe cuerpo a cuerpo, que multiplica el dano. Tiene cooldown.
 */
public final class KoHandler {

    private KoHandler() {}

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.KO.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;
        if (cap.getKoCooldownTicks() > 0) return false;
        if (cap.getCurrentAura() <= 0.0F) return false;

        float cost = cap.getCurrentAura() * NenConfig.COMMON.koAuraCostFraction.get().floatValue();
        cap.consumeAura(cost, false);
        cap.setKoArmed(true);
        cap.setKoCooldownTicks(NenConfig.COMMON.koCooldownTicks.get());

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("block.anvil.land"), SoundSource.PLAYERS, 0.6F, 1.8F);
        return true;
    }

    /** Decrementa el cooldown. Devuelve true al expirar (para sincronizar). */
    public static boolean tick(INenCapability cap) {
        if (cap.getKoCooldownTicks() > 0) {
            cap.setKoCooldownTicks(cap.getKoCooldownTicks() - 1);
            return cap.getKoCooldownTicks() == 0;
        }
        return false;
    }

    public static float damageMultiplier() {
        return NenConfig.COMMON.koDamageMultiplier.get().floatValue();
    }
}
