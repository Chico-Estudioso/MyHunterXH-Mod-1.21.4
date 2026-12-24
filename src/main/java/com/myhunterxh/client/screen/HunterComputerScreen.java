package com.myhunterxh.client.screen;

import com.myhunterxh.mission.HunterContracts;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.HunterComputerActionPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Ordenador de Cazador: cuatro clases de contrato, sin tener que ir a un Puesto. */
public class HunterComputerScreen extends ContractScreen {

    public HunterComputerScreen() {
        super(Component.translatable("gui.myhunterxh.hunter_computer.title"));
    }

    @Override
    protected List<Offer> offers(INenCapability cap) {
        List<Offer> out = new ArrayList<>();
        for (HunterContracts.Category c : HunterContracts.Category.values()) {
            Missions.Terms terms = HunterContracts.terms(c, Missions.tier(cap));
            List<String> foes = switch (c) {
                case BOUNTY -> List.of(terms.target());
                case MASS -> List.of("minecraft:" + terms.target());
                default -> List.of();
            };
            ItemStack icon = c == HunterContracts.Category.GATHER ? stackOf(terms.target()) : new ItemStack(Items.COMPASS);
            out.add(offer(cap, "accept:" + c.name(), tr("computer." + c.name().toLowerCase(Locale.ROOT)),
                    HunterContracts.type(c), terms, foes, icon, null));
        }
        return out;
    }

    @Override
    protected void send(String action) {
        PacketDistributor.sendToServer(new HunterComputerActionPacket(action));
    }

    @Override
    protected Component standing(INenCapability cap) {
        return cap.getHunterRole() == HunterRole.BOUNTY ? tr("bounty_bonus", bountyBonus(cap)) : tr("computer_info");
    }
}
