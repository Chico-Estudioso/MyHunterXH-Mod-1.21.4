package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.PhoneActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** El mostrador del Coliseo del Cielo: contra quién toca, pelear y volver a donde se estaba. */
public class ColiseumScreen extends NenScreen {

    private static final int W = 400, H = 200;

    private final ColiseumPanel panel = new ColiseumPanel(this);

    public ColiseumScreen() { super(ColiseumPanel.tr("name")); }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        frame(g, left(), top(), W, H, this.title, closeLabel(), mouseX, mouseY);
        INenCapability cap = ClientNenData.localPlayer();
        if (cap != null) {
            int ty = panel.draw(g, cap, left() + 8, top() + HEAD, W - 16, H - HEAD - 8, mouseX, mouseY);
            lines(g, ColiseumPanel.tr("rules"), left() + 20 + ColiseumPanel.STAGE_W, ty, W - 28 - ColiseumPanel.STAGE_W, 3, DIM);
        }
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    protected List<Act> acts() {
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) return List.of();
        int x = left() + 20 + ColiseumPanel.STAGE_W, w = W - 28 - ColiseumPanel.STAGE_W, y = top() + H - 27, rest = (cap.getSparCooldownTicks() + 19) / 20;
        Act fight = new Act(rest > 0 ? ColiseumPanel.tr("rest", rest) : ColiseumPanel.tr("fight"), x, y, w, 19, rest == 0 && !ColiseumPanel.isTop(cap), () -> send("fight"));
        if (cap.coliseum().back() == null) return List.of(fight);
        return List.of(new Act(fight.label(), x, y, (w - 4) / 2, 19, fight.active(), fight.run()),
                new Act(ColiseumPanel.tr("back"), x + (w + 4) / 2, y, (w - 4) / 2, 19, true, () -> send("back")));
    }

    private void send(String what) {
        PacketDistributor.sendToServer(new PhoneActionPacket("coliseum:" + what));
        onClose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        return press(mx, my) || super.mouseClicked(mx, my, button);
    }
}
