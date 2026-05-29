package com.myhunterxh.entity;

import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.OpenTrainingPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Mentor de Nen: NPC que ensena tecnicas Hatsu de un tipo y rango concretos. Al
 * interactuar abre el menu de entrenamiento. Las subclases concretas (Gon, Killua,
 * etc.) aportan textura, tipo, rango y la lista de tecnicas que ensenan.
 */
public abstract class NenMentor extends AbstractNenNpc {

    protected NenMentor(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    /** Rango de mentor (define el rango de Cazador minimo del alumno). */
    public abstract MentorRank getMentorRank();

    /** Tipo de Nen del mentor (afecta al coste por hexagono de adyacencia). */
    public abstract NenType getMentorType();

    /** Ids de las tecnicas Hatsu que este mentor puede ensenar (orden de menu). */
    public abstract List<String> getTaughtTechniqueIds();

    /** Rango de Cazador minimo para que el mentor hable contigo (por defecto, cualquiera). */
    public HunterRank getMinInteractRank() {
        return HunterRank.HUNTER;
    }

    /** True si el mentor exige la carta de acceso (Silva). */
    public boolean requiresAccessCard() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            INenCapability cap = NenCapabilityProvider.get(serverPlayer);
            if (!cap.isNenUnlocked() || cap.getHunterRank().ordinal() < getMinInteractRank().ordinal()) {
                serverPlayer.displayClientMessage(
                        Component.literal("Este mentor no te considera digno todavia."), true);
                return InteractionResult.SUCCESS;
            }
            if (requiresAccessCard() && !serverPlayer.getInventory()
                    .contains(com.myhunterxh.common.registry.ModItems.SILVA_CARD.get().getDefaultInstance())) {
                serverPlayer.displayClientMessage(
                        Component.literal("Necesitas la Carta de Acceso para entrar."), true);
                return InteractionResult.SUCCESS;
            }
            triggerAnim("greet");
            PacketDistributor.sendToPlayer(serverPlayer, new OpenTrainingPacket(this.getId()));
        }
        return InteractionResult.SUCCESS;
    }
}
