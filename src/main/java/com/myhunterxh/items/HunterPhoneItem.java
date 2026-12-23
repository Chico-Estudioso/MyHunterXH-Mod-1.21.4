package com.myhunterxh.items;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.OpenHunterPhonePacket;
import com.myhunterxh.phone.HunterPhone;
import com.myhunterxh.phone.PhoneContacts;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Teléfono de Cazador (Fase 10.4). Se entrega bindeado al jugador al aprobar el Examen Hunter.
 * Clic derecho abre {@code HunterPhoneScreen}. Si el teléfono pertenece a otro jugador, no se
 * puede usar.
 */
public class HunterPhoneItem extends Item {

    public HunterPhoneItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            // Vincula al primer dueño si venía sin asignar (p. ej. dado por comando).
            if (HunterPhone.getOwner(stack) == null) {
                HunterPhone.bind(stack, sp);
            }
            if (!HunterPhone.isOwner(stack, sp)) {
                sp.sendSystemMessage(Component.literal("§cEste teléfono no te pertenece."));
                return InteractionResult.FAIL;
            }
            INenCapability cap = NenCapabilityProvider.get(sp);
            String contacts = com.myhunterxh.phone.PhonePlayerContacts.namesCsv(sp.getServer(), cap);
            StringBuilder mb = new StringBuilder();
            for (String mid : cap.getMentorContacts()) {
                if (mb.length() > 0) mb.append(',');
                mb.append(mid).append(':').append(cap.getMentorLoyalty(mid));
            }
            String mentors = mb.toString();
            String bestiary = String.join(",", cap.getBestiaryDiscovered());
            PacketDistributor.sendToPlayer(sp, new OpenHunterPhonePacket(
                    PhoneContacts.unlockedCsv(cap), contacts, mentors, bestiary,
                    com.myhunterxh.story.StoryGuide.encode(cap)));
        }
        return InteractionResult.SUCCESS;
    }
}
