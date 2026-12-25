package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.entity.AbstractNenNpc.Posture;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.PrestigeActionPacket;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.prestige.Offering;
import com.myhunterxh.prestige.PrestigeState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** La ofrenda: a la izquierda, lo que llevas que le vale; a la derecha, el Primero, lo que pide y lo que cambia si se lo das. */
public class OfferingScreen extends PickScreen {

    private static final int WHITE = 0xF2EAD0;
    private static final int STAGE_H = 92;

    private final GuiActor first = new GuiActor().posed(Posture.SIT);
    private List<ItemStack> choices = List.of();
    /** Ofrecer pide confirmarlo: no tiene vuelta atrás. */
    private boolean sure;

    public OfferingScreen() {
        super(Component.translatable("entity.myhunterxh.el_primero"));
    }

    private static Component tr(String key, Object... args) { return Component.translatable("prestige.myhunterxh.offer." + key, args); }

    @Override
    public void tick() {
        if (this.minecraft != null && this.minecraft.player != null) choices = Offering.choices(this.minecraft.player);
    }

    @Override
    protected void init() { tick(); }

    @Override protected int count() { return Math.max(1, choices.size()); }
    @Override protected int rowH() { return 31; }
    @Override protected int headH() { return HEAD + 13; }
    @Override protected String backLabel() { return tr("no").getString(); }
    @Override protected void picked(int i, int button, boolean again) { if (!again) sure = false; }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        g.drawString(this.font, tr("yours"), x, y + 1, DIM, false);
    }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        if (i >= choices.size()) {
            cell(g, x, y, w, h, false, false, 0xFF3A3648);
            lines(g, tr("none"), x + 8, y + 4, w - 12, 2, DIM);
            return;
        }
        ItemStack stack = choices.get(i);
        Grade grade = HuntGrade.of(stack);
        cell(g, x, y, w, h, on, hover, 0xFF000000 | grade.color);
        item(g, stack.copyWithCount(1), x + 6, y + 5, 18);
        NenUI.fitText(g, this.font, stack.getHoverName(), x + 29, y + 5, w - 46, on ? GOLD : TEXT);
        g.drawString(this.font, tr("never"), x + 29, y + 16, GOOD, false);
        g.drawString(this.font, grade.name(), x + w - 6 - this.font.width(grade.name()), y + 10, 0xFF000000 | grade.color, false);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        y -= 13; // la cabecera solo hace falta sobre la lista
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) return;
        int now = cap.innate().rebirths();
        Grade asked = PrestigeState.asked(cap.innate());
        stage(g, x, y, w, STAGE_H, WHITE);
        NenUI.glow(g, x + w / 2, y + STAGE_H / 2 - 4, 34, WHITE, 90, 8);
        for (int k = 0; k < 3; k++) { // los escalones
            int half = 40 + k * 18, top = y + STAGE_H - 25 + k * 8;
            g.fill(x + w / 2 - half, top, x + w / 2 + half, top + 8, NenUI.lerp(0xFF4A4460, 0xFF2A2638, k / 2.0F));
            g.fill(x + w / 2 - half, top, x + w / 2 + half, top + 1, 0xFF6A6488);
        }
        first.render(g, "el_primero", x + 50, y - 6, x + w - 50, y + STAGE_H - 4, mouseX, mouseY);
        int ty = lines(g, tr("quote" + Math.max(1, Math.min(4, now))), x, y + STAGE_H + 6, w, 2, TEXT) + 4;
        if (asked == null) return;
        boolean piece = !choices.isEmpty(), rank = Offering.hasRank(cap);
        ty = need(g, tr("asks", Component.literal(asked.name()).withColor(asked.color)), piece, x, ty, w);
        ty = need(g, tr("rank", Offering.rank(cap).getDisplayName()), rank, x, ty, w) + 3;
        Mineral next = Mineral.of(now + 1);
        g.drawString(this.font, tr("turn", now, now + 1), x, ty, GOLD, false);
        if (next != null) {
            Component gain = tr("gain", Component.translatable(next.item().getDescriptionId()).withColor(next.color));
            g.drawString(this.font, gain, x + w - this.font.width(gain), ty, DIM, false);
        }
        lines(g, tr("price"), x, ty + 12, w, 2, OFF);
    }

    private int need(GuiGraphics g, Component text, boolean ok, int x, int y, int w) {
        cell(g, x, y, w, 14, false, false, ok ? GOOD : BAD);
        NenUI.fitText(g, this.font, text, x + 7, y + 3, w - 24, TEXT);
        int cx = x + w - 11, cy = y + 7, color = ok ? GOOD : BAD;
        if (ok) {
            NenUI.line(g, cx - 3, cy, cx - 1, cy + 2, color);
            NenUI.line(g, cx - 1, cy + 2, cx + 3, cy - 3, color);
        } else {
            NenUI.line(g, cx - 3, cy - 3, cx + 3, cy + 3, color);
            NenUI.line(g, cx - 3, cy + 3, cx + 3, cy - 3, color);
        }
        return y + 16;
    }

    @Override
    protected List<Act> acts() {
        INenCapability cap = ClientNenData.localPlayer();
        boolean can = cap != null && !choices.isEmpty() && Offering.hasRank(cap);
        return List.of(new Act(tr(sure ? "sure" : "give"), detailX(), top() + H - 27, detailW(), 19, can, () -> {
            if (!sure) {
                sure = true;
                return;
            }
            PacketDistributor.sendToServer(new PrestigeActionPacket(PrestigeActionPacket.Kind.OFFER,
                    Offering.idOf(choices.get(Math.min(sel, choices.size() - 1)))));
            onClose();
        }));
    }
}
