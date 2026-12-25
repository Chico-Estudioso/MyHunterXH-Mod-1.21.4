package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.PressurePacket;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;

/** En un distrito del Continente: cuánto aprieta, qué lo aguanta y, junto a un sello, cuánto le falta; o lo cerca que está un recuerdo. */
public final class PressureOverlay implements LayeredDraw.Layer {

    private static final int W = 138, TOP = 28;
    private static final int GOOD = 0xFF8FE6A0, SEAL = 0xFF5FE0E8;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        INenCapability cap = ClientNenData.localPlayer();
        PressurePacket now = ClientNenData.pressure();
        if (mc.player == null || mc.options.hideGui || cap == null || now == null || now.realm() < 0 || now.realm() >= Realm.values().length) return;
        Realm realm = Realm.values()[now.realm()];
        Districts.Answer answer = Districts.answer(realm);
        if (answer == null) return;
        // Con el distrito liberado, y sin nada apretando, no hay nada que decir.
        if (Districts.isFree(cap.expedition(), realm) && now.pressure() <= 0 && now.seal() < 0) return;
        float p = now.pressure();
        if (p > 0.6F) edges(g, (p - 0.6F) / 0.4F);
        int x = (g.guiWidth() - W) / 2, y = TOP, h = now.seal() >= 0 ? 36 : 25;
        int color = now.calm() || now.held() ? GOOD : NenUI.lerp(0xFFE0A95C, 0xFFFF4030, p);
        g.fill(x, y, x + W, y + h, 0xB00C0A12);
        g.fill(x, y, x + 2, y + h, color);
        NenUI.fitText(g, mc.font, Component.translatable(realm.key()), x + 6, y + 4, 74, 0xFFFFFFFF);
        Component how = now.calm() ? Component.translatable("expedition.myhunterxh.hud.calm") : answer.label(cap);
        int room = W - 90, tw = Math.min(room, mc.font.width(how));
        NenUI.fitText(g, mc.font, how, x + W - 5 - tw, y + 4, room, color);
        gauge(g, x + 6, y + 16, W - 11, p, color);
        if (now.seal() < 0) return;
        Component seal = Component.translatable(Districts.isOuter(realm) ? "expedition.myhunterxh.hud.memory" : "expedition.myhunterxh.hud.seal");
        g.drawString(mc.font, seal, x + 6, y + 25, SEAL, false);
        int from = x + 12 + mc.font.width(seal);
        gauge(g, from, y + 27, x + W - 5 - from, now.seal(), SEAL);
    }

    private static void gauge(GuiGraphics g, int x, int y, int w, float part, int color) {
        g.fill(x, y, x + w, y + 4, 0xFF2C2838);
        g.fill(x, y, x + Math.round(w * Math.clamp(part, 0, 1)), y + 4, color);
    }

    /** La vista se cierra por los bordes. */
    private static void edges(GuiGraphics g, float strength) {
        int alpha = (int) (strength * (110 + 30 * Math.sin(net.minecraft.Util.getMillis() / 180.0))), dark = alpha << 24 | 0x2A0508;
        int w = g.guiWidth(), h = g.guiHeight(), deep = h / 4;
        g.fillGradient(0, 0, w, deep, dark, 0x002A0508);
        g.fillGradient(0, h - deep, w, h, 0x002A0508, dark);
    }
}
