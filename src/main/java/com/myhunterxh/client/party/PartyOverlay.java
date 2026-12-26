package com.myhunterxh.client.party;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.network.PartyPacket;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.List;

/** A la izquierda, quienes van contigo: la vida, el aura y dónde andan. */
public final class PartyOverlay implements LayeredDraw.Layer {

    private static final int W = 92, ROW = 25, LEFT = 6;
    private static final int LIFE = 0xFFE2574C, LOW = 0xFFFF3030, OFF = 0xFF77777F;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) return;
        List<PartyPacket.Member> others = ClientParty.others();
        int y = Math.max(64, (g.guiHeight() - others.size() * ROW) / 2 - 24);
        for (PartyPacket.Member m : others) {
            one(mc, g, m, LEFT, y);
            y += ROW;
        }
    }

    /** Dónde está, o a cuántos bloques. */
    public static Component where(PartyPacket.Member m) {
        if (!m.online()) return Component.translatable("party.myhunterxh.away");
        return m.distance() < 0 ? Component.translatableWithFallback("party.myhunterxh.place." + m.place(), m.place()) : Component.translatable("party.myhunterxh.blocks", m.distance());
    }

    private static void one(Minecraft mc, GuiGraphics g, PartyPacket.Member m, int x, int y) {
        boolean down = m.online() && m.health() <= 0;
        g.fill(x, y, x + W, y + ROW - 3, 0x900C0A12);
        g.fill(x, y, x + 2, y + ROW - 3, m.online() ? m.color() : OFF);
        PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(m.name());
        if (info != null) PlayerFaceRenderer.draw(g, info.getSkin(), x + 5, y + 4, 14);
        else g.fill(x + 5, y + 4, x + 19, y + 18, 0xFF2C2838);
        int tx = x + 23, tw = W - 27;
        // Cerca no hace falta decir dónde está.
        boolean say = !m.online() || down || m.distance() < 0 || m.distance() > 16;
        Component where = down ? Component.translatable("party.myhunterxh.down") : where(m);
        int right = say ? Math.min(tw / 2, mc.font.width(where) * 3 / 4) : 0;
        NenUI.fitText(g, mc.font, Component.literal(m.name()), tx, y + 3, tw - right - (say ? 3 : 0), m.online() ? 0xFFFFFFFF : OFF);
        if (say) NenUI.fitText(g, mc.font, where, tx + tw - right, y + 3, right, down ? LOW : 0xFFB8B4C8);
        if (!m.online()) return;
        float life = m.maxHealth() <= 0 ? 0 : m.health() / m.maxHealth();
        bar(g, tx, y + 13, tw, 3, life, life < 0.3F ? LOW : LIFE);
        bar(g, tx, y + 17, tw, 2, m.maxAura() <= 0 ? 0 : m.aura() / m.maxAura(), m.color());
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, float part, int color) {
        g.fill(x, y, x + w, y + h, 0xFF2C2838);
        g.fill(x, y, x + Math.round(w * Math.clamp(part, 0, 1)), y + h, color);
    }
}
