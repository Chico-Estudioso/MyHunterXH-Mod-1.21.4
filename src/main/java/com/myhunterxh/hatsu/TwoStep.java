package com.myhunterxh.hatsu;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.HatsuArmedPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

/**
 * Técnicas <b>en dos toques</b>: el primero prepara (pega el chicle, ancla, te suspende) y el segundo
 * remata dentro de una ventana de tiempo. Aquí vive todo el estado, en un único sitio.
 *
 * <p>El estado se guarda en el jugador, incluido <b>a quién</b> se enganchó. Antes se deducía de efectos
 * de poción en el objetivo, y eso fallaba: los no-muertos y las arañas son inmunes al veneno, así que el
 * segundo toque no llegaba nunca. Reglas:</p>
 * <ul>
 *   <li>El segundo toque <b>no cobra aura</b>: ya se pagó en el primero.</li>
 *   <li>No obliga a volver a apuntar: la técnica usa {@link #target}.</li>
 *   <li>Si se acaba el tiempo o el objetivo muere o se aleja, se suelta y entra en recarga.</li>
 * </ul>
 */
public final class TwoStep {

    private TwoStep() {}

    /** Ticks disponibles para dar el segundo toque. */
    public static int windowTicks() {
        return NenConfig.COMMON.hatsuTwoStepWindowTicks.get();
    }

    /** ¿Está {@code id} preparada y a tiempo para el segundo toque? */
    public static boolean isArmed(ServerPlayer player, INenCapability cap, String id) {
        return id != null && !id.isEmpty() && id.equals(cap.getPrimedHatsu())
                && cap.getPrimedUntilTick() > player.tickCount;
    }

    /** Objetivo enganchado en el primer toque, o {@code null} si no hay, ha muerto o está en otro mundo. */
    public static LivingEntity target(ServerPlayer player, INenCapability cap) {
        UUID id = cap.getPrimedTarget();
        if (id == null) return null;
        return player.serverLevel().getEntity(id) instanceof LivingEntity living && living.isAlive()
                ? living : null;
    }

    /** Deja la técnica preparada. {@code target} puede ser null si no depende de un objetivo. */
    public static void arm(ServerPlayer player, INenCapability cap, HatsuTechnique tech, LivingEntity target) {
        String previous = cap.getPrimedHatsu();
        if (!previous.isEmpty() && !previous.equals(tech.id())) {
            // Solo puede haber una preparada: la anterior se pierde y entra en recarga.
            HatsuTechnique old = HatsuLookup.resolve(cap, previous);
            if (old != null) HatsuTechnique.applyCooldown(cap, old);
        }
        int window = windowTicks();
        cap.setPrimedHatsu(tech.id());
        cap.setPrimedUntilTick(player.tickCount + window);
        cap.setPrimedTarget(target == null ? null : target.getUUID());
        PacketDistributor.sendToPlayer(player, new HatsuArmedPacket(tech.id(), window));
    }

    /** Borra el estado y apaga el aviso del HUD. No aplica recarga. */
    public static void disarm(ServerPlayer player, INenCapability cap) {
        cap.setPrimedHatsu("");
        cap.setPrimedUntilTick(0);
        cap.setPrimedTarget(null);
        PacketDistributor.sendToPlayer(player, new HatsuArmedPacket("", 0));
    }

    /** Cada tick de servidor. Devuelve true si cambió algo que haya que sincronizar. */
    public static boolean tick(ServerPlayer player, INenCapability cap) {
        String id = cap.getPrimedHatsu();
        if (id.isEmpty()) return false;

        HatsuTechnique tech = HatsuLookup.resolve(cap, id);
        LivingEntity target = target(player, cap);
        boolean hadTarget = cap.getPrimedTarget() != null;
        double leash = NenConfig.COMMON.hatsuTwoStepLeash.get();

        String lost = null;
        if (cap.getPrimedUntilTick() <= player.tickCount) lost = "hatsu.myhunterxh.two_step.expired";
        else if (hadTarget && target == null) lost = "hatsu.myhunterxh.two_step.target_gone";
        else if (hadTarget && player.distanceToSqr(target) > leash * leash) lost = "hatsu.myhunterxh.two_step.too_far";

        if (lost != null) {
            disarm(player, cap);
            if (tech != null) HatsuTechnique.applyCooldown(cap, tech);
            player.displayClientMessage(Component.translatable(lost), true);
            return true;
        }
        if (tech != null) tech.onArmedTick(player, cap, target);
        return false;
    }
}
