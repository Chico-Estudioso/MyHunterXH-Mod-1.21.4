package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.BuyItemPacket;
import com.myhunterxh.network.SellItemPacket;
import com.myhunterxh.shop.ShopCatalog;
import com.myhunterxh.shop.ShopEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Tienda de NPCs con pestañas COMPRAR / VENDER. En compra, los artículos bloqueados se muestran en gris con su requisito
 * de reputación; el precio baja con la reputación. En venta, se listan coleccionables y botín que el jugador puede cambiar
 * por Jenny. La lista se desplaza con la rueda: la ventana nunca es más alta que la pantalla.
 */
public class ShopScreen extends NenScreen {

    private static final int W = 300;
    private static final int ROW_H = 20;
    private static final int LIST_TOP = 58;
    private static final int FOOT = 28;

    private final String vendorId;
    private boolean sellMode = false;
    private int scroll;

    public ShopScreen(String vendorId) {
        super(Component.literal("Mercado Ambulante"));
        this.vendorId = vendorId;
    }

    private List<ShopEntry> entries() {
        return sellMode ? ShopCatalog.sellListFor(vendorId) : ShopCatalog.forVendor(vendorId);
    }

    /** Filas que caben: todas si hay sitio. */
    private int rows() {
        return Math.max(1, Math.min(entries().size(), (height - 12 - LIST_TOP - FOOT) / ROW_H));
    }
    private int panelH() { return LIST_TOP + rows() * ROW_H + FOOT; }
    private int left() { return (width - W) / 2; }
    private int top() { return (height - panelH()) / 2; }

    @Override
    protected void init() {
        INenCapability cap = ClientNenData.localPlayer();
        Player player = Minecraft.getInstance().player;
        int left = left(), top = top();

        tab(Component.translatable("shop.myhunterxh.buy"), left + 8, false);
        tab(Component.translatable("shop.myhunterxh.sell"), left + 92, true);

        List<ShopEntry> list = entries();
        scroll = Math.max(0, Math.min(scroll, list.size() - rows()));
        for (int row = 0; row < rows() && scroll + row < list.size(); row++) {
            int slot = scroll + row;
            ShopEntry entry = list.get(slot);
            Component label;
            boolean active;
            if (sellMode) {
                label = Component.literal("+" + entry.basePriceJenny() + " J");
                active = player != null && player.getInventory().countItem(entry.stack().getItem()) >= entry.stack().getCount();
            } else {
                boolean unlocked = cap == null || ShopCatalog.isUnlocked(vendorId, entry, cap);
                int price = cap == null ? entry.basePriceJenny() : entry.finalPrice(cap.getReputationAssociation());
                label = Component.literal(unlocked ? price + " J" : "Rep. " + entry.minRepAssoc());
                active = unlocked && cap != null && cap.getJenny() >= price;
            }
            Button button = Button.builder(label, b -> {
                PacketDistributor.sendToServer(sellMode ? new SellItemPacket(vendorId, slot) : new BuyItemPacket(vendorId, slot));
                rebuild();
            }).bounds(left + W - 74, top + LIST_TOP + row * ROW_H + 1, 64, ROW_H - 3).build();
            button.active = active;
            addRenderableWidget(button);
        }
        addRenderableWidget(Button.builder(Component.translatable("bank.myhunterxh.close"), b -> onClose())
                .bounds(left + W / 2 - 35, top + panelH() - 21, 70, 16).build());
    }

    private void tab(Component label, int x, boolean sell) {
        Button b = Button.builder(label, btn -> {
            sellMode = sell;
            scroll = 0;
            rebuildWidgets();
        }).bounds(x, top() + 22, 80, 16).build();
        b.active = sellMode != sell;
        addRenderableWidget(b);
    }

    /** Reabre la pantalla en el mismo sitio para refrescar saldos y cantidades tras operar. */
    private void rebuild() {
        ShopScreen next = new ShopScreen(vendorId);
        next.sellMode = this.sellMode;
        next.scroll = this.scroll;
        Minecraft.getInstance().setScreen(next);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int before = scroll;
        scroll = Math.max(0, Math.min(entries().size() - rows(), scroll - (int) Math.signum(dy)));
        if (scroll != before) rebuildWidgets();
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        int left = left(), top = top(), right = left + W, bottom = top + panelH();

        NenUI.screenPanel(g, left, top, W, panelH(), NenUI.GOLD_DARK);
        NenUI.headerBanner(g, left + 1, top + 1, W - 2, 18);
        g.drawCenteredString(font, "✦ Mercado Ambulante ✦", width / 2, top + 6, NenUI.GOLD);

        INenCapability cap = ClientNenData.localPlayer();
        int jenny = cap != null ? cap.getJenny() : 0;
        int rep = cap != null ? cap.getReputationAssociation() : 0;
        g.drawString(font, "Jenny: §e" + jenny + "  §7Reputación: " + rep, left + 8, top + 43, 0xFFCCCCCC, false);
        g.fill(left + 4, top + LIST_TOP - 3, right - 4, top + LIST_TOP - 2, NenUI.GOLD_DARK);

        Player player = Minecraft.getInstance().player;
        List<ShopEntry> list = entries();
        ShopEntry pointed = null;
        for (int row = 0; row < rows() && scroll + row < list.size(); row++) {
            ShopEntry entry = list.get(scroll + row);
            int y = top + LIST_TOP + row * ROW_H;
            if (row % 2 == 0) g.fill(left + 4, y, right - 78, y + ROW_H, NenUI.withAlpha(0xFFFFFF, 0x0C));
            g.renderItem(entry.stack(), left + 6, y + 2);
            String name = entry.stack().getHoverName().getString();
            int color;
            if (sellMode) {
                int have = player == null ? 0 : player.getInventory().countItem(entry.stack().getItem());
                name += " §7(tienes " + have + ")";
                color = have >= entry.stack().getCount() ? 0xFFEEEEEE : 0xFF777777;
            } else {
                if (entry.stack().getCount() > 1) name += " x" + entry.stack().getCount();
                int price = entry.finalPrice(rep);
                boolean unlocked = cap == null || ShopCatalog.isUnlocked(vendorId, entry, cap);
                if (unlocked && price < entry.basePriceJenny()) name += " §a-" + (entry.basePriceJenny() - price);
                color = !unlocked ? 0xFF6A6A78 : jenny >= price ? 0xFFEEEEEE : 0xFFD06060;
            }
            int room = W - 78 - 30;
            if (font.width(name) > room) name = font.plainSubstrByWidth(name, room - font.width("…")) + "…";
            g.drawString(font, name, left + 26, y + 6, color, false);
            if (mouseX >= left + 4 && mouseX < right - 78 && mouseY >= y && mouseY < y + ROW_H) pointed = entry;
        }
        if (list.size() > rows()) {
            int track = rows() * ROW_H, thumb = Math.max(12, track * rows() / list.size());
            int ty = top + LIST_TOP + (track - thumb) * scroll / (list.size() - rows());
            g.fill(right - 5, top + LIST_TOP, right - 3, top + LIST_TOP + track, 0xFF24242E);
            g.fill(right - 5, ty, right - 3, ty + thumb, NenUI.GOLD);
        }
        super.render(g, mouseX, mouseY, partial);
        if (pointed != null) g.renderTooltip(font, pointed.stack(), mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
