package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.network.SelectRolePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Pantalla de eleccion de rol (trabajo extra) tras el examen. Muestra los seis roles con
 * su marcador de prestigio y el bonus que otorgan; al elegir uno se envia
 * {@link SelectRolePacket} al servidor. La eleccion es definitiva.
 */
public class RoleSelectScreen extends NenScreen {

    private static final int PANEL_W = 300;
    private static final int PANEL_H = 240;

    public RoleSelectScreen() {
        super(Component.translatable("role.myhunterxh.select_title"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int top = cy - PANEL_H / 2;
        int left = cx - PANEL_W / 2;

        HunterRole[] roles = HunterRole.selectable();
        int rowH = 30;
        int startY = top + 30;
        for (int i = 0; i < roles.length; i++) {
            HunterRole role = roles[i];
            int by = startY + i * rowH;
            addRenderableWidget(Button.builder(
                    Component.literal(role.getPrestigeIcon() + " ")
                            .append(Component.translatable(role.getTranslationKey())),
                    b -> {
                        PacketDistributor.sendToServer(new SelectRolePacket(role.getSerialName()));
                        onClose();
                    }).bounds(left + 12, by, 130, 20).build());
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(cx - 30, top + PANEL_H - 24, 60, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        NenUI.screenBackdrop(g, this.width, this.height);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - PANEL_W / 2;
        int top = cy - PANEL_H / 2;

        NenUI.screenPanel(g, left, top, PANEL_W, PANEL_H, NenUI.GOLD_DARK);
        NenUI.headerBanner(g, left + 1, top + 1, PANEL_W - 2, 20);
        g.drawCenteredString(font, "✦ ELIGE TU ROL ✦", cx, top + 7, NenUI.GOLD);

        // Descripcion del rol bajo el cursor (columna derecha).
        Language lang = Language.getInstance();
        HunterRole[] roles = HunterRole.selectable();
        int rowH = 30;
        int startY = top + 30;
        int descX = left + 150;
        HunterRole hovered = null;
        for (int i = 0; i < roles.length; i++) {
            int by = startY + i * rowH;
            if (mouseX >= left + 12 && mouseX <= left + 142 && mouseY >= by && mouseY <= by + 20) {
                hovered = roles[i];
            }
        }
        if (hovered == null) hovered = roles[0];

        int color = 0xFF000000 | hovered.getColor();
        g.drawString(font, lang.getOrDefault(hovered.getTranslationKey()), descX, startY, color, true);
        g.drawString(font, "Prestigio: " + hovered.getPrestigeIcon() + " "
                + lang.getOrDefault(hovered.getPrestigeLabelKey()), descX, startY + 14, 0xFFCCCCCC);
        String bonus = lang.getOrDefault(hovered.getTranslationKey() + ".bonus");
        int yy = startY + 30;
        for (net.minecraft.util.FormattedCharSequence line :
                font.split(Component.literal(bonus), PANEL_W - 160)) {
            g.drawString(font, line, descX, yy, 0xFFAAAAAA);
            yy += 11;
        }
        g.drawString(font, "§7La elección es definitiva.", descX, top + PANEL_H - 40, 0xFF888888);

        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
