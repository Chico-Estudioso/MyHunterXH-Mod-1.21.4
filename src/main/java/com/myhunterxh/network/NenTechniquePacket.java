package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.skills.AuraActivation;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.nen.technique.EnHandler;
import com.myhunterxh.nen.technique.GyoHandler;
import com.myhunterxh.nen.technique.KenHandler;
import com.myhunterxh.nen.technique.KoHandler;
import com.myhunterxh.nen.technique.RenHandler;
import com.myhunterxh.nen.technique.RyuHandler;
import com.myhunterxh.nen.technique.TenHandler;
import com.myhunterxh.nen.technique.ZetsuHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquete cliente -> servidor: el cliente solicita activar una tecnica de Nen.
 * El servidor valida (nivel, bloqueo, requisitos) y aplica; el cliente nunca
 * decide logica.
 */
public record NenTechniquePacket(Action action) implements CustomPacketPayload {

    public enum Action {
        TOGGLE_AURA,
        TEN,
        REN,
        ZETSU,
        KO,
        KEN,
        EN,
        GYO,
        RYU,
        OFF
    }

    public static final Type<NenTechniquePacket> TYPE =
            new Type<>(MyHunterXH.id("nen_technique"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NenTechniquePacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeVarInt(p.action.ordinal()),
                    buf -> new NenTechniquePacket(
                            Action.values()[Math.floorMod(buf.readVarInt(), Action.values().length)]));

    /** Manejador en servidor. */
    public static void handleServer(NenTechniquePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;

            boolean changed = switch (payload.action) {
                case TOGGLE_AURA -> AuraActivation.toggle(player, cap);
                case TEN -> TenHandler.toggle(player, cap);
                case REN -> RenHandler.toggle(player, cap);
                case ZETSU -> ZetsuHandler.toggle(player, cap);
                case KO -> {
                    boolean armed = KoHandler.activate(player, cap);
                    if (armed) {
                        player.displayClientMessage(Component.literal("§6¡Ko activado! Próximo golpe x" +
                                (int) KoHandler.damageMultiplier()), true);
                    }
                    yield armed;
                }
                case KEN -> KenHandler.toggle(player, cap);
                case EN -> EnHandler.toggle(player, cap);
                case GYO -> GyoHandler.toggle(player, cap);
                case RYU -> RyuHandler.toggle(player, cap);
                case OFF -> {
                    cap.setActiveTechnique(com.myhunterxh.nen.NenTechnique.NONE);
                    yield true;
                }
            };

            if (changed) {
                NenCapabilityProvider.sync(player);
            } else {
                sendFailureFeedback(player, payload.action, cap);
            }
        });
    }

    /** Mensaje en la action bar cuando una tecnica no se pudo activar. */
    private static void sendFailureFeedback(ServerPlayer player, Action action, INenCapability cap) {
        if (NenCombat.isLockedOut(cap)) {
            player.displayClientMessage(Component.literal("Nen bloqueado (colapso)"), true);
            return;
        }
        SkillTree skill = switch (action) {
            case TEN -> SkillTree.TEN;
            case REN -> SkillTree.REN;
            case ZETSU -> SkillTree.ZETSU;
            case KEN -> SkillTree.KEN;
            case KO -> SkillTree.KO;
            case EN -> SkillTree.EN;
            case GYO -> SkillTree.GYO;
            case RYU -> SkillTree.RYU;
            default -> null;
        };
        if (skill != null && !skill.isUnlocked(cap)) {
            player.displayClientMessage(Component.literal("Nen insuficiente"), true);
            return;
        }
        if (action == Action.REN && cap.getRenCooldownTicks() > 0) {
            int secs = (cap.getRenCooldownTicks() + 19) / 20;
            player.displayClientMessage(Component.literal("En recarga... (" + secs + "s)"), true);
        } else if (action == Action.KO && cap.getKoCooldownTicks() > 0) {
            int secs = (cap.getKoCooldownTicks() + 19) / 20;
            player.displayClientMessage(Component.literal("En recarga... (" + secs + "s)"), true);
        } else if (action == Action.GYO && cap.getGyoCooldownTicks() > 0) {
            int secs = (cap.getGyoCooldownTicks() + 19) / 20;
            player.displayClientMessage(Component.literal("En recarga... (" + secs + "s)"), true);
        }
    }

    @Override
    public Type<NenTechniquePacket> type() {
        return TYPE;
    }
}
