package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.HatsuIcons;
import com.myhunterxh.client.ui.NenUI;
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
import net.minecraft.util.FormattedCharSequence;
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

    private static final int SIDE = 104;
    private static final int LIST_TOP = 40;
    private static final int ROW_H = 46;
    private static final int FOOT = 50;

    private final NenMentor mentor;
    private final boolean umbrellaUnlocked;
    private final HatsuUmbrellas.Umbrella umbrella;
    private final List<HatsuTechnique> techniques = new ArrayList<>();
    private String notice = "";
    private int scroll;

    private int w() { return Math.min(430, this.width - 12); }
    private int h() { return Math.min(260, this.height - 12); }
    private int left() { return (this.width - w()) / 2; }
    private int top() { return (this.height - h()) / 2; }
    /** Donde empieza la parte derecha, junto al mentor. */
    private int bodyX() { return left() + SIDE + 8; }
    private int bodyW() { return w() - SIDE - 16; }
    private boolean teaching() { return umbrella == null || umbrellaUnlocked; }
    private int rows() { return Math.max(1, Math.min(techniques.size(), (h() - LIST_TOP - FOOT) / ROW_H)); }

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
        String mid = BuiltInRegistries.ENTITY_TYPE.getKey(mentor.getType()).getPath();
        boolean trustEarned = cap != null && cap.hasCompletedTrust(mid);
        int x = bodyX(), y = top() + LIST_TOP, bw = bodyW();

        if (!teaching()) {
            // Aún no ha comenzado: gran botón para desbloquear el Hatsu-paraguas (requiere confianza).
            Button start = Button.builder(
                            Component.literal("✦ Comenzar a aprender: "
                                    + Component.translatable(umbrella.nameKey()).getString() + " ✦"),
                            b -> {
                                PacketDistributor.sendToServer(new StartUmbrellaPacket(mentor.getId()));
                                onClose();
                            })
                    .bounds(x, y, bw, 22).build();
            start.active = trustEarned;
            addRenderableWidget(start);
            if (!trustEarned && notice.isEmpty()) notice = trustNotice(cap, mid);
        } else {
            scroll = Math.max(0, Math.min(scroll, techniques.size() - rows()));
            for (int row = 0; row < rows() && scroll + row < techniques.size(); row++) {
                HatsuTechnique tech = techniques.get(scroll + row);
                boolean learned = cap != null && cap.hasLearnedHatsu(tech.id());
                boolean rankOk = cap != null && tech.rank().canTrain(cap.getHunterRank());
                Button button = Button.builder(
                                Component.literal(learned ? "Aprendida" : "Aprender"),
                                b -> {
                                    PacketDistributor.sendToServer(new LearnHatsuPacket(mentor.getId(), tech.id()));
                                    b.active = false;
                                })
                        .bounds(x + bw - 66, y + row * ROW_H + 3, 62, 15).build();
                button.active = !learned && rankOk;
                addRenderableWidget(button);
            }
        }

        // Secciones de interacción del mentor.
        int fy = top() + h() - 21, third = (bw - 12) / 3;
        addRenderableWidget(Button.builder(Component.literal("Confianza"), b -> notice = trustNotice(cap, mid))
                .bounds(x, fy, third, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Sparring"),
                        b -> notice = "§7Mantén §fShift§7 e interactúa con el mentor para retarlo a un sparring a KO.")
                .bounds(x + third + 6, fy, third, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(x + 2 * (third + 6), fy, third, 16).build());
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int before = scroll;
        scroll = Math.max(0, Math.min(techniques.size() - rows(), scroll - (int) Math.signum(dy)));
        if (scroll != before) rebuildWidgets();
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top(), accent = 0xFF000000 | mentor.getMentorType().getColor();
        NenUI.screenPanel(g, l, t, w(), h(), NenUI.GOLD_DARK);

        // El mentor, de cuerpo entero.
        g.fillGradient(l + 6, t + 6, l + SIDE, t + h() - 6, 0xFF14141C, NenUI.lerp(0xFF101016, accent, 0.28F));
        g.fill(l + 6, t + h() - 7, l + SIDE, t + h() - 6, accent);
        NenUI.entityModel(g, l + 8, t + 14, l + SIDE - 2, t + h() - 14, mouseX, mouseY, mentor);

        int x = bodyX(), bw = bodyW(), y = t + LIST_TOP;
        g.drawString(this.font, mentor.getDisplayName(), x, t + 9, 0xFFFFD700, false);
        Component rank = Component.translatable(mentor.getMentorRank().getTranslationKey());
        g.drawString(this.font, rank, x + bw - this.font.width(rank), t + 9, 0xFF9A9AA8, false);
        if (umbrella != null) {
            g.drawString(this.font, (umbrellaUnlocked ? "Hatsu: " : "Hatsu por desbloquear: ")
                    + Component.translatable(umbrella.nameKey()).getString(), x, t + 22, accent, false);
        }
        g.fill(x, t + 34, x + bw, t + 35, NenUI.GOLD_DARK);

        INenCapability cap = ClientNenData.localPlayer();
        if (teaching()) {
            for (int row = 0; row < rows() && scroll + row < techniques.size(); row++) {
                HatsuTechnique tech = techniques.get(scroll + row);
                int ry = y + row * ROW_H;
                boolean learned = cap != null && cap.hasLearnedHatsu(tech.id());
                boolean rankOk = cap != null && tech.rank().canTrain(cap.getHunterRank());
                g.fill(x, ry, x + bw, ry + ROW_H - 3, 0xFF15151E);
                g.fill(x, ry, x + 2, ry + ROW_H - 3, learned ? 0xFF55D070 : rankOk ? NenUI.GOLD : 0xFF44444E);
                HatsuIcons.draw(g, tech, x + 5, ry + 2);
                g.drawString(this.font, Component.translatable(tech.nameKey()), x + 24, ry + 6,
                        learned ? 0xFF7BE58F : rankOk ? 0xFFFFFFFF : 0xFF888888, false);
                List<FormattedCharSequence> lines = this.font.split(Component.translatable(tech.descKey()), bw - 12);
                for (int i = 0; i < Math.min(2, lines.size()); i++) {
                    g.drawString(this.font, lines.get(i), x + 6, ry + 21 + i * 10, 0xFFA8A8B4, false);
                }
                if (mouseX >= x && mouseX < x + bw - 70 && mouseY >= ry && mouseY < ry + ROW_H - 3) {
                    setTooltipForNextRenderPass(this.font.split(Component.translatable(tech.descKey())
                            .append("\n§6Cuesta " + (int) tech.trainingCost() + " de aura · ")
                            .append(Component.translatable(tech.rank().getTranslationKey())), 220));
                }
            }
            if (techniques.size() > rows()) {
                g.drawString(this.font, "▲▼", x + bw - 14, t + 22, 0xFF8A8A98, false);
            }
        } else {
            g.drawWordWrap(this.font, Component.literal("§7Gánate su confianza y te enseñará su Hatsu."), x, y + 30, bw,
                    0xFFAAAAAA, false);
        }
        if (!notice.isEmpty()) {
            g.drawWordWrap(this.font, Component.literal(notice), x, t + h() - FOOT + 4, bw, 0xFFCCCCCC, false);
        }
        super.render(g, mouseX, mouseY, partialTick);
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
