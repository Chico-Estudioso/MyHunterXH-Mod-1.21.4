package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.BankActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * GUI del Banco de Jenny (cajero). Permite depositar todas las monedas físicas en el monedero
 * y retirar monedas del monedero en cantidades fijas. El servidor valida toda transacción.
 */
public class BankScreen extends NenScreen {

    private static final int PANEL_W = 260;
    private static final int PANEL_H = 200;
    private static final int[] WITHDRAW_AMOUNTS = {1, 5, 10, 50};

    public BankScreen() {
        super(Component.literal("Banco de Jenny"));
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int top = height / 2 - PANEL_H / 2;

        // Depositar todas las monedas del inventario.
        addRenderableWidget(Button.builder(
                Component.translatable("bank.myhunterxh.deposit_all"),
                b -> {
                    PacketDistributor.sendToServer(new BankActionPacket(BankActionPacket.DEPOSIT_ALL, 0));
                    rebuild();
                }
        ).bounds(cx - 110, top + 70, 220, 20).build());

        // Botones de retiro en cantidades fijas (en monedas).
        int btnW = 50;
        int gap = 6;
        int totalW = WITHDRAW_AMOUNTS.length * btnW + (WITHDRAW_AMOUNTS.length - 1) * gap;
        int startX = cx - totalW / 2;
        for (int i = 0; i < WITHDRAW_AMOUNTS.length; i++) {
            final int amount = WITHDRAW_AMOUNTS[i];
            addRenderableWidget(Button.builder(
                    Component.literal("+" + amount),
                    b -> {
                        PacketDistributor.sendToServer(new BankActionPacket(BankActionPacket.WITHDRAW, amount));
                        rebuild();
                    }
            ).bounds(startX + i * (btnW + gap), top + 120, btnW, 20).build());
        }

        addRenderableWidget(Button.builder(
                Component.translatable("bank.myhunterxh.close"),
                b -> onClose()
        ).bounds(cx - 30, top + PANEL_H - 26, 60, 20).build());
    }

    /** Reabre la pantalla para refrescar saldos tras una transacción. */
    private void rebuild() {
        Minecraft.getInstance().setScreen(new BankScreen());
    }

    private int countCoins() {
        Player player = Minecraft.getInstance().player;
        if (player == null) return 0;
        int total = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ModItems.JENNY.get())) total += s.getCount();
        }
        return total;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        NenUI.screenBackdrop(g, this.width, this.height);

        int cx = width / 2;
        int left = cx - PANEL_W / 2;
        int top = height / 2 - PANEL_H / 2;

        NenUI.panel(g, left, top, PANEL_W, PANEL_H, NenUI.PANEL_BG, NenUI.GOLD_DARK);
        NenUI.headerBanner(g, left + 1, top + 1, PANEL_W - 2, 20);
        g.drawCenteredString(font, "✦ Banco de Jenny ✦", cx, top + 7, NenUI.GOLD);

        INenCapability cap = ClientNenData.localPlayer();
        int wallet = cap != null ? cap.getJenny() : 0;
        int coins = countCoins();
        int coinValue = NenConfig.COMMON.bankCoinValue.get();

        g.drawString(font, "Monedero: §e" + wallet + " Jenny", left + 12, top + 30, 0xFFCCCCCC);
        g.drawString(font, "Monedas: §6" + coins + " §7(x" + coinValue + " = " + (coins * coinValue) + ")",
                left + 12, top + 44, 0xFFCCCCCC);

        g.drawCenteredString(font, "§7Cada moneda vale §6" + coinValue + " Jenny",
                cx, top + 96, 0xFF999999);
        g.drawCenteredString(font, "§7Retirar (monedas):", cx, top + 108, 0xFF999999);

        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
