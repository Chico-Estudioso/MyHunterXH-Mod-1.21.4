package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.pose.CastPoses;
import com.myhunterxh.client.pose.RestPoses;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nameless.Honor;
import com.myhunterxh.nameless.Tint;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.PrestigeActionPacket;
import com.myhunterxh.prestige.Keepsake;
import com.myhunterxh.prestige.Keepsake.Slot;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** El espejo: cómo se te ve. Lo que deja cada renacer y, en títulos y auras, también lo del Sin Nombre. */
public class MirrorScreen extends PickScreen {

    private static final int STAGE_H = 118;

    /** Una fila: {@code gift} es null si no viene de un renacer. */
    private record Line(String id, Component name, int color, boolean owned, Keepsake gift) {}

    private Slot tab = Slot.TITLE;

    public MirrorScreen() {
        super(tr("title"));
        pickWorn();
    }

    /** Para las fotos: abre por eso. */
    public MirrorScreen at(Keepsake k) {
        tab = k.slot;
        List<Line> lines = lines();
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).id.equals(k.id)) sel = i;
        return this;
    }

    private static Component tr(String key, Object... args) { return Component.translatable("screen.myhunterxh.mirror." + key, args); }

    private static INenCapability cap() { return ClientNenData.localPlayer(); }

    private void pickWorn() {
        scroll = sel = 0;
        List<Line> lines = lines();
        for (int i = 0; i < lines.size(); i++) if (isWorn(lines.get(i))) select(i);
    }

    private List<Line> lines() {
        List<Line> out = new ArrayList<>();
        INenCapability cap = cap();
        if (cap == null) return out;
        switch (tab) {
            case TITLE -> {
                for (Honor h : Honor.values()) add(out, cap, h.id, Component.translatable("nameless.myhunterxh." + h.id), h.color);
            }
            case AURA -> {
                for (Tint t : Tint.values()) add(out, cap, t.id, t.label(), t.color);
            }
            default -> {
                for (Keepsake k : Keepsake.values()) {
                    if (k.slot == tab) out.add(new Line(k.id, Component.translatable(k.key()), cap.auraColor(), k.isOwned(cap), k));
                }
            }
        }
        return out;
    }

    /** Los títulos y las auras del Sin Nombre solo salen cuando ya son tuyos: el resto se ve allí. */
    private static void add(List<Line> out, INenCapability cap, String id, Component name, int color) {
        Keepsake gift = Keepsake.byId(id);
        if (gift != null || cap.nameless().owns(id)) out.add(new Line(id, name, color, cap.nameless().owns(id), gift));
    }

    private static boolean isWorn(Line line) {
        INenCapability cap = cap();
        if (cap == null || !line.owned) return false;
        return line.gift != null ? line.gift == Keepsake.DOS_USOS || line.gift.isWorn(cap)
                : cap.nameless().title().equals(line.id) || cap.nameless().tint().equals(line.id);
    }

    @Override
    protected int count() { return lines().size(); }

    @Override
    protected int headH() { return HEAD + 24; }

    @Override
    protected int rowH() { return 22; }

    @Override
    protected String backLabel() { return Component.translatable("screen.myhunterxh.back").getString(); }

    @Override
    protected void back() { this.minecraft.setScreen(new GearScreen()); }

    // ── Dibujo ────────────────────────────────────────────────────────────────

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        List<Component> names = new ArrayList<>();
        for (Slot s : Slot.values()) names.add(tr("tab." + s.name().toLowerCase(java.util.Locale.ROOT)));
        tabs(g, names, tab.ordinal(), x, y, w, mouseX, mouseY);
    }

    @Override
    protected boolean headClick(double mx, double my) {
        int on = tabAt(Slot.values().length, left() + 8, top() + HEAD, W - 16, mx, my);
        if (on < 0) return false;
        click();
        tab = Slot.values()[on];
        pickWorn();
        return true;
    }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        Line line = lines().get(i);
        cell(g, x, y, w, h, on, hover, line.owned ? 0xFF000000 | line.color : OFF);
        Component side = !line.owned ? tr("rebirth", line.gift.rebirths) : isWorn(line) ? Component.literal("✔") : Component.empty();
        int sw = this.font.width(side);
        g.drawString(this.font, side, x + w - 6 - sw, y + h / 2 - 4, line.owned ? GOOD : OFF, false);
        NenUI.fitText(g, this.font, line.name, x + 8, y + h / 2 - 4, w - 20 - sw, !line.owned ? OFF : on ? GOLD : TEXT);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        INenCapability cap = cap();
        Line line = lines().get(i);
        int color = line.color & 0xFFFFFF;
        stage(g, x, y, w, STAGE_H, color);
        g.enableScissor(x, y, x + w, y + STAGE_H);
        preview(g, cap, line, x, y, w, color, mouseX, mouseY);
        g.disableScissor();
        int ty = y + STAGE_H + 7;
        g.drawString(this.font, line.name, x, ty, line.owned ? 0xFF000000 | NenUI.lerp(0xFF000000 | color, 0xFFFFFFFF, 0.25F) : DIM, false);
        Component text = switch (tab) {
            case TITLE -> tr("about.title");
            case AURA -> tr("about.aura");
            default -> Component.translatable("keepsake.myhunterxh." + line.id + ".desc");
        };
        ty = lines(g, text, x, ty + 13, w, 3, TEXT) + 3;
        if (!line.owned) lines(g, tr("locked", line.gift.rebirths), x, ty, w, 2, DIM);
    }

    private void preview(GuiGraphics g, INenCapability cap, Line line, int x, int y, int w, int color, int mouseX, int mouseY) {
        int cx = x + w / 2, floor = y + STAGE_H - 6;
        float t = Util.getMillis() % 100_000 / 1000.0F;
        switch (tab) {
            case AURA -> {
                NenUI.glow(g, cx, y + 64, 42, color, 120, 9);
                for (int i = 0; i < 26; i++) {
                    float up = (t * 0.45F + i * 0.137F) % 1, a = i * 2.4F + t * 0.6F;
                    int px = cx + (int) (Math.cos(a) * (16 + 5 * up)), py = floor - (int) (up * 90), size = up > 0.7F ? 1 : 2;
                    g.fill(px, py, px + size, py + size + 1, NenUI.withAlpha(color, (int) (220 * (1 - up))));
                }
                self(g, x, y, w, floor, mouseX, mouseY);
            }
            case REST -> CastPoses.drawPosed(RestPoses.sample(line.gift, t * 20.0F), () -> self(g, x, y, w, floor, mouseX, mouseY));
            case TRAIL -> {
                // Corre hacia la derecha: la estela se queda atrás.
                for (int i = 0; i < 34; i++) {
                    float gone = (t * 0.9F + i * 0.0294F) % 1;
                    int px = cx - 10 - (int) (gone * (w / 2.0F - 14)), jump = (int) (Math.sin(i * 12.9F + (int) (t * 0.9F + i * 0.0294F) * 7.3F) * 13);
                    int py = line.gift == Keepsake.RELAMPAGO ? floor - 30 + jump * 2 : floor - 6 - Math.abs(jump) - (int) (gone * 16);
                    int size = gone > 0.6F ? 1 : 2;
                    g.fill(px, py, px + size + (line.gift == Keepsake.RELAMPAGO ? 3 : 0), py + size, NenUI.withAlpha(color, (int) (230 * (1 - gone))));
                }
                self(g, x, y, w, floor, x + w * 2, y + 50);
            }
            default -> {
                self(g, x, y, w, floor, mouseX, mouseY);
                if (tab == Slot.TITLE) banner(g, Component.literal(myName() + " · ").append(line.name.copy().withColor(color)), x, y, w, 1.0F);
                else if (line.gift == Keepsake.FIRMA) banner(g, Component.literal(ownHatsu(cap)).withColor(NenUI.lerp(0xFF000000 | color, 0xFFFFFFFF, 0.3F) & 0xFFFFFF), x, y, w, 1.3F);
            }
        }
    }

    private void self(GuiGraphics g, int x, int y, int w, int floor, int faceX, int faceY) {
        NenUI.playerIn(g, x + w / 2 - 44, y + 16, x + w / 2 + 44, floor, 40, faceX, faceY);
    }

    private void banner(GuiGraphics g, Component text, int x, int y, int w, float size) {
        float k = Math.min(size, (w - 14) / (float) Math.max(1, this.font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x + w / 2.0F, y + 7, 300);
        g.pose().scale(k, k, 1);
        int half = this.font.width(text) / 2;
        g.fill(-half - 3, -2, half + 3, 10, 0x90000000);
        g.drawString(this.font, text, -half, 0, TEXT, false);
        g.pose().popPose();
    }

    private String myName() { return this.minecraft == null || this.minecraft.player == null ? "" : this.minecraft.player.getGameProfile().getName(); }

    private static String ownHatsu(INenCapability cap) {
        return cap.getCustomHatsus().values().stream().map(d -> d.name()).filter(n -> !n.isBlank()).findFirst()
                .orElseGet(() -> tr("your_hatsu").getString());
    }

    @Override
    protected List<Act> acts() {
        List<Line> lines = lines();
        if (lines.isEmpty()) return List.of();
        Line line = lines.get(Math.min(sel, lines.size() - 1));
        int y = listY() + bodyH() - 18;
        if (line.gift == Keepsake.DOS_USOS) {
            return List.of(new Act(tr("open_shu"), detailX(), y, detailW(), 18, line.owned, () -> this.minecraft.setScreen(new ShuSelectScreen())));
        }
        return List.of(new Act(tr(isWorn(line) ? "take_off" : "wear"), detailX(), y, detailW(), 18, line.owned,
                () -> PacketDistributor.sendToServer(new PrestigeActionPacket(PrestigeActionPacket.Kind.WEAR, line.id))));
    }
}
