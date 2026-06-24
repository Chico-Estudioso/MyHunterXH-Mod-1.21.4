package com.myhunterxh.hatsu.umbrella;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * Lógica de las <b>misiones de confianza</b> por mentor (ver {@link MentorMissions}). Completar la
 * misión añade el mentor a {@code completedTrust}, lo que permite "Comenzar a aprender" su Hatsu-paraguas.
 * Hay un único slot de misión activa ({@code trustMentor}/{@code trustProgress}) para caza/entrega; el
 * sparring se resuelve directamente al vencer al mentor.
 */
public final class MentorTrust {

    private MentorTrust() {}

    /** Activa la misión de caza/entrega del mentor (un único slot) si procede. El sparring no usa slot. */
    public static void accept(ServerPlayer player, INenCapability cap, String mid) {
        MentorMissions.Spec s = MentorMissions.spec(mid);
        if (s == null || cap.hasCompletedTrust(mid)) return;
        if (s.kind() == MentorMissions.Kind.SPAR) return;
        if (mid.equals(cap.getTrustMentor())) return; // ya activa
        cap.setTrustMentor(mid);
        cap.setTrustProgress(0);
        player.displayClientMessage(Component.literal("§e◈ Misión de confianza: " + s.desc()), false);
        player.level().playSound(null, player.blockPosition(),
                ModSounds.vanilla("entity.villager.yes"), SoundSource.PLAYERS, 0.8F, 1.1F);
        NenCapabilityProvider.sync(player);
    }

    /** Progreso de caza: llamar al matar un enemigo (el sync lo hace el manejador de muertes). */
    public static void onKill(ServerPlayer player, INenCapability cap) {
        String mid = cap.getTrustMentor();
        if (mid.isEmpty()) return;
        MentorMissions.Spec s = MentorMissions.spec(mid);
        if (s == null || s.kind() != MentorMissions.Kind.HUNT) return;
        int p = cap.getTrustProgress() + 1;
        cap.setTrustProgress(p);
        if (p >= s.required()) {
            complete(player, cap, mid);
        } else {
            player.displayClientMessage(Component.literal("§7Confianza (" + mid + "): " + p + "/" + s.required()), true);
        }
    }

    /** Entrega de items al mentor (clic derecho con el item pedido). Devuelve true si gestionó la entrega. */
    public static boolean onDeliver(ServerPlayer player, INenCapability cap, String mid, ItemStack held) {
        MentorMissions.Spec s = MentorMissions.spec(mid);
        if (s == null || s.kind() != MentorMissions.Kind.DELIVER || cap.hasCompletedTrust(mid)) return false;
        if (held.isEmpty()) return false;
        String heldKey = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
        if (!heldKey.equals(s.target())) return false;
        if (!mid.equals(cap.getTrustMentor())) {
            cap.setTrustMentor(mid);
            cap.setTrustProgress(0);
        }
        int need = s.required() - cap.getTrustProgress();
        int take = Math.min(need, held.getCount());
        if (take <= 0) return false;
        held.shrink(take);
        int p = cap.getTrustProgress() + take;
        cap.setTrustProgress(p);
        if (p >= s.required()) {
            complete(player, cap, mid);
        } else {
            player.displayClientMessage(Component.literal("§7Entregado (" + mid + "): " + p + "/" + s.required()), true);
            NenCapabilityProvider.sync(player);
        }
        return true;
    }

    /** Victoria de sparring: completa la confianza si la misión del mentor es de sparring. */
    public static void onSparWin(ServerPlayer player, INenCapability cap, String mid) {
        MentorMissions.Spec s = MentorMissions.spec(mid);
        if (s == null || cap.hasCompletedTrust(mid) || s.kind() != MentorMissions.Kind.SPAR) return;
        complete(player, cap, mid);
    }

    private static void complete(ServerPlayer player, INenCapability cap, String mid) {
        cap.addCompletedTrust(mid);
        if (mid.equals(cap.getTrustMentor())) {
            cap.setTrustMentor("");
            cap.setTrustProgress(0);
        }
        player.displayClientMessage(Component.literal(
                "§a✔ Te has ganado la confianza de " + mid + ": ya puedes comenzar a aprender su Hatsu."), false);
        player.level().playSound(null, player.blockPosition(),
                ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.7F, 1.5F);
        NenCapabilityProvider.sync(player);
    }
}
