package com.myhunterxh.client.screen;

import com.myhunterxh.boss.Bosses;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nameless.Burden;
import com.myhunterxh.nameless.Favor;
import com.myhunterxh.nameless.Row;
import com.myhunterxh.network.NamelessActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Entre dos jefes de la Fila: quién viene ahora y tres favores para elegir uno. */
public class FavorScreen extends NenScreen {

    private static final int W = 440, H = 232, CARD_H = 122;

    private final GuiActor next = new GuiActor();
    private final CompoundTag row;
    private final List<Favor> offer = new ArrayList<>();
    private int wait;
    private boolean leaving;

    public FavorScreen() {
        super(Component.translatable("nameless.myhunterxh.favor"));
        this.row = ClientNenData.nameless().getCompound("row");
        for (Tag t : row.getList("offer", Tag.TAG_STRING)) {
            Favor f = Favor.byId(t.getAsString());
            if (f != null) offer.add(f);
        }
        this.wait = row.getInt("wait");
    }

    private static Component tr(String key, Object... args) { return Component.translatable("nameless.myhunterxh." + key, args); }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int cardW() { return (W - 16 - 2 * 6) / Math.max(1, offer.size()); }
    private int cardX(int i) { return left() + 8 + i * (cardW() + 6); }
    private int cardY() { return top() + HEAD + 70; }

    @Override
    public void tick() {
        wait--;
        // El servidor ya ha elegido por su cuenta, o esto se ha quedado abierto sin Fila.
        if (offer.isEmpty() || wait < -20) onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        int l = left(), t = top();
        Row.Mode mode = Row.Mode.byId(row.getString("mode"));
        frame(g, l, t, W, H, mode == null ? this.title : mode.label(), tr(leaving ? "row.sure" : "row.leave").getString(), mouseX, mouseY);

        // Lo que viene.
        String boss = row.getString("next");
        int color = 0xE0263C, x = l + 8, y = t + HEAD, w = W - 16;
        stage(g, x, y, w, 62, color);
        if (!boss.isEmpty() && Bosses.byId(boss) != null) {
            next.render(g, boss, x + w - 74, y + 2, x + w - 14, y + 61, mouseX, mouseY);
            g.drawString(this.font, tr("row.next"), x + 8, y + 8, DIM, false);
            g.drawString(this.font, Bosses.byId(boss).type().get().getDescription(), x + 8, y + 20, GOLD, false);
            Burden burden = Burden.byId(row.getString("burden"));
            if (burden != null) {
                g.drawString(this.font, burden.label(), x + 8, y + 34, BAD, false);
                NenUI.fitText(g, this.font, burden.text(), x + 8, y + 45, w - 90, DIM);
            } else have(g, x + 8, y + 36, w - 90);
        } else {
            g.drawString(this.font, tr("row.unknown"), x + 8, y + 20, GOLD, false);
            have(g, x + 8, y + 36, w - 90);
        }
        Component so = tr("row.so_far", row.getInt("beaten"), Row.time(row.getInt("ticks")));
        g.drawString(this.font, so, x + w - 84 - this.font.width(so), y + 8, TEXT, false);

        for (int i = 0; i < offer.size(); i++) card(g, i, mouseX, mouseY);
        int left = Math.max(0, wait / 20);
        Component pick = tr("favor.pick", left);
        g.drawCenteredString(this.font, pick, l + W / 2, t + H - 13, left <= 10 ? BAD : DIM);
        super.render(g, mouseX, mouseY, partial);
    }

    /** Los favores que ya lleva, en una línea. */
    private void have(GuiGraphics g, int x, int y, int w) {
        CompoundTag favors = row.getCompound("favors");
        int at = x;
        for (Favor f : Favor.values()) {
            int n = favors.getInt(f.id);
            if (n == 0) continue;
            Component name = Component.empty().append(f.label()).append(n > 1 ? " ×" + n : "");
            int need = this.font.width(name) + 12;
            if (at + need > x + w) {
                at = x;
                y += 11;
            }
            NenUI.disc(g, at + 3, y + 4, 2, 0xFF000000 | f.color);
            g.drawString(this.font, name, at + 8, y, DIM, false);
            at += need;
        }
    }

    private void card(GuiGraphics g, int i, int mouseX, int mouseY) {
        Favor f = offer.get(i);
        int x = cardX(i), y = cardY(), w = cardW();
        boolean hover = hit(mouseX, mouseY, x, y, w, CARD_H);
        g.fill(x, y, x + w, y + CARD_H, hover ? CELL_ON : CELL);
        g.fill(x, y, x + w, y + 2, 0xFF000000 | f.color);
        g.fillGradient(x, y + 2, x + w, y + 60, NenUI.withAlpha(f.color, hover ? 0x60 : 0x38), f.color & 0xFFFFFF);
        int cx = x + w / 2, cy = y + 32;
        float time = net.minecraft.Util.getMillis() % 100_000 / 1000.0F;
        NenUI.glow(g, cx, cy, hover ? 22 : 18, f.color, 110, 6);
        // Un punto por cada vez que se puede coger; encendidos, los que ya se llevan y el que se cogería.
        int have = row.getCompound("favors").getInt(f.id);
        NenUI.disc(g, cx, cy, 8 + (int) (1.5 * Math.sin(time * 2 + i)), 0xFF000000 | NenUI.lerp(0xFF000000 | f.color, 0xFFFFFFFF, 0.35F));
        NenUI.ring(g, cx, cy, 14, 1, 0xFF000000 | f.color);
        for (int k = 0; k < f.most; k++) {
            int px = cx - (f.most - 1) * 4 + k * 8;
            NenUI.disc(g, px, y + 56, 2, k < have ? GOLD : k == have ? 0xFFFFFFFF : 0xFF3A3648);
        }
        int tw = Math.min(w - 10, this.font.width(f.label()));
        NenUI.fitText(g, this.font, f.label(), cx - tw / 2, y + 64, w - 10, hover ? GOLD : TEXT);
        lines(g, f.text(), x + 7, y + 78, w - 14, 4, DIM);
        g.drawString(this.font, "" + (i + 1), x + 5, y + 6, OFF, false);
    }

    private void take(int i) {
        if (i < 0 || i >= offer.size()) return;
        click();
        PacketDistributor.sendToServer(new NamelessActionPacket("favor:" + offer.get(i).id));
        super.onClose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, tr(leaving ? "row.sure" : "row.leave").getString())) {
            click();
            if (leaving) {
                PacketDistributor.sendToServer(new NamelessActionPacket("giveup"));
                super.onClose();
            }
            leaving = !leaving;
            return true;
        }
        for (int i = 0; i < offer.size(); i++) {
            if (hit(mx, my, cardX(i), cardY(), cardW(), CARD_H)) {
                take(i);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= GLFW.GLFW_KEY_1 && key < GLFW.GLFW_KEY_1 + offer.size()) {
            take(key - GLFW.GLFW_KEY_1);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
