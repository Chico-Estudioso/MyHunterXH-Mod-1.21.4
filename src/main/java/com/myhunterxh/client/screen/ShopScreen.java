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
 * Tienda de NPCs con pestañas COMPRAR / VENDER. En compra, los artículos bloqueados se muestran
 * en gris con su requisito de reputación; el precio baja con la reputación. En venta, se listan
 * coleccionables/drops del mundo HxH que el jugador puede cambiar por Jenny.
 */
public class ShopScreen extends NenScreen {

    private static final int PANEL_W = 300;
    private static final int PANEL_H = 360;
    private static final int ROW_H   = 20;
    private static final int ROWS_TOP_OFFSET = 60;

    private final String vendorId;
    private boolean sellMode = false;

    public ShopScreen(String vendorId) {
        super(Component.literal("Mercado Ambulante"));
        this.vendorId = vendorId;
    }

    @Override
    protected void init() {
        INenCapability cap = ClientNenData.localPlayer();
        int cx    = width / 2;
        int left  = cx - PANEL_W / 2;
        int top   = height / 2 - PANEL_H / 2;
        int btnX  = left + PANEL_W - 72;

        // Pestañas Comprar / Vender.
        Button buyTab = Button.builder(Component.translatable("shop.myhunterxh.buy"),
                b -> { sellMode = false; rebuildWidgets(); })
                .bounds(left + 8, top + 22, 80, 16).build();
        Button sellTab = Button.builder(Component.translatable("shop.myhunterxh.sell"),
                b -> { sellMode = true; rebuildWidgets(); })
                .bounds(left + 92, top + 22, 80, 16).build();
        buyTab.active = sellMode;
        sellTab.active = !sellMode;
        addRenderableWidget(buyTab);
        addRenderableWidget(sellTab);

        if (!sellMode) {
            List<ShopEntry> catalog = ShopCatalog.forVendor(vendorId);
            for (int i = 0; i < catalog.size(); i++) {
                ShopEntry entry = catalog.get(i);
                int rowY = top + ROWS_TOP_OFFSET + i * ROW_H;
                boolean unlocked  = cap == null || ShopCatalog.isUnlocked(vendorId, entry, cap);
                int price         = cap == null ? entry.basePriceJenny() : entry.finalPrice(cap.getReputationAssociation());
                boolean canAfford = cap != null && cap.getJenny() >= price;

                final int slot = i;
                Button btn = Button.builder(
                        Component.literal(unlocked ? price + "J" : "Bloq."),
                        b -> {
                            PacketDistributor.sendToServer(new BuyItemPacket(vendorId, slot));
                            rebuild();
                        }
                ).bounds(btnX, rowY, 64, ROW_H - 2).build();
                btn.active = unlocked && canAfford;
                addRenderableWidget(btn);
            }
        } else {
            List<ShopEntry> sellList = ShopCatalog.sellListFor(vendorId);
            Player player = Minecraft.getInstance().player;
            for (int i = 0; i < sellList.size(); i++) {
                ShopEntry entry = sellList.get(i);
                int rowY = top + ROWS_TOP_OFFSET + i * ROW_H;
                int have = player == null ? 0 : player.getInventory().countItem(entry.stack().getItem());
                boolean canSell = have >= entry.stack().getCount();

                final int slot = i;
                Button btn = Button.builder(
                        Component.literal("+" + entry.basePriceJenny() + "J"),
                        b -> {
                            PacketDistributor.sendToServer(new SellItemPacket(vendorId, slot));
                            rebuild();
                        }
                ).bounds(btnX, rowY, 64, ROW_H - 2).build();
                btn.active = canSell;
                addRenderableWidget(btn);
            }
        }

        addRenderableWidget(Button.builder(
            Component.translatable("bank.myhunterxh.close"),
            b -> onClose()
        ).bounds(cx - 30, top + PANEL_H - 24, 60, 20).build());
    }

    /** Reabre la pantalla (en la misma pestaña) para refrescar saldos/cantidades tras operar. */
    private void rebuild() {
        ShopScreen next = new ShopScreen(vendorId);
        next.sellMode = this.sellMode;
        Minecraft.getInstance().setScreen(next);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        NenUI.screenBackdrop(g, this.width, this.height);

        int cx     = width / 2;
        int left   = cx - PANEL_W / 2;
        int top    = height / 2 - PANEL_H / 2;
        int right  = left + PANEL_W;

        NenUI.panel(g, left, top, PANEL_W, PANEL_H, NenUI.PANEL_BG, NenUI.GOLD_DARK);
        NenUI.headerBanner(g, left + 1, top + 1, PANEL_W - 2, 20);
        g.drawCenteredString(font, "✦ Mercado Ambulante ✦", cx, top + 7, NenUI.GOLD);

        INenCapability cap   = ClientNenData.localPlayer();
        int jenny    = cap != null ? cap.getJenny()                 : 0;
        int repAssoc = cap != null ? cap.getReputationAssociation() : 0;

        g.drawString(font, "Jenny: §e" + jenny + "  §7Rep: " + repAssoc,
                left + 8, top + 44, 0xFFCCCCCC);
        g.fill(left + 4, top + ROWS_TOP_OFFSET - 4, right - 4, top + ROWS_TOP_OFFSET - 3, NenUI.GOLD_DARK);

        Player player = Minecraft.getInstance().player;

        if (!sellMode) {
            List<ShopEntry> catalog = ShopCatalog.forVendor(vendorId);
            for (int i = 0; i < catalog.size(); i++) {
                ShopEntry entry = catalog.get(i);
                int rowY = top + ROWS_TOP_OFFSET + i * ROW_H;
                boolean unlocked  = cap == null || ShopCatalog.isUnlocked(vendorId, entry, cap);
                int price         = entry.finalPrice(repAssoc);
                boolean canAfford = jenny >= price;
                boolean discounted = price < entry.basePriceJenny();

                if (i % 2 == 0) g.fill(left + 4, rowY, right - 70, rowY + ROW_H, NenUI.withAlpha(0xFFFFFF, 0x0A));

                int textColor;
                String label;
                if (!unlocked) {
                    label     = "§7[Rep. " + entry.minRepAssoc() + "] "
                                + entry.stack().getHoverName().getString() + " x" + entry.stack().getCount();
                    textColor = 0xFF555566;
                } else {
                    label     = entry.stack().getHoverName().getString() + " x" + entry.stack().getCount()
                                + (discounted ? " §a(-" + (entry.basePriceJenny() - price) + "J)" : "");
                    textColor = canAfford ? 0xFFEEEEEE : 0xFFAA4444;
                }
                g.drawString(font, label, left + 10, rowY + 6, textColor);
            }
        } else {
            List<ShopEntry> sellList = ShopCatalog.sellListFor(vendorId);
            for (int i = 0; i < sellList.size(); i++) {
                ShopEntry entry = sellList.get(i);
                int rowY = top + ROWS_TOP_OFFSET + i * ROW_H;
                int have = player == null ? 0 : player.getInventory().countItem(entry.stack().getItem());
                boolean canSell = have >= entry.stack().getCount();

                if (i % 2 == 0) g.fill(left + 4, rowY, right - 70, rowY + ROW_H, NenUI.withAlpha(0xFFFFFF, 0x0A));

                String label = entry.stack().getHoverName().getString() + " §7(tienes " + have + ")";
                int textColor = canSell ? 0xFFEEEEEE : 0xFF777777;
                g.drawString(font, label, left + 10, rowY + 6, textColor);
            }
        }

        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
