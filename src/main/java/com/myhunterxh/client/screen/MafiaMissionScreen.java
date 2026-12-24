package com.myhunterxh.client.screen;

import com.myhunterxh.mission.MafiaMissions;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.MafiaActionPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Los trabajos del Jefe Mafioso: uno cada vez, y él delante mientras te lo piensas. */
public class MafiaMissionScreen extends ContractScreen {

    public MafiaMissionScreen() {
        super(Component.translatable("screen.myhunterxh.contract.mafia"));
    }

    @Override
    protected List<Offer> offers(INenCapability cap) {
        List<String> foes = MafiaMissions.targets(cap);
        int n = MafiaMissions.required(cap);
        Component what = foes.size() > 1 ? tr("kill_either", n, foe(foes.get(0)), foe(foes.get(1))) : tr("kill", n, foe(foes.getFirst()));
        return List.of(new Offer("accept", "mafia_caza", tr("mafia_job"), what, color("mafia_caza"), foes, ItemStack.EMPTY,
                MafiaMissions.pay(cap), false, null));
    }

    @Override
    protected String host() { return "jefe_mafioso"; }

    @Override
    protected void send(String action) {
        PacketDistributor.sendToServer(new MafiaActionPacket(action));
    }

    /** Aquí solo se deja el trabajo de la mafia; el del tablón se cancela en el tablón. */
    @Override
    protected boolean canCancel(String type) { return "mafia_caza".equals(type); }

    @Override
    protected Component standing(INenCapability cap) {
        return tr("mafia_rep", cap.getReputationMafia());
    }
}
