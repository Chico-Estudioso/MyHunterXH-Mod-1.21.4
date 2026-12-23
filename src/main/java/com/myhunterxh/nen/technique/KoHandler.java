package com.myhunterxh.nen.technique;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTier;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.hatsu.CastAnim;
import com.myhunterxh.hatsu.CastFocus;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ko: concentra todo el Nen en un punto. Consume una fraccion del aura actual y deja
 * "armado" el proximo golpe cuerpo a cuerpo, que multiplica el dano. Si no pegas a tiempo se deshace y
 * recuperas parte del aura. Tiene cooldown.
 */
public final class KoHandler {

    /** Cuenta atrás del golpe armado, entre las recargas del jugador (ver {@code CustomHatsuCast.COMBAT_KEY}). */
    private static final String WINDOW = "ko_window";

    private KoHandler() {}

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.KO.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;
        if (cap.getKoCooldownTicks() > 0) return false;

        // Coste = fracción del aura MÁXIMA escalada por tier (no del aura actual): tensión de recurso
        // real que no decae con el uso. Requiere tener suficiente aura para activarlo.
        NenTier tier = NenTier.fromLevel(cap.getHunterLevel());
        float cost = cap.getMaxAura() * tier.koAuraCost();
        if (cap.getCurrentAura() < cost) return false;
        cap.consumeAura(cost, false);
        arm(entity, cap, cost * NenConfig.COMMON.koRefund.get().floatValue());
        cap.setKoCooldownTicks(NenConfig.COMMON.koCooldownTicks.get());

        return true;
    }

    /** Deja el golpe preparado durante unos segundos. {@code refund} es el aura que vuelve si no llega a usarse. */
    public static void arm(LivingEntity entity, INenCapability cap, float refund) {
        cap.setKoArmed(true);
        cap.setKoRefund(refund);
        cap.setHatsuCooldown(WINDOW, NenConfig.COMMON.koWindowTicks.get());
        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("block.anvil.land"), SoundSource.PLAYERS, 0.6F, 1.8F);
        if (entity instanceof ServerPlayer player) CastAnim.arm(player, true);
    }

    /** El golpe armado se gasta: ha dado en algo. */
    public static void strike(LivingEntity entity, INenCapability cap) {
        cap.setKoArmed(false);
        cap.setKoRefund(0.0F);
        if (entity instanceof ServerPlayer player) {
            CastAnim.arm(player, false);
            CastAnim.release(player, CastFocus.FIST);
        }
    }

    /** Avanza la ventana y la recarga. Devuelve true en las transiciones (para sincronizar). */
    public static boolean tick(LivingEntity entity, INenCapability cap) {
        if (cap.isKoArmed() && cap.getHatsuCooldown(WINDOW) <= 0) {
            cap.setKoArmed(false);
            cap.addAura(cap.getKoRefund());
            cap.setKoRefund(0.0F);
            if (entity instanceof ServerPlayer player) {
                CastAnim.arm(player, false);
                player.displayClientMessage(Component.translatable("combat.myhunterxh.ko_faded"), true);
            }
            return true;
        }
        if (cap.getKoCooldownTicks() > 0) {
            cap.setKoCooldownTicks(cap.getKoCooldownTicks() - 1);
            return cap.getKoCooldownTicks() == 0;
        }
        return false;
    }
}
