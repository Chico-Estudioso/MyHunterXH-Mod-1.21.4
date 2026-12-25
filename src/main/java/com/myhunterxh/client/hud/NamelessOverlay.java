package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.nameless.NamelessShape;
import com.myhunterxh.nameless.Favor;
import com.myhunterxh.nameless.NamelessState;
import com.myhunterxh.nameless.Row;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** En el Sin Nombre: la hondura, la ceniza y hacia dónde queda la grieta más cercana. En la Fila, cuántos van y los favores. */
public final class NamelessOverlay implements LayeredDraw.Layer {

    private static final int X = 10, Y = 26, W = 112, BONE = 0xFFF2EAD0, ASH = 0xFFD8D2C8, VIOLET = 0xFFB95AFF, DIM = 0xFF9A9AAC, BAD = 0xFFFF7A70;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        INenCapability cap = ClientNenData.localPlayer();
        if (mc.player == null || mc.level == null || mc.options.hideGui || cap == null) return;
        CompoundTag data = ClientNenData.nameless();
        if (data.contains("row")) row(g, mc, data.getCompound("row"));
        else if (Nameless.isHere(mc.level)) place(g, mc, cap.nameless(), data);
    }

    /** ¿Ocupa ahora mismo su esquina? Lo del entrenamiento va en el mismo sitio y allí no hace falta. */
    static boolean isShown(Minecraft mc) { return mc.level != null && Nameless.isHere(mc.level) || ClientNenData.nameless().contains("row"); }

    private static Component tr(String key, Object... args) { return Component.translatable("nameless.myhunterxh." + key, args); }

    private static void place(GuiGraphics g, Minecraft mc, NamelessState state, CompoundTag data) {
        int x = X, y = Y, depth = NamelessShape.depthAt(mc.player.getX(), mc.player.getZ());
        boolean near = data.contains("near"), over = depth > state.gate();
        int h = near ? 48 : 26;
        g.fill(x, y, x + W, y + h, 0xB00C0A12);
        g.fill(x, y, x + 2, y + h, over ? BAD : VIOLET);
        g.drawString(mc.font, tr("hud.depth", depth), x + 7, y + 5, over ? BAD : BONE, false);
        // Lo que falta para la siguiente.
        float part = (float) (Math.hypot(mc.player.getX(), mc.player.getZ()) / NamelessShape.STEP % 1);
        g.fill(x + 7, y + 16, x + W - 5, y + 18, 0xFF2C2838);
        g.fill(x + 7, y + 16, x + 7 + (int) ((W - 12) * part), y + 18, over ? BAD : VIOLET);
        String ash = "" + state.ash();
        g.drawString(mc.font, ash, x + W - 5 - mc.font.width(ash), y + 5, ASH, false);
        NenUI.disc(g, x + W - 10 - mc.font.width(ash), y + 8, 1, ASH);
        if (over) g.drawString(mc.font, tr("hud.gate", state.gate()), x, y + h + 3, BAD, true);
        if (!near) return;
        CompoundTag at = data.getCompound("near");
        double dx = at.getInt("x") + 0.5 - mc.player.getX(), dz = at.getInt("z") + 0.5 - mc.player.getZ();
        int far = (int) Math.hypot(dx, dz);
        arrow(g, x + 14, y + 34, (float) Math.toRadians(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot())));
        NenUI.fitText(g, mc.font, tr("trial." + at.getString("trial")), x + 25, y + 25, W - 30, 0xFFFFFFFF);
        g.drawString(mc.font, tr("hud.rift", far, at.getInt("depth")), x + 25, y + 36, DIM, false);
    }

    /** Una flecha que gira: 0 es delante. */
    private static void arrow(GuiGraphics g, int cx, int cy, float angle) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotation(angle));
        for (int i = 0; i < 7; i++) g.fill(-1 - i / 2, -6 + i, 1 + i / 2, -5 + i, i < 2 ? 0xFFFFFFFF : VIOLET);
        g.fill(-1, 1, 1, 6, VIOLET);
        g.pose().popPose();
    }

    private static void row(GuiGraphics g, Minecraft mc, CompoundTag row) {
        Row.Mode mode = Row.Mode.byId(row.getString("mode"));
        if (mode == null) return;
        int x = X, y = Y, beaten = row.getInt("beaten");
        g.fill(x, y, x + W, y + 24, 0xB00C0A12);
        g.fill(x, y, x + 2, y + 24, 0xFFE0A95C);
        NenUI.fitText(g, mc.font, mode.label(), x + 7, y + 4, W - 12, BONE);
        if (mode == Row.Mode.ENDLESS) g.drawString(mc.font, tr("row.count", beaten), x + 7, y + 14, 0xFFE0A95C, false);
        else for (int i = 0; i < 7; i++) g.fill(x + 7 + i * 14, y + 16, x + 19 + i * 14, y + 19, i < beaten ? 0xFFFFD23C : i == beaten ? 0xFFE0263C : 0xFF3A3648);
        int fy = y + 29;
        CompoundTag have = row.getCompound("favors");
        for (Favor f : Favor.values()) {
            int n = have.getInt(f.id);
            if (n == 0) continue;
            NenUI.disc(g, x + 4, fy + 4, 2, 0xFF000000 | f.color);
            g.drawString(mc.font, Component.empty().append(f.label()).append(n > 1 ? " ×" + n : ""), x + 10, fy, DIM, true);
            fy += 10;
        }
    }
}
