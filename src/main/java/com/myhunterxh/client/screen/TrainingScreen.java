package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.LearnHatsuPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu de entrenamiento de un mentor: lista sus tecnicas con requisito de rango, coste
 * y estado (aprendida / disponible / bloqueada por rango). El boton "Aprender" envia la
 * peticion al servidor, que valida y aprende la tecnica.
 */
public class TrainingScreen extends Screen {

    private static final int ROW_HEIGHT = 46;
    private static final int TOP = 56;

    private final NenMentor mentor;
    private final List<HatsuTechnique> techniques = new ArrayList<>();

    public TrainingScreen(NenMentor mentor) {
        super(Component.literal("Entrenamiento"));
        this.mentor = mentor;
        for (String id : mentor.getTaughtTechniqueIds()) {
            HatsuTechnique tech = HatsuRegistry.get(id);
            if (tech != null) techniques.add(tech);
        }
    }

    @Override
    protected void init() {
        INenCapability cap = ClientNenData.localPlayer();
        int btnX = this.width / 2 + 70;
        for (int i = 0; i < techniques.size(); i++) {
            HatsuTechnique tech = techniques.get(i);
            int y = TOP + i * ROW_HEIGHT;
            boolean learned = cap != null && cap.hasLearnedHatsu(tech.id());
            boolean rankOk = cap != null && tech.rank().canTrain(cap.getHunterRank());
            Button button = Button.builder(
                            Component.literal(learned ? "Aprendida" : "Aprender"),
                            b -> {
                                PacketDistributor.sendToServer(new LearnHatsuPacket(mentor.getId(), tech.id()));
                                b.active = false;
                            })
                    .bounds(btnX, y, 80, 20).build();
            button.active = !learned && rankOk;
            addRenderableWidget(button);
        }
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(this.width / 2 - 40, this.height - 28, 80, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;

        graphics.drawCenteredString(this.font,
                mentor.getDisplayName().copy().append(" — ")
                        .append(Component.translatable(mentor.getMentorRank().getTranslationKey())),
                cx, 22, 0xFFFFD700);

        INenCapability cap = ClientNenData.localPlayer();
        int left = cx - 130;
        for (int i = 0; i < techniques.size(); i++) {
            HatsuTechnique tech = techniques.get(i);
            int y = TOP + i * ROW_HEIGHT;
            boolean learned = cap != null && cap.hasLearnedHatsu(tech.id());
            boolean rankOk = cap != null && tech.rank().canTrain(cap.getHunterRank());
            int nameColor = learned ? 0xFF55FF55 : (rankOk ? 0xFFFFFFFF : 0xFF888888);

            graphics.drawString(this.font, Component.translatable(tech.nameKey()), left, y, nameColor);
            graphics.drawString(this.font, Component.translatable(tech.descKey()), left, y + 11, 0xFFAAAAAA);
            graphics.drawString(this.font,
                    Component.literal("Coste: " + (int) tech.trainingCost() + " aura · Rango: ")
                            .append(Component.translatable(tech.rank().getTranslationKey())),
                    left, y + 23, 0xFF999999);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
