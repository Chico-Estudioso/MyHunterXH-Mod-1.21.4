package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.BuyItemPacket;
import com.myhunterxh.shop.ShopCatalog;
import com.myhunterxh.shop.ShopEntry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Tienda de NPCs: lista de items con precios en Jenny y botones de compra.
 * Los artículos bloqueados se muestran en gris con el requisito de reputación.
 */
public class ShopScreen extends Screen {

    private static final int PANEL_W = 300;
    private static final int PANEL_H = 250;
    private static final int ROW_H   = 22;

    private final String vendorId;

    public ShopScreen(String vendorId) {
        super(Component.literal("Mercado Ambulante"));
        this.vendorId = vendorId;
    }

    @Override
    protected void init() {
        INenCapability cap = ClientNenData.localPlayer();
        List<ShopEntry> catalog = ShopCatalog.forVendor(vendorId);

        int left  = width / 2 - PANEL_W / 2;
        int top   = height / 2 - PANEL_H / 2;
        int btnX  = left + PANEL_W - 72;

        for (int i = 0; i < catalog.size(); i++) {
            ShopEntry entry = catalog.get(i);
            int rowY = top + 34 + i * ROW_H;

            boolean unlocked  = cap == null || entry.isUnlocked(cap.getReputationAssociation());
            int price         = cap == null ? entry.basePriceJenny() : entry.finalPrice(cap.getReputationAssociation());
            boolean canAfford = cap != null && cap.getJenny() >= price;

            final int slot = i;
            Button btn = Button.builder(
                Component.literal(unlocked ? price + "J" : "Bloq."),
                b -> {
                    PacketDistributor.sendToServer(new BuyItemPacket(vendorId, slot));
                    onClose();
                }
            ).bounds(btnX, rowY + 2, 64, 18).build();
            btn.active = unlocked && canAfford;
            addRenderableWidget(btn);
        }

        addRenderableWidget(Button.builder(
            Component.literal("Cerrar"),
            b -> onClose()
        ).bounds(width / 2 - 30, height / 2 + PANEL_H / 2 - 26, 60, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g, mouseX, mouseY, partial);

        int cx     = width / 2;
        int left   = cx - PANEL_W / 2;
        int top    = height / 2 - PANEL_H / 2;
        int right  = left + PANEL_W;
        int bottom = top + PANEL_H;

        // Panel fondo
        g.fill(left, top, right, bottom, 0xDD1A2E1A);
        g.fill(left, top,     right, top + 2,    0xFFFFD700);
        g.fill(left, bottom - 2, right, bottom,  0xFFFFD700);
        g.fill(left, top,     left + 2, bottom,  0xFFFFD700);
        g.fill(right - 2, top, right, bottom,    0xFFFFD700);

        g.drawCenteredString(font, "§6Mercado Ambulante", cx, top + 8, 0xFFFFFFFF);

        INenCapability cap   = ClientNenData.localPlayer();
        int jenny    = cap != null ? cap.getJenny()                  : 0;
        int repAssoc = cap != null ? cap.getReputationAssociation()  : 0;

        g.drawString(font, "§eJenny: " + jenny + "  §7Rep. Asoc.: " + repAssoc,
                left + 8, top + 20, 0xFFFFFFFF);

        // Separador
        g.fill(left + 4, top + 30, right - 4, top + 32, 0xFFFFD700);

        List<ShopEntry> catalog = ShopCatalog.forVendor(vendorId);
        for (int i = 0; i < catalog.size(); i++) {
            ShopEntry entry = catalog.get(i);
            int rowY = top + 34 + i * ROW_H;

            boolean unlocked  = entry.isUnlocked(repAssoc);
            int price         = entry.finalPrice(repAssoc);
            boolean canAfford = jenny >= price;
            boolean discounted = price < entry.basePriceJenny();

            if (i % 2 == 0) g.fill(left + 4, rowY, right - 74, rowY + ROW_H, 0x22FFFFFF);

            int textColor;
            String label;
            if (!unlocked) {
                label     = "§7[Rep. " + entry.minRepAssoc() + " necesaria] "
                            + entry.stack().getHoverName().getString() + " x" + entry.stack().getCount();
                textColor = 0xFF666666;
            } else {
                label     = entry.stack().getHoverName().getString() + " x" + entry.stack().getCount()
                            + (discounted ? " §a(-" + (entry.basePriceJenny() - price) + "J)" : "");
                textColor = canAfford ? 0xFFFFFFFF : 0xFFAA4444;
            }
            g.drawString(font, label, left + 8, rowY + 7, textColor);
        }

        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
