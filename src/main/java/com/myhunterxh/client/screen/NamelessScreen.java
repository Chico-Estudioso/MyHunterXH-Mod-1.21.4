package com.myhunterxh.client.screen;

import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.nameless.NamelessShape;
import com.myhunterxh.nameless.Ashes;
import com.myhunterxh.nameless.Goods;
import com.myhunterxh.nameless.Honor;
import com.myhunterxh.nameless.NamelessState;
import com.myhunterxh.nameless.Row;
import com.myhunterxh.nameless.Tint;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.NamelessActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** La Brújula sin Norte: a dónde ir, la Fila, los títulos y en qué se gasta la ceniza. */
public class NamelessScreen extends PickScreen {

    private static final int BONE = 0xF2EAD0, ASH = 0xFFD8D2C8, VIOLET = 0xB95AFF;
    private static final int TAB_W = 316;

    /** Una fila de la lista: su nombre, lo que pone a la derecha, su color y su id. */
    private record Line(String id, Component name, Component side, int color) {}

    private final GuiActor[] row = new GuiActor[7];
    private int tab;
    private List<Line> list = List.of();

    public NamelessScreen() { this(0); }

    public NamelessScreen(int tab) {
        super(tr("name"));
        this.tab = tab;
        for (int i = 0; i < row.length; i++) row[i] = new GuiActor();
    }

    private static Component tr(String key, Object... args) { return Component.translatable("nameless.myhunterxh." + key, args); }

    private static NamelessState state() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? new NamelessState() : cap.nameless();
    }

    private boolean isHere() { return this.minecraft != null && this.minecraft.level != null && Nameless.isHere(this.minecraft.level); }

    private static void send(String action) { PacketDistributor.sendToServer(new NamelessActionPacket(action)); }

    private void go(String action) {
        send(action);
        onClose();
    }

    // ── La lista ──────────────────────────────────────────────────────────────

    @Override
    protected void init() { tick(); }

    @Override
    public void tick() {
        NamelessState s = state();
        List<Line> out = new ArrayList<>();
        switch (tab) {
            case 0 -> {
                out.add(new Line("hub", tr("hub"), tr("depth.short", 0), 0xFF000000 | BONE));
                s.anchors().stream().sorted(Comparator.comparingInt(NamelessState.Anchor::depth).reversed()).forEach(a -> out.add(new Line("" + a.id(),
                        Component.translatable(a.realm().key()), tr("depth.short", a.depth()), 0xFF000000 | VIOLET)));
            }
            case 1 -> {
                for (Row.Mode m : Row.Mode.values()) {
                    int medal = s.medal(m);
                    out.add(new Line(m.id, m.label(), medal == 0 ? Component.empty() : Row.medalName(medal).copy().withColor(Row.medalColor(medal)),
                            0xFF000000 | Row.medalColor(medal)));
                }
            }
            case 2 -> {
                for (Honor h : Honor.values()) {
                    boolean own = s.owns(h.id);
                    out.add(new Line(h.id, own ? h.label() : Component.translatable("nameless.myhunterxh." + h.id), own ? worn(s.title().equals(h.id))
                            : h.price > 0 ? Component.literal("" + h.price) : Component.literal("—"), own ? 0xFF000000 | h.color : OFF));
                }
            }
            default -> {
                for (Goods good : Goods.values()) out.add(new Line(good.id, good.label(), Component.literal("" + good.price), EDGE));
                for (Tint t : Tint.values()) {
                    boolean own = s.owns(t.id);
                    if (!own && t.price == 0) continue; // no se vende: lo deja otra cosa
                    out.add(new Line(t.id, t.label(), own ? worn(s.tint().equals(t.id)) : Component.literal("" + t.price), 0xFF000000 | t.color));
                }
                for (BossDef b : Bosses.ordered()) {
                    boolean own = s.trophies().contains(b.id());
                    out.add(new Line("trophy_" + b.id(), trophy(b.id()).getHoverName(), own ? Component.literal("" + Ashes.TROPHY) : Component.literal("—"), own ? GOLD : OFF));
                }
            }
        }
        list = out;
    }

    private static Component worn(boolean on) { return on ? tr("worn").copy().withColor(GOOD & 0xFFFFFF) : Component.literal("✔"); }

    private static ItemStack trophy(String boss) { return new ItemStack(ModBlocks.TROPHIES.get(boss).get()); }

    @Override protected int count() { return list.size(); }
    @Override protected int headH() { return HEAD + 20; }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        tabs(g, List.of(tr("tab.trip"), tr("tab.row"), tr("tab.titles"), tr("tab.ash")), tab, x, y, TAB_W, mouseX, mouseY);
        Component ash = tr("ash.have", state().ash());
        g.drawString(this.font, ash, x + w - this.font.width(ash), y + 4, ASH, false);
    }

    @Override
    protected boolean headClick(double mx, double my) {
        int at = tabAt(4, left() + 8, top() + HEAD, TAB_W, mx, my);
        if (at < 0) return false;
        click();
        tab = at;
        sel = scroll = 0;
        tick();
        return true;
    }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        Line l = list.get(i);
        cell(g, x, y, w, h, on, hover, l.color);
        int side = this.font.width(l.side);
        boolean closed = l.color == OFF;
        NenUI.fitText(g, this.font, l.name, x + 7, y + 5, w - 16 - side, on ? GOLD : closed ? DIM : TEXT);
        g.drawString(this.font, l.side, x + w - 5 - side, y + 5, closed ? OFF : DIM, false);
    }

    // ── La ficha ──────────────────────────────────────────────────────────────

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        String id = list.get(i).id;
        switch (tab) {
            case 0 -> trip(g, id, x, y, w);
            case 1 -> line(g, Row.Mode.byId(id), x, y, w, mouseX, mouseY);
            case 2 -> title(g, Honor.byId(id), x, y, w, mouseX, mouseY);
            default -> goods(g, id, x, y, w, mouseX, mouseY);
        }
    }

    /** Desde arriba: los anillos de hondura, las grietas cerradas y dónde estás. */
    private void trip(GuiGraphics g, String id, int x, int y, int w) {
        NamelessState s = state();
        int size = 112, cx = x + size / 2, cy = y + size / 2;
        stage(g, x, y, w, size, VIOLET);
        int deepest = Math.max(4, Math.max(s.best(), s.anchors().stream().mapToInt(NamelessState.Anchor::depth).max().orElse(0))) + 1;
        double scale = (size / 2.0 - 6) / (deepest * NamelessShape.STEP);
        int every = Math.max(1, deepest / 5);
        for (int d = every; d <= deepest; d += every) NenUI.ring(g, cx, cy, (int) (d * NamelessShape.STEP * scale), 1, d <= s.gate() ? 0x60B95AFF : 0x40FF5A50);
        NenUI.disc(g, cx, cy, 2, 0xFF000000 | BONE);
        for (NamelessState.Anchor a : s.anchors()) {
            int px = cx + (int) (a.x() * scale), py = cy + (int) (a.z() * scale);
            boolean on = id.equals("" + a.id());
            if (on) NenUI.glow(g, px, py, 7, BONE, 120, 4);
            NenUI.disc(g, px, py, on ? 2 : 1, on ? GOLD : 0xFF000000 | VIOLET);
        }
        if (isHere() && this.minecraft != null && this.minecraft.player != null) {
            int px = cx + (int) (this.minecraft.player.getX() * scale), py = cy + (int) (this.minecraft.player.getZ() * scale);
            NenUI.ring(g, px, py, 3 + (int) (net.minecraft.Util.getMillis() / 250 % 3), 1, 0xFF8FE6A0);
        }
        int tx = x + size + 8, tw = w - size - 14, ty = y + 8;
        ty = mark(g, tr("mark.best"), "" + s.best(), tx, ty, tw);
        ty = mark(g, tr("mark.rifts"), "" + s.anchors().size(), tx, ty, tw);
        ty = mark(g, tr("mark.streak"), "" + s.streak(), tx, ty, tw);
        mark(g, tr("mark.gate"), "" + s.gate(), tx, ty, tw);
        NamelessState.Anchor a = id.equals("hub") ? null : s.anchor(Long.parseLong(id));
        ty = y + size + 7;
        g.drawString(this.font, a == null ? tr("hub") : Component.translatable(a.realm().key()), x, ty, GOLD, false);
        lines(g, a == null ? tr("hub.text") : tr("anchor.text", a.depth(), a.x(), a.z()), x, ty + 12, w, 3, DIM);
    }

    private int mark(GuiGraphics g, Component what, String value, int x, int y, int w) {
        NenUI.fitText(g, this.font, what, x, y, w, DIM);
        g.drawString(this.font, value, x, y + 11, GOLD, false);
        return y + 26;
    }

    private void line(GuiGraphics g, Row.Mode mode, int x, int y, int w, int mouseX, int mouseY) {
        if (mode == null) return;
        NamelessState s = state();
        int color = mode == Row.Mode.LINE ? 0xE0A95C : mode == Row.Mode.TWISTED ? VIOLET : 0xE0263C;
        stage(g, x, y, w, 84, color);
        List<BossDef> all = Bosses.ordered();
        int each = (w - 8) / all.size();
        for (int i = 0; i < all.size(); i++) {
            // La torcida los enseña desordenados.
            int slot = mode == Row.Mode.TWISTED ? (i * 3 + 2) % 7 : i;
            row[i].render(g, all.get(i).id(), x + 4 + slot * each, y + 12 + (mode == Row.Mode.ENDLESS ? (6 - i) * 3 : 0), x + 4 + slot * each + each, y + 82, mouseX, mouseY);
        }
        int ty = lines(g, tr("row." + mode.id + ".text"), x, y + 91, w, 4, TEXT) + 5;
        int medal = s.medal(mode), record = s.record(mode);
        g.drawString(this.font, tr("row.mark"), x, ty, DIM, false);
        Component best = record == 0 ? tr("row.none") : mode == Row.Mode.ENDLESS ? tr("row.count", record) : Component.literal(Row.time(record));
        g.drawString(this.font, best, x + 60, ty, record == 0 ? OFF : GOLD, false);
        if (medal > 0) g.drawString(this.font, Row.medalName(medal), x + 60 + this.font.width(best) + 8, ty, 0xFF000000 | Row.medalColor(medal), false);
        lines(g, tr("row." + mode.id + ".medals", Row.time(Row.limit(mode, false)), Row.time(Row.limit(mode, true))), x, ty + 12, w, 2, OFF);
    }

    private void title(GuiGraphics g, Honor honor, int x, int y, int w, int mouseX, int mouseY) {
        if (honor == null) return;
        NamelessState s = state();
        stage(g, x, y, w, 104, honor.color);
        NenUI.playerIn(g, x + w / 2 - 40, y + 24, x + w / 2 + 40, y + 102, 32, mouseX, mouseY);
        String name = this.minecraft == null || this.minecraft.player == null ? "" : this.minecraft.player.getGameProfile().getName();
        Component full = Component.literal(name + " · ").append(honor.label());
        int tw = this.font.width(full), room = w - 16;
        g.fill(x + (w - Math.min(tw, room)) / 2 - 3, y + 7, x + (w + Math.min(tw, room)) / 2 + 3, y + 19, 0x80000000);
        NenUI.fitText(g, this.font, full, x + (w - Math.min(tw, room)) / 2, y + 9, room, TEXT);
        int ty = y + 112;
        g.drawString(this.font, honor.label(), x, ty, TEXT, false);
        if (honor.price > 0) {
            if (!s.owns(honor.id)) need(g, tr("ash.name"), s.ash() + "/" + honor.price, s.ash() >= honor.price, x, ty + 13, w);
            else lines(g, tr("title.bought"), x, ty + 13, w, 2, DIM);
        } else {
            lines(g, honor.how(), x, ty + 13, w, 3, s.owns(honor.id) ? GOOD : DIM);
        }
    }

    private void goods(GuiGraphics g, String id, int x, int y, int w, int mouseX, int mouseY) {
        NamelessState s = state();
        Tint tint = Tint.byId(id);
        Goods good = Goods.byId(id);
        int ty = y + 112;
        if (tint != null) {
            stage(g, x, y, w, 104, tint.color);
            float t = net.minecraft.Util.getMillis() % 100_000 / 1000.0F;
            NenUI.glow(g, x + w / 2, y + 58, 40, tint.color, 120, 9);
            for (int i = 0; i < 26; i++) { // chispas que suben alrededor
                float up = (t * 0.45F + i * 0.137F) % 1, a = i * 2.4F + t * 0.6F;
                int px = x + w / 2 + (int) (Math.cos(a) * (15 + 5 * up)), py = y + 98 - (int) (up * 84), size = up > 0.7F ? 1 : 2;
                g.fill(px, py, px + size, py + size + 1, NenUI.withAlpha(tint.color, (int) (220 * (1 - up))));
            }
            NenUI.playerIn(g, x + w / 2 - 40, y + 12, x + w / 2 + 40, y + 102, 36, mouseX, mouseY);
            g.drawString(this.font, tint.label(), x, ty, 0xFF000000 | NenUI.lerp(0xFF000000 | tint.color, 0xFFFFFFFF, 0.25F), false);
            if (s.owns(id)) lines(g, tr("tint.own"), x, ty + 13, w, 2, DIM);
            else {
                int ny = need(g, tr("ash.name"), s.ash() + "/" + tint.price, s.ash() >= tint.price, x, ty + 13, w);
                if (!tint.boss.isEmpty()) need(g, tr("tint.boss", Bosses.byId(tint.boss).type().get().getDescription()), "", s.trophies().contains(tint.boss), x, ny, w);
            }
            return;
        }
        String boss = id.startsWith("trophy_") ? id.substring(7) : "";
        ItemStack icon = good != null ? good.icon() : trophy(boss);
        stage(g, x, y, w, 104, good != null ? BONE : 0xE0A95C);
        showcase(g, icon, x + w / 2, y + 54, good != null ? 48 : 64, good != null ? BONE : 0xE0A95C);
        g.drawString(this.font, good != null ? good.label() : icon.getHoverName(), x, ty, GOLD, false);
        ty = lines(g, good != null ? good.text() : tr("trophy.text"), x, ty + 13, w, 2, DIM) + 2;
        int price = good != null ? good.price : Ashes.TROPHY;
        ty = need(g, tr("ash.name"), s.ash() + "/" + price, s.ash() >= price, x, ty, w);
        if (good == null) need(g, tr("tint.boss", Bosses.byId(boss).type().get().getDescription()), "", s.trophies().contains(boss), x, ty, w);
    }

    // ── Los botones ───────────────────────────────────────────────────────────

    @Override
    protected List<Act> acts() {
        if (list.isEmpty() || sel >= list.size()) return List.of();
        NamelessState s = state();
        String id = list.get(sel).id;
        int x = detailX(), w = detailW(), y = top() + H - 28, half = (w - 6) / 2;
        if (tab == 0) {
            boolean hub = id.equals("hub");
            Component to = !isHere() && hub ? tr("enter") : tr("travel");
            return List.of(new Act(to, x, y, half, 18, true, () -> go(hub ? isHere() ? "hub" : "enter" : "anchor:" + id)),
                    new Act(tr("leave"), x + half + 6, y, half, 18, isHere(), () -> go("leave")));
        }
        if (tab == 1) {
            boolean open = id.equals(Row.Mode.LINE.id) || s.medal(Row.Mode.LINE) > 0;
            return List.of(new Act(open ? tr("row.start") : tr("row.first", Row.Mode.LINE.label()), x, y, w, 18, open, () -> go("row:" + id)));
        }
        Honor honor = Honor.byId(id);
        Tint tint = Tint.byId(id);
        if ((honor != null || tint != null) && s.owns(id)) {
            boolean on = s.title().equals(id) || s.tint().equals(id);
            return List.of(new Act(on ? tr("take_off") : tr("wear"), x, y, w, 18, true, () -> send("wear:" + id)));
        }
        if (honor != null && honor.price == 0) return List.of();
        Goods good = Goods.byId(id);
        int price = honor != null ? honor.price : tint != null ? tint.price : good != null ? good.price : Ashes.TROPHY;
        boolean may = tint != null ? tint.boss.isEmpty() || s.trophies().contains(tint.boss) : honor != null || good != null || s.trophies().contains(id.substring(7));
        return List.of(new Act(tr("buy", price), x, y, w, 18, may && s.ash() >= price, () -> send("buy:" + id)));
    }
}
