package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.BankActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** El banco: a un lado lo que tienes en la cuenta y al otro las monedas que llevas encima. */
public class BankScreen extends NenScreen {

    private static final int W = 380;
    private static final int H = 209;
    private static final int HALF = (W - 24) / 2;
    private static final int[] TAKE = {1, 5, 10, 50};
    private static final int COIN = 0xFFFFC94A;

    public BankScreen() {
        super(Component.translatable("screen.myhunterxh.bank.title"));
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }

    private static int account() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? 0 : cap.getJenny();
    }

    private int coins() {
        return this.minecraft.player == null ? 0 : this.minecraft.player.getInventory().countItem(ModItems.JENNY.get());
    }

    private static int value() { return NenConfig.COMMON.bankCoinValue.get(); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        int l = left(), t = top();
        frame(g, l, t, W, H, this.title, closeLabel(), mouseX, mouseY);
        side(g, l + 8, Component.translatable("screen.myhunterxh.bank.account"), account(),
                Component.translatable("screen.myhunterxh.bank.worth", account() / value()), GOLD, Math.min(9, 1 + account() / 2000));
        side(g, l + 16 + HALF, Component.translatable("screen.myhunterxh.bank.coins"), coins(),
                Component.translatable("screen.myhunterxh.bank.total", String.format("%,d", coins() * value())), COIN, Math.min(9, coins()));
        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.bank.rate", value()), l + W / 2, t + H - 14, DIM);
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partial);
    }

    /** Un montón de monedas tan alto como lo que hay, la cifra en grande y a cuánto equivale. */
    private void side(GuiGraphics g, int x, Component name, int amount, Component under, int color, int pile) {
        int y = top() + HEAD;
        stage(g, x, y, HALF, 116, color);
        ItemStack coin = new ItemStack(ModItems.JENNY.get());
        NenUI.glow(g, x + HALF / 2, y + 40, 26, color, 60, 5);
        for (int i = 0; i < pile; i++) {
            // De tres en tres: 5, 3 y 1 por fila, para que parezca un montón y no una columna.
            int row = i < 5 ? 0 : i < 8 ? 1 : 2, first = row == 0 ? 0 : row == 1 ? 5 : 8, wide = 5 - row * 2;
            g.pose().pushPose();
            g.pose().translate(0, 0, i * 2);
            item(g, coin, x + HALF / 2 - wide * 9 + (i - first) * 18 - 5, y + 46 - row * 14, 28);
            g.pose().popPose();
        }
        g.drawCenteredString(this.font, name, x + HALF / 2, y + 6, DIM);
        String text = String.format("%,d", amount);
        float scale = Math.min(2, (HALF - 12) / (float) this.font.width(text));
        g.pose().pushPose();
        g.pose().translate(x + HALF / 2.0F - this.font.width(text) * scale / 2, y + 80, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(this.font, text, 0, 0, color, false);
        g.pose().popPose();
        g.drawCenteredString(this.font, under, x + HALF / 2, y + 102, DIM);
    }

    @Override
    protected List<Act> acts() {
        List<Act> out = new ArrayList<>();
        int y = top() + HEAD + 122, x = left() + 8, each = (HALF + GAP) / TAKE.length;
        for (int i = 0; i < TAKE.length; i++) {
            int n = TAKE[i];
            out.add(new Act(Component.translatable("screen.myhunterxh.bank.take", n), x + i * each, y + 14, each - GAP, 18,
                    account() >= n * value(), () -> PacketDistributor.sendToServer(new BankActionPacket(BankActionPacket.WITHDRAW, n))));
        }
        out.add(new Act(Component.translatable("bank.myhunterxh.deposit_all"), x + HALF + 8, y + 14, HALF, 18, coins() > 0,
                () -> PacketDistributor.sendToServer(new BankActionPacket(BankActionPacket.DEPOSIT_ALL, 0))));
        return out;
    }

    private static final int GAP = 4;

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        return press(mx, my) || super.mouseClicked(mx, my, button);
    }
}
