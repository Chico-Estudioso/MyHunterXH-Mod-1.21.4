package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.hatsu.umbrella.MentorMissions;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.LearnHatsuPacket;
import com.myhunterxh.network.StartUmbrellaPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * GUI de interacción con un mentor (rework del aprendizaje de Hatsus). Reúne las acciones con el
 * mentor: <b>misiones de confianza</b>, <b>sparring</b> y <b>aprender su Hatsu</b>.
 *
 * <p>Si el Hatsu-paraguas del mentor aún no está desbloqueado, muestra el botón "Comenzar a aprender"
 * (que dispara el desbloqueo y el popup épico). Una vez desbloqueado, lista las técnicas del paraguas
 * para aprenderlas (las ramas detalladas con sus requisitos viven en el Árbol de Hatsu).
 */
public class TrainingScreen extends NenScreen {

    private static final int ROW_HEIGHT = 46;
    private static final int TOP = 70;

    private final NenMentor mentor;
    private final boolean umbrellaUnlocked;
    private final HatsuUmbrellas.Umbrella umbrella;
    private final List<HatsuTechnique> techniques = new ArrayList<>();
    private String notice = "";

    public TrainingScreen(NenMentor mentor, boolean umbrellaUnlocked) {
        super(Component.literal("Mentor"));
        this.mentor = mentor;
        this.umbrellaUnlocked = umbrellaUnlocked;
        String mid = BuiltInRegistries.ENTITY_TYPE.getKey(mentor.getType()).getPath();
        this.umbrella = HatsuUmbrellas.forMentor(mid);
        for (String id : mentor.getTaughtTechniqueIds()) {
            HatsuTechnique tech = HatsuRegistry.get(id);
            if (tech != null) techniques.add(tech);
        }
    }

    @Override
    protected void init() {
        INenCapability cap = ClientNenData.localPlayer();
        int cx = this.width / 2;
        String mid = BuiltInRegistries.ENTITY_TYPE.getKey(mentor.getType()).getPath();
        boolean trustEarned = cap != null && cap.hasCompletedTrust(mid);

        if (umbrella != null && !umbrellaUnlocked) {
            // Aún no ha comenzado: gran botón para desbloquear el Hatsu-paraguas (requiere confianza).
            Button start = Button.builder(
                            Component.literal("✦ Comenzar a aprender: "
                                    + Component.translatable(umbrella.nameKey()).getString() + " ✦"),
                            b -> {
                                PacketDistributor.sendToServer(new StartUmbrellaPacket(mentor.getId()));
                                onClose();
                            })
                    .bounds(cx - 150, TOP, 300, 22).build();
            start.active = trustEarned;
            addRenderableWidget(start);
            if (!trustEarned) {
                notice = trustNotice(cap, mid);
            }
        } else {
            // Paraguas desbloqueado (o sin paraguas): lista de técnicas para aprender.
            int btnX = cx + 70;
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
        }

        // Secciones de interacción del mentor.
        addRenderableWidget(Button.builder(Component.literal("Misiones de confianza"),
                        b -> notice = trustNotice(cap, mid))
                .bounds(cx - 150, this.height - 52, 145, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Sparring (a KO)"),
                        b -> notice = "§7Mantén §fShift§7 e interactúa con el mentor para retarlo a un sparring a KO.")
                .bounds(cx + 5, this.height - 52, 145, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(cx - 40, this.height - 28, 80, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;

        graphics.drawCenteredString(this.font,
                mentor.getDisplayName().copy().append(" — ")
                        .append(Component.translatable(mentor.getMentorRank().getTranslationKey())),
                cx, 22, 0xFFFFD700);

        if (umbrella != null) {
            int accent = 0xFF000000 | mentor.getMentorType().getColor();
            graphics.drawCenteredString(this.font,
                    Component.literal((umbrellaUnlocked ? "Hatsu: " : "Hatsu por desbloquear: ")
                            + Component.translatable(umbrella.nameKey()).getString()),
                    cx, 38, accent);
        }
        if (!notice.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.literal(notice), cx, 52, 0xFFCCCCCC);
        }

        if (umbrella == null || umbrellaUnlocked) {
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
        } else {
            graphics.drawCenteredString(this.font,
                    Component.literal("§7Desbloquea su Hatsu para empezar a aprender sus técnicas."),
                    cx, TOP + 30, 0xFFAAAAAA);
        }
    }

    /** Texto de la misión de confianza del mentor con su progreso (o aviso de ya completada). */
    private String trustNotice(INenCapability cap, String mid) {
        if (cap != null && cap.hasCompletedTrust(mid)) {
            return "§aYa te has ganado su confianza.";
        }
        MentorMissions.Spec s = MentorMissions.spec(mid);
        if (s == null) {
            return "§7Este mentor no tiene Hatsu-paraguas.";
        }
        String base = "§e◈ " + s.desc();
        switch (s.kind()) {
            case SPAR -> base += " §7(Shift + interactuar)";
            case DELIVER -> {
                base += " §7(clic derecho con el ítem)";
                if (cap != null && mid.equals(cap.getTrustMentor())) {
                    base += " §8[" + cap.getTrustProgress() + "/" + s.required() + "]";
                }
            }
            case HUNT -> {
                if (cap != null && mid.equals(cap.getTrustMentor())) {
                    base += " §8[" + cap.getTrustProgress() + "/" + s.required() + "]";
                }
            }
        }
        return base;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
