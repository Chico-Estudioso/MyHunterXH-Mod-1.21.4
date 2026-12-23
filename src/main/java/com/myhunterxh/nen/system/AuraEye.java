package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.underworld.UnderworldEnding;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Ojo de Aura: el talismán que abre los nodos del cuerpo. Primero <b>abiertos</b> (más aura máxima y técnicas más
 * baratas), después <b>cerrados</b> (sin regenerar aura) y al final <b>reposo</b> (no se puede volver a usar).
 *
 * <p>Los tres plazos se ponen a la vez al abrirlo y viajan con las recargas de los Hatsus, que ya se guardan, se
 * sincronizan y bajan solas cada tick.</p>
 */
public final class AuraEye {

    private static final String OPEN = "ojo_abierto";
    private static final String CLOSED = "ojo_cerrado";
    private static final String REST = "ojo_reposo";

    private AuraEye() {}

    /** Ticks que quedan con los nodos abiertos. */
    public static int openTicks(INenCapability cap) { return cap.getHatsuCooldown(OPEN); }

    /** Ticks que quedan con los nodos cerrados (0 mientras siguen abiertos). */
    public static int closedTicks(INenCapability cap) {
        return isOpen(cap) ? 0 : cap.getHatsuCooldown(CLOSED);
    }

    /** Ticks que faltan para poder usarlo otra vez. */
    public static int restTicks(INenCapability cap) { return cap.getHatsuCooldown(REST); }

    public static boolean isOpen(INenCapability cap) { return openTicks(cap) > 0; }

    public static boolean isClosed(INenCapability cap) { return closedTicks(cap) > 0; }

    /** Sin sellar: abre más y castiga más. */
    public static boolean isUnsealed(INenCapability cap) {
        return UnderworldEnding.of(cap) == UnderworldEnding.PROPIO;
    }

    public static float maxAuraMult(INenCapability cap) {
        return isOpen(cap) ? openAura(cap) : 1.0F;
    }

    public static float costMult(INenCapability cap) {
        return isOpen(cap) ? NenConfig.COMMON.eyeCost.get().floatValue() : 1.0F;
    }

    public static float openAura(INenCapability cap) {
        return (isUnsealed(cap) ? NenConfig.COMMON.eyeUnsealedAura : NenConfig.COMMON.eyeAura).get().floatValue();
    }

    public static int closedSeconds(INenCapability cap) {
        return (isUnsealed(cap) ? NenConfig.COMMON.eyeUnsealedClosedSeconds : NenConfig.COMMON.eyeClosedSeconds).get();
    }

    /** Abre los nodos. El aura que se gana es la nueva: la que ya habías gastado sigue gastada. */
    public static void open(ServerPlayer p, INenCapability cap) {
        NenConfig c = NenConfig.COMMON;
        int open = c.eyeOpenSeconds.get() * 20;
        int closed = open + closedSeconds(cap) * 20;
        cap.setHatsuCooldown(OPEN, open);
        cap.setHatsuCooldown(CLOSED, closed);
        cap.setHatsuCooldown(REST, closed + c.eyeRestSeconds.get() * 20);

        float before = cap.getMaxAura();
        NenProgression.recalculate(cap);
        cap.addAura(Math.max(0.0F, cap.getMaxAura() - before));
        NenCapabilityProvider.sync(p);

        p.serverLevel().sendParticles(ParticleTypes.SONIC_BOOM, p.getX(), p.getY(0.5), p.getZ(), 1, 0, 0, 0, 0);
        p.serverLevel().sendParticles(ParticleTypes.CRIMSON_SPORE, p.getX(), p.getY(0.5), p.getZ(), 120, 0.8, 1.0, 0.8, 0.1);
        p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 0.8F);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 0.6F);
        p.displayClientMessage(Component.literal("§c§lNODOS ABIERTOS"), true);
    }

    /** Corta el efecto sin factura ni reposo (lo usa la historia). */
    public static void reset(ServerPlayer p, INenCapability cap) {
        cap.setHatsuCooldown(OPEN, 0);
        cap.setHatsuCooldown(CLOSED, 0);
        cap.setHatsuCooldown(REST, 0);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(p);
    }

    /** Cada tick, antes de que bajen las recargas. True si hay que sincronizar. */
    public static boolean tick(ServerPlayer p, INenCapability cap) {
        int left = openTicks(cap);
        if (left <= 0) return false;
        if (left % 20 == 0) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 1.1F);
        }
        if (left > 1) return false;
        cap.setHatsuCooldown(OPEN, 0);
        NenProgression.recalculate(cap);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 0.6F);
        p.displayClientMessage(Component.literal("§8Nodos cerrados: " + closedTicks(cap) / 20
                + " s sin regenerar aura"), true);
        return true;
    }

    // ── El objeto ───────────────────────────────────────────────────────────────

    public static boolean carries(ServerPlayer p) {
        return p.getInventory().countItem(ModItems.OJO_DE_AURA.get()) > 0;
    }

    /** Se lo da si no lo lleva encima. */
    public static void give(ServerPlayer p) {
        if (carries(p)) return;
        var stack = ModItems.OJO_DE_AURA.get().getDefaultInstance();
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    public static void take(ServerPlayer p) {
        p.getInventory().clearOrCountMatchingItems(s -> s.is(ModItems.OJO_DE_AURA.get()), -1,
                p.inventoryMenu.getCraftSlots());
        p.inventoryMenu.broadcastChanges();
    }
}
