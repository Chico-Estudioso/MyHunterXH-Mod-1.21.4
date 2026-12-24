package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.NenType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * La Copa te dice qué eres. El hexágono de los seis tipos gira alrededor de tu personaje y se va parando hasta que el tuyo
 * queda arriba; entonces se enciende, y contigo la columna de tu aura.
 */
public class NenRevealScreen extends NenScreen {

    private static final int STOP = 60;
    private static final int R = 74;

    private final NenType type;
    private int ticks;
    private Button next;

    public NenRevealScreen(NenType type) {
        super(Component.translatable("screen.myhunterxh.nen_reveal"));
        this.type = type;
    }

    @Override
    protected void init() {
        next = addRenderableWidget(Button.builder(Component.translatable("screen.myhunterxh.nen_reveal.next"), b -> onClose())
                .bounds(this.width / 2 - 60, this.height - 24, 120, 18).build());
        next.visible = ticks > STOP;
    }

    @Override
    public void tick() {
        ticks++;
        next.visible = ticks > STOP;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        float time = ticks + partial;
        int cx = this.width / 2, cy = this.height / 2 - 26, color = 0xFF000000 | type.getColor();
        boolean known = ticks > STOP;
        float lit = Math.max(0, Math.min(1, (time - STOP) / 14)), spin = Math.min(1, time / STOP);

        // Tu aura, que solo toma color al final.
        int aura = NenUI.lerp(0xFFCFCFE0, color, lit);
        g.fillGradient(cx - 34, 0, cx + 34, cy + 66, NenUI.withAlpha(aura, 0), NenUI.withAlpha(aura, 0x30 + (int) (0x60 * lit)));
        g.fillGradient(0, this.height / 2, this.width, this.height, NenUI.withAlpha(color, 0), NenUI.withAlpha(color, (int) (0x48 * lit)));
        NenUI.glow(g, cx, cy, 46 + (int) (12 * lit), aura, 60 + (int) (50 * lit), 8);

        // Va frenando: da dos vueltas y se para con el tuyo arriba.
        List<NenType> ring = NenType.hexagon();
        double rest = 1 - spin, angle = -Math.PI / 2 - Math.PI / 3 * ring.indexOf(type) + rest * rest * Math.PI * 4;
        int px = 0, py = 0;
        for (int i = 0; i <= 6; i++) {
            double a = angle + Math.PI / 3 * i;
            int x = cx + (int) Math.round(Math.cos(a) * R * 1.35), y = cy + (int) Math.round(Math.sin(a) * R);
            if (i > 0) NenUI.line(g, px, py, x, y, 0x60FFD23C);
            px = x;
            py = y;
        }
        NenUI.playerIn(g, cx - 40, cy - 52, cx + 40, cy + 56, 44, mouseX, mouseY);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        for (int i = 0; i < 6; i++) {
            NenType one = ring.get(i);
            double a = angle + Math.PI / 3 * i;
            int x = cx + (int) Math.round(Math.cos(a) * R * 1.35), y = cy + (int) Math.round(Math.sin(a) * R);
            boolean mine = known && one == type;
            int c = 0xFF000000 | one.getColor(), shown = known && !mine ? NenUI.lerp(c, 0xFF1A1A24, lit * 0.75F) : c;
            if (mine) NenUI.glow(g, x, y, 20, c, 120, 6);
            NenUI.disc(g, x, y, mine ? 10 : 6, shown);
            NenUI.ring(g, x, y, mine ? 12 : 7, 1, mine ? GOLD : 0x80FFFFFF);
        }
        g.pose().popPose();

        if (known) {
            Component name = Component.translatable("nen.myhunterxh.type." + type.getSerialName());
            g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.nen_reveal.is"), cx, cy + 84, DIM);
            g.pose().pushPose();
            g.pose().translate(cx, cy + 96, 0);
            g.pose().scale(2, 2, 1);
            g.drawString(this.font, name, -this.font.width(name) / 2, 0, color, true);
            g.pose().popPose();
            int y = cy + 117;
            for (var line : this.font.split(Component.literal(type.getFlavor()), 360)) {
                g.drawCenteredString(this.font, line, cx, y, TEXT);
                y += 10;
            }
        } else {
            g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.nen_reveal.wait"), cx, cy + 92, DIM);
        }
        super.render(g, mouseX, mouseY, partial);
    }
}
