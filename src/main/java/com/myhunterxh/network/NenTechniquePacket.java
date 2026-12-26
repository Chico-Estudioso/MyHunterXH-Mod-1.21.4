package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.in.InHandler;
import com.myhunterxh.nen.skills.AuraActivation;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.common.config.NenConfig;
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
        OFF,
        IN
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
                        player.displayClientMessage(Component.translatable("combat.myhunterxh.ko_armed",
                                (int) com.myhunterxh.nen.NenTier.fromLevel(cap.getHunterLevel()).koMultiplier(),
                                NenConfig.COMMON.koWindowTicks.get() / 20), true);
                    }
                    yield armed;
                }
                case KEN -> KenHandler.toggle(player, cap);
                case EN -> EnHandler.toggle(player, cap);
                case GYO -> GyoHandler.toggle(player, cap);
                case RYU -> RyuHandler.toggle(player, cap);
                case IN -> InHandler.toggle(player, cap);
                case OFF -> {
                    com.myhunterxh.nen.technique.Stances.off(player, cap);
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

    /** Mensaje en la action bar cuando una tecnica no se pudo activar: siempre dice por qué. */
    private static void sendFailureFeedback(ServerPlayer player, Action action, INenCapability cap) {
        SkillTree skill = switch (action) {
            case TEN -> SkillTree.TEN;
            case REN -> SkillTree.REN;
            case ZETSU -> SkillTree.ZETSU;
            case KEN -> SkillTree.KEN;
            case KO -> SkillTree.KO;
            case EN -> SkillTree.EN;
            case GYO -> SkillTree.GYO;
            case RYU -> SkillTree.RYU;
            case IN -> SkillTree.IN;
            default -> null;
        };
        int cooldown = switch (action) {
            case REN -> cap.getRenCooldownTicks();
            case KO -> cap.getKoCooldownTicks();
            case GYO -> cap.getGyoCooldownTicks();
            case IN -> cap.getHatsuCooldown(InHandler.REST);
            default -> 0;
        };
        Component why;
        if (NenCombat.isLockedOut(cap)) {
            why = Component.translatable("nen.myhunterxh.fail.collapse", (cap.getCollapseLockout() + 19) / 20);
        } else if (skill != null && !skill.isUnlocked(cap)) {
            why = Component.translatable("nen.myhunterxh.fail.level", Component.translatable(skill.nameKey()),
                    skill.getRequiredLevel(), cap.getHunterLevel());
        } else if (action == Action.ZETSU && cap.innate().has(com.myhunterxh.nen.innate.InnateOath.SIN_ZETSU)) {
            why = Component.translatable("innate.myhunterxh.blocked.zetsu");
        } else if (cooldown > 0) {
            why = Component.translatable("nen.myhunterxh.fail.cooldown", (cooldown + 19) / 20);
        } else {
            why = Component.translatable("nen.myhunterxh.fail.aura");
        }
        player.displayClientMessage(why, true);
    }

    @Override
    public Type<NenTechniquePacket> type() {
        return TYPE;
    }
}
