package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.coliseum.ColiseumPass;
import com.myhunterxh.coliseum.ColiseumTravel;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.HeavensArena;
import com.myhunterxh.nen.system.StarTrials;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Lo que se enseña del Coliseo, igual en el mostrador que en el Teléfono: quién espera arriba, qué paga y cómo va la racha. */
final class ColiseumPanel {

    static final int RED = 0xFFE0463C, STAGE_W = 140;

    private final NenScreen in;
    private final GuiActor actor = new GuiActor();

    ColiseumPanel(NenScreen in) { this.in = in; }

    static Component tr(String key, Object... args) { return Component.translatable("coliseum.myhunterxh." + key, args); }

    static boolean isTop(INenCapability cap) { return HeavensArena.nextFloor(cap) > NenConfig.COMMON.arenaMaxFloor.get(); }

    /** Segundos que faltan para poder viajar. */
    static int wait(INenCapability cap) {
        var level = Minecraft.getInstance().level;
        return level == null ? 0 : cap.coliseum().waitSeconds(level.getGameTime());
    }

    /** Devuelve por dónde se puede seguir escribiendo. */
    int draw(GuiGraphics g, INenCapability cap, int x, int y, int w, int h, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        int floor = HeavensArena.nextFloor(cap), tx = x + STAGE_W + 12, tw = w - STAGE_W - 12;
        boolean top = isTop(cap);
        HeavensArena.Rival rival = HeavensArena.rival(mc.getUser().getProfileId(), Math.min(floor, NenConfig.COMMON.arenaMaxFloor.get()));
        NenScreen.stage(g, x, y, STAGE_W, h, RED);
        actor.render(g, rival.face(), x + 4, y + 8, x + STAGE_W - 4, y + h - 5, mouseX, mouseY);

        g.pose().pushPose();
        g.pose().translate(tx, y + 2, 0);
        g.pose().scale(1.5F, 1.5F, 1);
        g.drawString(mc.font, top ? tr("top") : tr("floor", floor), 0, 0, NenScreen.GOLD, false);
        g.pose().popPose();
        int ty = y + 20;
        if (!top) {
            NenUI.fitText(g, mc.font, tr("rival", rival.name()), tx, ty, tw, NenScreen.TEXT);
            NenUI.fitText(g, mc.font, tr("pays", HeavensArena.jenny(floor), HeavensArena.xp(floor)), tx, ty + 12, tw, NenScreen.DIM);
        }
        ty += 30;

        // La racha: cuatro casillas, que es lo que hace falta para poder volver sin esperar.
        ColiseumPass pass = cap.coliseum();
        int full = Math.max(1, (int) Math.ceil(NenConfig.COMMON.arenaTripSeconds.get() / (double) Math.max(1, NenConfig.COMMON.arenaTripPerWin.get()))), most = Math.min(full, 8);
        g.drawString(mc.font, tr("streak", pass.streak()), tx, ty, NenScreen.TEXT, false);
        for (int i = 0; i < most; i++) {
            int bx = tx + tw - (most - i) * 13;
            g.fill(bx, ty, bx + 11, ty + 7, i < pass.streak() ? NenScreen.GOLD : 0xFF2C2838);
        }
        int back = ColiseumTravel.wait(pass.streak()) / 60;
        ty = in.lines(g, back == 0 ? tr("streak_free") : tr("streak_wait", back), tx, ty + 11, tw, 2, NenScreen.DIM) + 5;

        // Si una estrella pide pisos, cuántos faltan.
        HunterRank star = StarTrials.next(cap);
        if (star != null) for (StarTrials.Task t : StarTrials.tasks(cap, star)) {
            if (t.kind() == StarTrials.Kind.TOWER) ty = in.need(g, tr("for_star", star.getDisplayName()), t.goal().amount(), t.goal().met(), tx, ty, tw) + 4;
        }
        return ty;
    }
}
