package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.network.SelectRolePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Elegir rol. Es para siempre, así que el botón pide confirmarlo. */
public class RoleSelectScreen extends PickScreen {

    private static final HunterRole[] ROLES = HunterRole.selectable();

    /** El rol que ya has pulsado una vez, a falta de confirmarlo. */
    private HunterRole sure;

    public RoleSelectScreen() {
        super(Component.translatable("role.myhunterxh.select_title"));
    }

    /** Con la Mano del origen se puede cambiar cuando se quiera. */
    private static boolean canRepeat() {
        var cap = com.myhunterxh.client.ClientNenData.localPlayer();
        return cap != null && cap.prestige().owns(com.myhunterxh.prestige.PrestigeTool.MANO);
    }

    private static int color(HunterRole r) { return 0xFF000000 | r.getColor(); }

    @Override
    protected int count() { return ROLES.length; }

    @Override
    protected int rowH() { return 35; }

    @Override
    protected void picked(int i, int button, boolean again) { if (!again) sure = null; }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        HunterRole r = ROLES[i];
        cell(g, x, y, w, h, on, hover, color(r));
        NenUI.disc(g, x + 18, y + h / 2, 10, NenUI.withAlpha(color(r), 0x40));
        emblem(g, r, x + 18, y + h / 2, 1.5F);
        NenUI.fitText(g, this.font, Component.translatable(r.getTranslationKey()), x + 34, y + 7, w - 40, on ? color(r) : TEXT);
        NenUI.fitText(g, this.font, Component.translatable("screen.myhunterxh.role.gives", Component.translatable(r.getPrestigeLabelKey())),
                x + 34, y + 18, w - 40, DIM);
    }

    private void emblem(GuiGraphics g, HunterRole r, int cx, int cy, float scale) {
        g.pose().pushPose();
        g.pose().translate(cx - this.font.width(r.getPrestigeIcon()) * scale / 2, cy - 4 * scale, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(this.font, r.getPrestigeIcon(), 0, 0, color(r), false);
        g.pose().popPose();
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        HunterRole r = ROLES[i];
        int tall = 112;
        stage(g, x, y, w, tall, r.getColor());
        NenUI.glow(g, x + w / 2, y + tall / 2, 44, r.getColor(), 50, 6);
        emblem(g, r, x + 34, y + 34, 4);
        emblem(g, r, x + w - 34, y + 34, 4);
        NenUI.playerIn(g, x + 60, y + 6, x + w - 60, y + tall - 4, 47, mouseX, mouseY);
        g.drawString(this.font, Component.translatable(r.getTranslationKey()), x, y + tall + 8, color(r), false);
        lines(g, Component.translatable(r.getTranslationKey() + ".bonus"), x, y + tall + 21, w, 4, TEXT);
        g.drawString(this.font, Component.translatable(canRepeat() ? "prestige.myhunterxh.role_again" : "screen.myhunterxh.role.final"), x, y + h - 30, sure == r ? BAD : DIM, false);
    }

    @Override
    protected List<Act> acts() {
        HunterRole r = ROLES[sel];
        Component name = Component.translatable(r.getTranslationKey());
        return List.of(new Act(Component.translatable("screen.myhunterxh.role." + (sure == r ? "sure" : "choose"), name),
                detailX(), listY() + bodyH() - 18, detailW(), 18, true, () -> {
            if (sure != r) {
                sure = r;
                return;
            }
            PacketDistributor.sendToServer(new SelectRolePacket(r.getSerialName()));
            onClose();
        }));
    }
}
