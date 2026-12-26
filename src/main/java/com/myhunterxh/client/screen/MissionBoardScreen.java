package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.happening.Talk;
import com.myhunterxh.island.IslandFoes;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.ReputationStanding;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.MissionActionPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tablón de Misiones de la Asociación: caza, entrega, exploración y, con fama, élite. */
public class MissionBoardScreen extends ContractScreen {

    public MissionBoardScreen() {
        super(Component.translatable("screen.myhunterxh.contract.board"));
    }

    @Override
    protected List<Offer> offers(INenCapability cap) {
        boolean island = Minecraft.getInstance().level != null && IslandFoes.onIsland(Minecraft.getInstance().level);
        List<Offer> out = new ArrayList<>();
        for (String type : List.of("caza", "entrega", "exploracion", "caza_elite")) {
            Missions.Terms terms = Missions.terms(cap, type, island, RandomSource.create());
            boolean hunt = type.startsWith("caza");
            // En la isla el objetivo se sortea al aceptar: se enseñan todos los que pueden tocar.
            List<String> foes = !hunt ? List.of() : island ? IslandFoes.contractTargets(cap) : List.of(terms.target());
            ItemStack icon = "entrega".equals(type) ? stackOf(terms.target()) : new ItemStack(Items.COMPASS);
            out.add(offer(cap, "accept:" + type, tr("type." + type), type, terms, foes, icon,
                    "caza_elite".equals(type) ? eliteLock(cap) : null));
        }
        return out;
    }

    @Override
    protected void send(String action) {
        PacketDistributor.sendToServer(new MissionActionPacket(action));
    }

    @Override
    protected Component standing(INenCapability cap) {
        int rep = cap.getReputationAssociation();
        ReputationStanding.Standing s = ReputationStanding.of(rep);
        return tr("association", Component.literal(ReputationStanding.label(s))
                .withStyle(style -> style.withColor(ReputationStanding.color(s) & 0xFFFFFF)), rep).copy().append(word(cap));
    }

    /** Lo que se dice estos días, si se dice algo. */
    private Component word(INenCapability cap) {
        long now = this.minecraft == null || this.minecraft.level == null ? 0 : this.minecraft.level.getGameTime();
        Talk.Word word = cap.talk().word(now);
        if (word == Talk.Word.NONE) return Component.empty();
        return tr("talk." + word.name().toLowerCase(Locale.ROOT), cap.talk().days(now)).copy().withStyle(word == Talk.Word.GOOD ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) return;
        // Fragmentos de estrella: viven aquí, que es donde se ganan.
        int need = NenConfig.COMMON.missionFragmentsPerStar.get(), have = Math.max(0, Math.min(need, cap.getStarFragments()));
        String stars = "★".repeat(have) + "§8" + "☆".repeat(need - have);
        g.drawString(this.font, stars, left() + W - 8 - this.font.width(stars), top() + 26, GOLD, false);
    }
}
