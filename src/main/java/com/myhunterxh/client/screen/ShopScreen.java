package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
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
        NenUI.screenBackdrop(g, this.width, this.height);

        int cx     = width / 2;
        int left   = cx - PANEL_W / 2;
        int top    = height / 2 - PANEL_H / 2;
        int right  = left + PANEL_W;

        // Panel + cabecera
        NenUI.panel(g, left, top, PANEL_W, PANEL_H, NenUI.PANEL_BG, NenUI.GOLD_DARK);
        NenUI.headerBanner(g, left + 1, top + 1, PANEL_W - 2, 20);
        g.drawCenteredString(font, "✦ Mercado Ambulante ✦", cx, top + 7, NenUI.GOLD);

        INenCapability cap   = ClientNenData.localPlayer();
        int jenny    = cap != null ? cap.getJenny()                 : 0;
        int repAssoc = cap != null ? cap.getReputationAssociation() : 0;

        g.drawString(font, "Jenny: §e" + jenny + "  §7Rep: " + repAssoc,
                left + 8, top + 23, 0xFFCCCCCC);

        // Separador dorado bajo la cabecera de stats
        g.fill(left + 4, top + 33, right - 4, top + 34, NenUI.GOLD_DARK);

        List<ShopEntry> catalog = ShopCatalog.forVendor(vendorId);
        for (int i = 0; i < catalog.size(); i++) {
            ShopEntry entry = catalog.get(i);
            int rowY = top + 34 + i * ROW_H;
            boolean unlocked  = entry.isUnlocked(repAssoc);
            int price         = entry.finalPrice(repAssoc);
            boolean canAfford = jenny >= price;
            boolean discounted = price < entry.basePriceJenny();

            // Fila alternada con acento de color del tipo
            if (i % 2 == 0) g.fill(left + 4, rowY, right - 70, rowY + ROW_H, NenUI.withAlpha(0xFFFFFF, 0x0A));

            // Acento lateral en la fila hovered
            boolean hovered = mouseX >= left + 4 && mouseX < right - 70
                    && mouseY >= rowY && mouseY < rowY + ROW_H;
            if (hovered && unlocked) {
                g.fill(left + 4, rowY, left + 5, rowY + ROW_H, NenUI.GOLD);
            }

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
            g.drawString(font, label, left + 10, rowY + 7, textColor);
        }

        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
