package com.myhunterxh.quimera;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.List;

/** Todas las reglas de los preparados y las vendas. Quien quiera saber si alguien lleva algo puesto, lo pregunta aquí. */
public final class Preps {

    private Preps() {}

    private static NenConfig cfg() { return NenConfig.COMMON; }

    /** Lo que lleva puesto, o null. */
    public static Prep active(INenCapability cap) {
        for (Prep p : Prep.values()) if (left(cap, p) > 0) return p;
        return null;
    }

    public static int left(INenCapability cap, Prep prep) { return cap.getHatsuCooldown(prep.key()); }

    public static int ticks(Prep prep) { return 20 * (prep.type == null ? cfg().prepSeconds : cfg().wrapSeconds).get(); }

    /** Se lo toma. Lo que llevara antes se va. */
    public static void take(ServerPlayer p, Prep prep) {
        INenCapability cap = NenCapabilityProvider.get(p);
        for (Prep other : Prep.values()) cap.setHatsuCooldown(other.key(), 0);
        cap.setHatsuCooldown(prep.key(), ticks(prep));
        if (prep == Prep.TE) {
            for (MobEffectInstance e : List.copyOf(p.getActiveEffects())) {
                // Lo que se hace uno mismo con el aura no lo cura una infusión.
                if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && !isOwnDoing(e)) p.removeEffect(e.getEffect());
            }
        }
        NenCapabilityProvider.sync(p);
        p.displayClientMessage(Component.translatable("prep.myhunterxh.on", prep.label(), ticks(prep) / 1200), true);
    }

    private static boolean isOwnDoing(MobEffectInstance e) {
        return e.is(com.myhunterxh.common.registry.ModEffects.AURA_COLLAPSE) || e.is(com.myhunterxh.common.registry.ModEffects.FORCED_ZETSU);
    }

    /** Una vez por segundo. */
    public static void tickSecond(ServerPlayer p, INenCapability cap) {
        if (left(cap, Prep.ARROZ) > 0) rest(p);
    }

    /** Olvida el cansancio que acaba en hambre. El juego solo deja sumarlo, así que se escribe donde se guarda. */
    private static void rest(ServerPlayer p) {
        CompoundTag food = new CompoundTag();
        p.getFoodData().addAdditionalSaveData(food);
        food.putFloat("foodExhaustionLevel", 0.0F);
        p.getFoodData().readAdditionalSaveData(food);
    }

    // ── Lo que cambia ─────────────────────────────────────────────────────────

    public static int effort(INenCapability cap, int effort) {
        return left(cap, Prep.PAN) > 0 ? (int) Math.ceil(effort * (1.0 + cfg().prepTraining.get())) : effort;
    }

    public static double enMult(INenCapability cap) { return left(cap, Prep.LENTE) > 0 ? 1.0 + cfg().prepEn.get() : 1.0; }

    public static int shuUses(INenCapability cap) { return left(cap, Prep.GOMINOLA) > 0 ? cfg().prepShu.get() : 1; }

    public static float meditationMult(INenCapability cap) { return left(cap, Prep.TE) > 0 ? cfg().prepMeditation.get().floatValue() : 1.0F; }

    /** Con la venda de ese tipo, sus Hatsus cuestan como si estuviera un paso más cerca en el hexágono. */
    public static float costMult(INenCapability cap, NenType tech) {
        Prep wrap = Prep.wrap(tech);
        NenType own = cap.getNenType();
        if (wrap == null || own == tech || own == NenType.UNKNOWN || left(cap, wrap) <= 0) return 1.0F;
        float now = own.costMultiplier(tech);
        return Math.max(1.0F, now - NenType.STEP_COST) / now;
    }
}
