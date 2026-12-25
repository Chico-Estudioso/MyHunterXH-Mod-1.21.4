package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.network.OpenStoryChoicePacket;
import com.myhunterxh.network.StoryAnswerPacket;
import com.myhunterxh.story.StoryChoices;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Pregunta de la historia: quien habla, en 3D; su frase, que se va escribiendo; y las opciones, cada una con su
 * consecuencia debajo. Se elige con el ratón o con las teclas 1-4.
 */
public class StoryChoiceScreen extends NenScreen {

    private static final int W = 312;
    private static final int H = 226;
    private static final int PAD = 8;
    private static final int PORTRAIT_W = 86;
    private static final int LINE = 10;
    private static final int DETAIL_LINES = 2;
    private static final int MS_PER_LETTER = 22;

    private static final int CELL = 0xFF1A1622;
    private static final int CELL_HOVER = 0xFF2A2440;
    private static final int BORDER = 0xFFB8860B;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFE4E4EE;
    private static final int DIM = 0xFF9A9AAC;

    /** Una opción ya colocada: su caja y las líneas de su consecuencia. */
    private record Row(int y, int h, List<FormattedCharSequence> detail) {}

    private static final net.minecraft.world.item.ItemStack CANDLE = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHITE_CANDLE);

    private final OpenStoryChoicePacket question;
    private final GuiActor speaker = new GuiActor();
    private final long openedAt = Util.getMillis();
    private List<Row> rows = List.of();
    private boolean answered;

    public StoryChoiceScreen(OpenStoryChoicePacket question) {
        super(Component.literal(question.speaker()));
        this.question = question;
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }

    /** Las opciones se apilan desde abajo; el retrato y la frase ocupan lo que queda. */
    @Override
    protected void init() {
        List<Row> built = new ArrayList<>();
        int y = top() + H - PAD;
        for (int i = question.labels().size() - 1; i >= 0; i--) {
            List<FormattedCharSequence> detail = wrap(question.details().get(i), W - PAD * 2 - 24, DETAIL_LINES);
            int h = 16 + detail.size() * LINE;
            y -= h;
            built.add(0, new Row(y, h, detail));
            y -= 3;
        }
        rows = built;
    }

    /** Parte un texto en líneas y, si no cabe, lo corta con puntos suspensivos. */
    private List<FormattedCharSequence> wrap(Component text, int width, int max) {
        if (text.getString().isEmpty()) return List.of();
        List<FormattedText> lines = this.font.getSplitter().splitLines(text, width, text.getStyle());
        List<FormattedCharSequence> out = new ArrayList<>();
        for (int i = 0; i < Math.min(max, lines.size()); i++) {
            FormattedText line = lines.get(i);
            if (i == max - 1 && lines.size() > max) line = FormattedText.of(line.getString().stripTrailing() + "…");
            out.add(Language.getInstance().getVisualOrder(line));
        }
        return out;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top();
        NenUI.cardPanel(g, l, t, W, H);
        g.drawCenteredString(this.font, question.speaker(), l + W / 2, t + 6, GOLD);
        drawBackChip(g, l + 6, t + 3, mouseX, mouseY, "Cerrar");

        int bottom = (rows.isEmpty() ? t + H - PAD : rows.get(0).y()) - 6;
        int px = l + PAD, py = t + 26;
        g.fill(px, py, px + PORTRAIT_W, bottom, 0xFF0E1120);
        g.fillGradient(px, py + (bottom - py) / 2, px + PORTRAIT_W, bottom, 0x00B8860B, 0x50B8860B);
        g.fill(px, bottom - 1, px + PORTRAIT_W, bottom, BORDER);
        if (question.entity().isEmpty()) candle(g, px + PORTRAIT_W / 2, (py + bottom) / 2);
        else speaker.render(g, question.entity(), px, py + 2, px + PORTRAIT_W, bottom - 2, mouseX, mouseY);

        int tx = px + PORTRAIT_W + 10;
        int letters = (int) ((Util.getMillis() - openedAt) / MS_PER_LETTER);
        String said = question.text().substring(0, Math.min(letters, question.text().length()));
        int y = py + 4;
        for (FormattedCharSequence line : this.font.split(Component.literal(said), l + W - PAD - tx)) {
            g.drawString(this.font, line, tx, y, TEXT, false);
            y += LINE;
        }

        for (int i = 0; i < rows.size(); i++) renderRow(g, i, mouseX, mouseY);
    }

    /** A quien no se le ha visto nunca la cara: una vela de su hoguera, que se mece. */
    private void candle(GuiGraphics g, int x, int y) {
        double breath = Math.sin(Util.getMillis() / 420.0), size = 3.2 + breath * 0.06;
        for (int r = 5; r > 0; r--) NenUI.disc(g, x, y, (int) (r * 6 + breath * 2), 0x10FFB84A);
        g.pose().pushPose();
        g.pose().translate(x, y, 60);
        g.pose().scale((float) size, (float) size, 1);
        g.renderItem(CANDLE, -8, -8);
        g.pose().popPose();
    }

    private void renderRow(GuiGraphics g, int i, int mouseX, int mouseY) {
        Row row = rows.get(i);
        int x = left() + PAD, w = W - PAD * 2;
        boolean hover = inRow(row, mouseX, mouseY);
        g.fill(x, row.y(), x + w, row.y() + row.h(), hover ? CELL_HOVER : CELL);
        g.fill(x, row.y(), x + 2, row.y() + row.h(), hover ? GOLD : BORDER);
        g.drawString(this.font, String.valueOf(i + 1), x + 8, row.y() + 4, hover ? GOLD : DIM, false);
        g.drawString(this.font, question.labels().get(i), x + 20, row.y() + 4, hover ? GOLD : TEXT, false);
        for (int n = 0; n < row.detail().size(); n++) {
            g.drawString(this.font, row.detail().get(n), x + 20, row.y() + 14 + n * LINE, DIM, false);
        }
    }

    private boolean inRow(Row row, double mx, double my) {
        int x = left() + PAD;
        return mx >= x && mx < x + W - PAD * 2 && my >= row.y() && my < row.y() + row.h();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, "Cerrar")) {
            onClose();
            return true;
        }
        for (int i = 0; i < rows.size(); i++) {
            if (inRow(rows.get(i), mx, my)) {
                answer(i);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        int i = key - GLFW.GLFW_KEY_1;
        if (i >= 0 && i < rows.size()) {
            answer(i);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    private void answer(int index) {
        if (!answered) {
            answered = true;
            PacketDistributor.sendToServer(new StoryAnswerPacket(question.ticket(), index));
        }
        super.onClose();
    }

    /** Cerrar también es una respuesta: el servidor decide qué significa. */
    @Override
    public void onClose() {
        answer(StoryChoices.CLOSED);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
