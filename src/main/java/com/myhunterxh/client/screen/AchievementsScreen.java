package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.NenAchievements;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Logros de Nen, en dos columnas: cada uno con su medalla, lo que pide, por dónde vas y lo que da. */
public class AchievementsScreen extends NenScreen {

    private static final int W = 440;
    private static final int ROW = 30;
    private static final NenAchievements[] ALL = NenAchievements.values();
    private static final int ROWS = (ALL.length + 1) / 2;
    private static final int H = 48 + ROWS * ROW;

    public AchievementsScreen() {
        super(Component.translatable("screen.myhunterxh.card.open_achievements"));
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }

    private static ItemStack icon(NenAchievements a) {
        return new ItemStack(switch (a) {
            case NIVEL_10, NIVEL_25, NIVEL_50 -> ModItems.HUNTER_CARD.get();
            case REN_30, REN_60 -> ModItems.AURA_GEM.get();
            case SPAR_5, SPAR_25 -> Items.IRON_SWORD;
            case MEDIT_500, MEDIT_2000 -> ModItems.NEN_ESSENCE.get();
            case HATSU_3 -> ModItems.NEN_BOOK.get();
            case CONTRATOS_10 -> Items.PAPER;
        });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        int l = left(), t = top(), w = (W - 22) / 2;
        frame(g, l, t, W, H, this.title, closeLabel(), mouseX, mouseY);
        INenCapability cap = ClientNenData.localPlayer();
        int done = cap == null ? 0 : (int) java.util.Arrays.stream(ALL).filter(a -> cap.isAchievementCompleted(a.id)).count();
        String count = done + " / " + ALL.length;
        g.drawString(this.font, count, l + W - 10 - this.font.width(count), t + 25, GOLD, false);
        bar(g, l + 8, t + 26, W - 30 - this.font.width(count), 5, done / (float) ALL.length, GOLD);
        for (int i = 0; i < ALL.length; i++) one(g, ALL[i], cap, l + 8 + i / ROWS * (w + 6), t + 39 + i % ROWS * ROW, w, ROW - 3);
        super.render(g, mouseX, mouseY, partial);
    }

    private void one(GuiGraphics g, NenAchievements a, INenCapability cap, int x, int y, int w, int h) {
        boolean done = cap != null && cap.isAchievementCompleted(a.id);
        int value = cap == null ? 0 : a.progress(cap);
        cell(g, x, y, w, h, done, false, done ? GOLD : EDGE);
        NenUI.disc(g, x + 17, y + h / 2, 11, done ? 0xFF4A3A10 : 0xFF14141C);
        if (done) NenUI.ring(g, x + 17, y + h / 2, 12, 1, GOLD);
        item(g, icon(a), x + 9, y + h / 2 - 8, 16);
        if (!done) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            NenUI.disc(g, x + 17, y + h / 2, 11, 0x90101018);
            g.pose().popPose();
        }
        String xp = "+" + a.xpReward + " XP", count = done ? "✔" : a.format(value) + "/" + a.format(a.threshold);
        int right = x + w - 5;
        g.drawString(this.font, xp, right - this.font.width(xp), y + 4, done ? GOOD : GOLD, false);
        g.drawString(this.font, count, right - this.font.width(count), y + 14, done ? GOOD : DIM, false);
        int room = right - Math.max(this.font.width(xp), this.font.width(count)) - 6 - (x + 33);
        NenUI.fitText(g, this.font, Component.literal(a.title), x + 33, y + 4, room, done ? GOLD : TEXT);
        NenUI.fitText(g, this.font, Component.literal(a.description), x + 33, y + 14, room, DIM);
        if (!done) bar(g, x + 33, y + h - 3, w - 38, 2, value / (float) a.threshold, GOLD);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }
}
