package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.gacha.Gacha;
import com.myhunterxh.gacha.GachaPrize;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.GachaRollPacket;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * El Gacha de Nen. Al tirar, la esfera gira cada vez más deprisa, estalla y enseña el premio en grande con el color de lo que
 * vale. Al lado, todo lo que puede salir y con qué probabilidad: la misma lista con la que sortea el servidor.
 */
public class GachaScreen extends NenScreen {

    private static final int W = 440;
    private static final int H = 239;
    private static final int STAGE_W = 220;
    private static final int STAGE_H = H - HEAD - 34;
    /** Lo que dura la tirada antes de enseñar el premio, y lo que se espera si el servidor no contesta. */
    private static final int SPIN = 1500;
    private static final int GIVE_UP = 5000;

    private static GachaPrize.Won won;
    private static long rolledAt;
    private boolean popped = true;
    private List<GachaPrize.Prize> table = List.of();

    public GachaScreen() {
        super(Component.translatable("screen.myhunterxh.gacha.title"));
    }

    /** Lo llama el paquete con el resultado. Se enseña cuando acaba de girar. */
    public static void reveal(GachaPrize.Won result) {
        won = result;
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }

    private static long since() { return Util.getMillis() - rolledAt; }

    private static boolean spinning() {
        return rolledAt > 0 && (since() < SPIN || won == null && since() < GIVE_UP);
    }

    @Override
    protected void init() {
        INenCapability cap = ClientNenData.localPlayer();
        table = cap == null ? List.of() : GachaPrize.table(cap);
    }

    private int tokens() { return this.minecraft.player == null ? 0 : Gacha.tokens(this.minecraft.player); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        int l = left(), t = top();
        frame(g, l, t, W, H, this.title, closeLabel(), mouseX, mouseY);
        machine(g, l + 8, t + HEAD);
        prizes(g, l + STAGE_W + 20, t + HEAD, W - STAGE_W - 28);
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partial);
    }

    private void machine(GuiGraphics g, int x, int y) {
        INenCapability cap = ClientNenData.localPlayer();
        NenType type = cap == null ? NenType.ENHANCER : cap.getNenType();
        boolean spin = spinning(), shown = !spin && won != null;
        if (shown && !popped) {
            popped = true;
            init();
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.2F));
        }
        int color = shown ? won.color() : 0xFF000000 | type.getColor();
        int cx = x + STAGE_W / 2, cy = y + 74;
        stage(g, x, y, STAGE_W, STAGE_H, color);
        double heat = spin ? Math.min(1, since() / (double) SPIN) : 0;
        // Gira cada vez más deprisa: el ángulo va con el cuadrado del tiempo.
        double angle = spin ? since() * 0.004 * (1 + heat * 4) : Util.getMillis() % 6000 / 6000.0 * Math.PI * 2;

        if (shown) {
            float grow = Math.min(1, (since() - SPIN) / 350.0F);
            for (int i = 0; i < 12; i++) {
                double a = Math.PI / 6 * i + angle * 0.3;
                int r = Math.round(30 + 20 * grow);
                NenUI.line(g, cx + (int) (Math.cos(a) * 26), cy + (int) (Math.sin(a) * 26), cx + (int) (Math.cos(a) * r),
                        cy + (int) (Math.sin(a) * r), NenUI.withAlpha(color, 0x70));
            }
            NenUI.glow(g, cx, cy, 44, color, 90, 8);
            showcase(g, won.icon(), cx, cy, Math.max(4, Math.round(72 * grow)), color);
            g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.gacha.won"), cx, y + 126, DIM);
            int tw = Math.min(STAGE_W - 12, this.font.width(won.label()));
            NenUI.fitText(g, this.font, won.label(), cx - tw / 2, y + 139, STAGE_W - 12, color);
        } else {
            int shake = spin ? (int) Math.round(Math.sin(since() * 0.09) * heat * 4) : 0, ox = cx + shake;
            NenUI.glow(g, ox, cy, 40 + (int) (heat * 16), type.getColor(), 80 + (int) (heat * 90), 8);
            NenUI.orbGauge(g, ox, cy, 34, 1, NenUI.auraGradient(type), 0xFF14141F);
            NenUI.disc(g, ox - 11, cy - 13, 6, 0x60FFFFFF);
            for (int i = 0; i < 6; i++) {
                double a = angle + Math.PI / 3 * i;
                int px = ox + (int) Math.round(Math.cos(a) * (48 - heat * 14)), py = cy + (int) Math.round(Math.sin(a) * (48 - heat * 14));
                int c = 0xFF000000 | NenType.hexagon().get(i).getColor();
                NenUI.glow(g, px, py, 6, c, 80, 3);
                NenUI.disc(g, px, py, 3, c);
            }
            if (spin && heat > 0.88) g.fill(x, y, x + STAGE_W, y + STAGE_H, NenUI.withAlpha(0xFFFFFF, (int) ((heat - 0.88) * 1800)));
            Component hint = Component.translatable("screen.myhunterxh.gacha." + (spin ? "rolling" : "idle"));
            int room = Math.min(STAGE_W - 12, this.font.width(hint));
            NenUI.fitText(g, this.font, hint, cx - room / 2, y + 139, room, DIM);
        }
        Component tokens = Component.translatable("screen.myhunterxh.gacha.tokens", tokens());
        g.drawCenteredString(this.font, tokens, cx, y + STAGE_H - 16, tokens() > 0 ? GOLD : BAD);
    }

    /** Todo lo que puede salir, con su probabilidad. */
    private void prizes(GuiGraphics g, int x, int y, int w) {
        g.drawString(this.font, Component.translatable("screen.myhunterxh.gacha.prizes"), x, y + 1, GOLD, false);
        int total = 0;
        for (GachaPrize.Prize p : table) total += p.weight();
        int ty = y + 14;
        for (GachaPrize.Prize p : table) {
            cell(g, x, ty, w, 17, false, false, p.color());
            item(g, p.icon(), x + 6, ty + 2, 13);
            NenUI.fitText(g, this.font, p.name(), x + 24, ty + 5, w - 60, TEXT);
            String odds = String.format("%.0f %%", 100.0 * p.weight() / total);
            g.drawString(this.font, odds, x + w - 4 - this.font.width(odds), ty + 5, p.color(), false);
            ty += 19;
        }
    }

    @Override
    protected List<Act> acts() {
        boolean can = tokens() >= Gacha.ROLL_COST && !spinning();
        return List.of(new Act(Component.translatable("screen.myhunterxh.gacha." + (tokens() > 0 ? "roll" : "none")),
                left() + 8, top() + H - 28, STAGE_W, 20, can, () -> {
            won = null;
            popped = false;
            rolledAt = Util.getMillis();
            PacketDistributor.sendToServer(new GachaRollPacket());
        }));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        return press(mx, my) || super.mouseClicked(mx, my, button);
    }

    @Override
    public void removed() {
        // El premio de ayer no se vuelve a enseñar al abrirla otra vez.
        won = null;
        rolledAt = 0;
    }
}
