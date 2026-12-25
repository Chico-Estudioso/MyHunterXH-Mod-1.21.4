package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.robe.RobeLooks;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.SaveRobePacket;
import com.myhunterxh.robe.RobeCut;
import com.myhunterxh.robe.RobeDesign;
import com.myhunterxh.robe.RobeDraft;
import com.myhunterxh.robe.RobeExtra;
import com.myhunterxh.robe.RobeMotif;
import com.myhunterxh.robe.RobePalette;
import com.myhunterxh.robe.RobePattern;
import com.myhunterxh.robe.RobeState;
import com.myhunterxh.robe.RobeZone;
import com.myhunterxh.robe.Sticker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * El vestuario: el taller donde se pinta la túnica, sus motivos, sus pegatinas y qué se enseña de lo que se lleva puesto. La figura
 * de la izquierda es el propio jugador con lo que se está pintando. Se guarda solo al cerrar.
 */
public class RobeScreen extends NenScreen {

    private static final int W = 456, H = 252;
    private static final int STAGE_W = 112, STAGE_H = 150;
    private static final int ART_X = 126, ART_Y = 61, ART_W = 202, ART_H = 184;
    private static final int SIDE_X = 334, SIDE_W = 114;
    private static final int INK_W = 14, INK_H = 11;
    private static final int GRID = 22, GRID_COLS = 5;
    private static final int ROW_H = 21;

    public enum Tab { PAINT, MOTIF, STICKERS, WARDROBE }

    private enum Tool {
        PENCIL(1), BRUSH(3), BUCKET(0), ERASER(2), PICKER(0);

        final int size;

        Tool(int size) { this.size = size; }
    }

    /** Se recuerdan entre aperturas. */
    private static Tab tab = Tab.PAINT;
    private static Tool tool = Tool.BRUSH;
    private static byte ink = RobePalette.pixel(1, 2), ground;
    private static boolean mirror = true, both = true;

    private RobeZone zone = RobeZone.BODY;
    private RobeDraft draft;
    private boolean owned, worn, shared;
    /** ¿Hay un clan al que vestir? */
    private boolean clan;
    private final Set<RobeExtra> hidden = EnumSet.noneOf(RobeExtra.class);
    /** Qué color se elige en Motivos: el del dibujo o el del fondo. */
    private boolean choosingGround;
    private Sticker chosen = Sticker.values()[0];

    private float turn = -25;
    private boolean turning, painting;
    private int lastX, lastY, grabX, grabY;
    private Sticker dragged;

    private RobeDesign shownDesign;
    private RobeZone shownZone;
    private int[] shown;

    public RobeScreen() {
        super(tr("title"));
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) {
            draft = new RobeDraft(RobeDesign.BLANK);
            return;
        }
        RobeState robe = cap.robe();
        owned = robe.isOwned();
        worn = robe.isWorn();
        shared = robe.isShared();
        clan = robe.hasClan();
        hidden.addAll(robe.hidden());
        draft = new RobeDraft(robe.design());
    }

    /** Para las fotos: en esa pestaña y con ese dibujo. */
    public RobeScreen at(Tab t, RobeZone z, RobeDraft d, float turned) {
        tab = t;
        zone = z;
        if (d != null) draft = d;
        turn = turned;
        owned = worn = clan = true;
        return this;
    }

    /** Para las fotos: como quien todavía no tiene túnica. */
    public RobeScreen without() {
        owned = worn = clan = false;
        return this;
    }

    private static Component tr(String key, Object... args) { return Component.translatable("screen.myhunterxh.robe." + key, args); }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int sideX() { return left() + SIDE_X; }
    private Tab tab() { return owned ? tab : Tab.WARDROBE; }

    // ── El lienzo ─────────────────────────────────────────────────────────────

    private int zoom() { return Math.max(1, Math.min(ART_W / zone.w, ART_H / zone.h)); }
    private int artX() { return left() + ART_X + (ART_W - zone.w * zoom()) / 2; }
    private int artY() { return top() + ART_Y + (ART_H - zone.h * zoom()) / 2; }
    private int cellX(double mx) { return (int) Math.floor((mx - artX()) / zoom()); }
    private int cellY(double my) { return (int) Math.floor((my - artY()) / zoom()); }
    private boolean onArt(double mx, double my) { return zone.has(cellX(mx), cellY(my)); }

    /** Cómo se llama la cara del cuerpo que cae en esa columna. */
    private Component faceName(int x, int y) {
        if (zone == RobeZone.HOOD && y < 16) return tr("face.crown");
        int face = 0;
        for (int seam : zone.seams) if (x >= seam) face++;
        return tr("face." + switch (face) {
            case 1 -> zone == RobeZone.HOOD ? "face" : "front";
            case 3 -> zone == RobeZone.HOOD ? "nape" : "back";
            default -> switch (zone) { // en una manga, un lado mira hacia fuera y el otro al cuerpo
                case RIGHT_SLEEVE -> face == 0 ? "outside" : "inside";
                case LEFT_SLEEVE -> face == 0 ? "inside" : "outside";
                default -> face == 0 ? "right" : "left";
            };
        });
    }

    private int[] pixels() {
        RobeDesign now = draft.design();
        if (now != shownDesign || zone != shownZone) {
            shown = RobePattern.paint(now, zone, RobeLooks::art);
            shownDesign = now;
            shownZone = zone;
        }
        return shown;
    }

    private void art(GuiGraphics g, int mouseX, int mouseY) {
        int x0 = left() + ART_X, y0 = top() + ART_Y, z = zoom(), ax = artX(), ay = artY();
        g.fill(x0, y0, x0 + ART_W, y0 + ART_H, STAGE);
        int[] px = pixels();
        for (int y = 0; y < zone.h; y++) {
            for (int x = 0; x < zone.w; ) {
                int color = px[y * zone.w + x], from = x;
                while (x < zone.w && px[y * zone.w + x] == color) x++; // un trazo por cada tirón del mismo color
                if (color != 0) g.fill(ax + from * z, ay + y * z, ax + x * z, ay + (y + 1) * z, color);
            }
        }
        if (zone == RobeZone.HOOD) opening(g, ax, ay, z);
        for (int seam : zone.seams) g.fill(ax + seam * z, ay + (zone == RobeZone.HOOD ? 16 * z : 0), ax + seam * z + 1, ay + zone.h * z, 0x50FFFFFF);
        if (tab() == Tab.STICKERS) {
            for (RobeDesign.Placed p : draft.stickers()) {
                if (p.sticker() == chosen) outline(g, ax + p.x() * z, ay + p.y() * z, Math.min(Sticker.SIZE, zone.w - p.x()) * z, Sticker.SIZE * z, GOLD);
            }
        } else if (tab() == Tab.PAINT && onArt(mouseX, mouseY) && tool.size > 0) {
            int from = -(tool.size / 2), cx = cellX(mouseX) + from, cy = cellY(mouseY) + from;
            outline(g, ax + cx * z, ay + cy * z, tool.size * z, tool.size * z, 0xFFFFFFFF);
        }
    }

    /** El hueco de la capucha: se puede pintar, pero con este corte no hay tela. */
    private void opening(GuiGraphics g, int ax, int ay, int z) {
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (draft.cut().open(x, y) && (x + y) % 2 == 0) g.fill(ax + (16 + x) * z, ay + (16 + y) * z, ax + (17 + x) * z, ay + (17 + y) * z, 0xC00E1120);
            }
        }
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y, color);
        g.fill(x - 1, y + h, x + w + 1, y + h + 1, color);
        g.fill(x - 1, y, x, y + h, color);
        g.fill(x + w, y, x + w + 1, y + h, color);
    }

    // ── Dibujo ────────────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        INenCapability cap = ClientNenData.localPlayer();
        Player me = this.minecraft == null ? null : this.minecraft.player;
        if (cap == null || me == null) return;
        int l = left(), t = top();
        frame(g, l, t, W, H, this.title, closeLabel(), mouseX, mouseY);

        // La figura: lo que se ve aquí es lo que verán los demás.
        cap.robe().hide(hidden);
        RobeLooks.tryOn(owned && (tab() != Tab.WARDROBE || worn) ? draft.design() : null, tab() != Tab.WARDROBE);
        stage(g, l + 8, t + 27, STAGE_W, STAGE_H, cap.auraColor());
        NenUI.playerTurned(g, l + 8, t + 27, l + 8 + STAGE_W, t + 27 + STAGE_H, 60, turn);
        Component hint = tr("turn");
        g.drawString(this.font, hint, l + 8 + (STAGE_W - this.font.width(hint)) / 2, t + 29, 0x60FFFFFF, false);

        List<Component> names = new ArrayList<>();
        for (Tab one : Tab.values()) names.add(tr("tab." + one.name().toLowerCase(Locale.ROOT)));
        tabs(g, names, tab().ordinal(), l + ART_X, t + 27, SIDE_X + SIDE_W - ART_X + 2, mouseX, mouseY);
        if (tab() == Tab.WARDROBE) {
            wardrobe(g, cap, me, mouseX, mouseY);
        } else {
            List<Component> cuts = new ArrayList<>();
            for (RobeCut c : RobeCut.values()) cuts.add(Component.translatable(c.key()));
            tabs(g, cuts, draft.cut().ordinal(), l + 8, t + 181, STAGE_W + 2, mouseX, mouseY);
            zones(g, mouseX, mouseY);
            art(g, mouseX, mouseY);
            switch (tab()) {
                case PAINT -> paint(g, mouseX, mouseY);
                case MOTIF -> motifs(g, mouseX, mouseY);
                default -> stickers(g, cap, mouseX, mouseY);
            }
        }
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partial);
    }

    private void zones(GuiGraphics g, int mouseX, int mouseY) {
        List<Component> names = new ArrayList<>();
        for (RobeZone z : RobeZone.values()) names.add(Component.translatable(z.key()));
        tabs(g, names, zone.ordinal(), left() + ART_X, top() + 44, ART_W + 2, mouseX, mouseY);
    }

    private int toolY(int i) { return top() + 44 + i / 2 * 16; }
    private int toolX(int i) { return sideX() + i % 2 * (SIDE_W / 2 + 1); }
    private static final int TOOL_W = SIDE_W / 2 - 1;
    private int inkY() { return top() + (tab() == Tab.MOTIF ? 122 : 128); }

    private void paint(GuiGraphics g, int mouseX, int mouseY) {
        for (Tool one : Tool.values()) {
            int i = one.ordinal();
            label(g, tr("tool." + one.name().toLowerCase(Locale.ROOT)), toolX(i), toolY(i), TOOL_W, one == tool, mouseX, mouseY);
        }
        swatch(g, toolX(5), toolY(5), TOOL_W, 14, ink, true);
        label(g, tr("mirror"), toolX(6), toolY(6), TOOL_W, mirror, mouseX, mouseY);
        if (zone.twin() != null) label(g, tr("both"), toolX(7), toolY(7), TOOL_W, both, mouseX, mouseY);
        inks(g, ink, mouseX, mouseY);
        int y = inkY() + (RobePalette.SHADES + 1) * INK_H + 6;
        if (onArt(mouseX, mouseY)) {
            g.drawString(this.font, faceName(cellX(mouseX), cellY(mouseY)), sideX(), y, GOLD, false);
            if (zone == RobeZone.HOOD && cellY(mouseY) >= 16 && cellX(mouseX) >= 16 && cellX(mouseX) < 32
                    && draft.cut().open(cellX(mouseX) - 16, cellY(mouseY) - 16)) lines(g, tr("hole"), sideX(), y + 11, SIDE_W, 3, DIM);
        } else {
            lines(g, tr("hint.paint"), sideX(), y, SIDE_W, 4, DIM);
        }
    }

    private void motifs(GuiGraphics g, int mouseX, int mouseY) {
        for (RobeMotif m : RobeMotif.values()) label(g, Component.translatable(m.key()), toolX(m.ordinal()), toolY(m.ordinal()), TOOL_W, false, mouseX, mouseY);
        int y = top() + 97;
        for (int i = 0; i < 2; i++) {
            boolean on = choosingGround == (i == 0);
            int x = toolX(i);
            cell(g, x, y, TOOL_W, 20, on, hit(mouseX, mouseY, x, y, TOOL_W, 20), on ? GOLD : EDGE);
            swatch(g, x + 5, y + 5, 10, 10, i == 0 ? ground : ink, false);
            NenUI.fitText(g, this.font, tr(i == 0 ? "ground" : "drawing"), x + 18, y + 6, TOOL_W - 20, on ? GOLD : TEXT);
        }
        inks(g, choosingGround ? ground : ink, mouseX, mouseY);
        lines(g, tr("hint.motif"), sideX(), inkY() + (RobePalette.SHADES + 1) * INK_H + 6, SIDE_W, 4, DIM);
    }

    private void label(GuiGraphics g, Component text, int x, int y, int w, boolean on, int mouseX, int mouseY) {
        boolean hover = hit(mouseX, mouseY, x, y, w, 14);
        cell(g, x, y, w, 14, on, hover, on ? GOLD : EDGE);
        NenUI.fitText(g, this.font, text, x + 6, y + 3, w - 8, on ? GOLD : hover ? TEXT : DIM);
    }

    private static void swatch(GuiGraphics g, int x, int y, int w, int h, byte pixel, boolean framed) {
        if (framed) g.fill(x, y, x + w, y + h, EDGE);
        int in = framed ? 1 : 0;
        g.fill(x + in, y + in, x + w - in, y + h - in, 0xFF000000 | RobePalette.color(pixel));
    }

    /** Los cuarenta colores, un color por columna, y debajo la tela sin pintar. */
    private void inks(GuiGraphics g, byte on, int mouseX, int mouseY) {
        int x0 = sideX(), y0 = inkY();
        for (int hue = 0; hue < RobePalette.HUES; hue++) {
            for (int shade = 0; shade < RobePalette.SHADES; shade++) {
                int x = x0 + hue * INK_W, y = y0 + shade * INK_H;
                byte pixel = RobePalette.pixel(hue, shade);
                swatch(g, x, y, INK_W - 1, INK_H - 1, pixel, false);
                if (pixel == on) outline(g, x, y, INK_W - 1, INK_H - 1, 0xFFFFFFFF);
                else if (hit(mouseX, mouseY, x, y, INK_W, INK_H)) outline(g, x, y, INK_W - 1, INK_H - 1, GOLD);
            }
        }
        int y = y0 + RobePalette.SHADES * INK_H, w = RobePalette.HUES * INK_W - 1;
        swatch(g, x0, y, w, INK_H - 1, (byte) 0, false);
        if (on == 0) outline(g, x0, y, w, INK_H - 1, 0xFFFFFFFF);
        g.drawString(this.font, tr("cloth"), x0 + (w - this.font.width(tr("cloth"))) / 2, y + 1, DIM, false);
    }

    /** El color en ese punto de la paleta, o -1. */
    private int inkAt(double mx, double my) {
        int hue = (int) Math.floor((mx - sideX()) / INK_W), shade = (int) Math.floor((my - inkY()) / INK_H);
        if (hue < 0 || hue >= RobePalette.HUES || shade < 0 || shade > RobePalette.SHADES) return -1;
        return shade == RobePalette.SHADES ? 0 : RobePalette.pixel(hue, shade);
    }

    private void stickers(GuiGraphics g, INenCapability cap, int mouseX, int mouseY) {
        for (Sticker s : Sticker.values()) {
            int x = sideX() + s.ordinal() % GRID_COLS * GRID, y = top() + 44 + s.ordinal() / GRID_COLS * GRID;
            boolean mine = cap.robe().earned().contains(s), on = draft.stickers().stream().anyMatch(p -> p.sticker() == s);
            g.fill(x, y, x + GRID - 2, y + GRID - 2, s == chosen ? CELL_ON : CELL);
            if (on) g.fill(x, y + GRID - 3, x + GRID - 2, y + GRID - 2, GOOD);
            if (s == chosen) outline(g, x, y, GRID - 2, GRID - 2, GOLD);
            else if (hit(mouseX, mouseY, x, y, GRID - 2, GRID - 2)) outline(g, x, y, GRID - 2, GRID - 2, EDGE);
            sticker(g, s, x + 1, y + 1, 18, mine ? 0xFFFFFFFF : 0xFF26222E);
        }
        int y = top() + 44 + 4 * GRID + 4;
        boolean mine = cap.robe().earned().contains(chosen);
        NenUI.fitText(g, this.font, Component.translatable(chosen.key()), sideX(), y, SIDE_W, mine ? GOLD : OFF);
        lines(g, Component.translatable(chosen.key() + ".how"), sideX(), y + 12, SIDE_W, 3, mine ? TEXT : DIM);
        g.drawString(this.font, tr("sewn", draft.stickers().size(), Sticker.MAX), sideX(), y + 46, DIM, false);
        lines(g, tr("hint.stickers"), sideX(), y + 80, SIDE_W, 3, DIM);
    }

    private static void sticker(GuiGraphics g, Sticker s, int x, int y, int size, int tint) {
        int side = Sticker.SIZE;
        g.blit(RenderType::guiTextured, RobeLooks.STICKERS, x, y, s.ordinal() * side, 0, size, size, side, side, Sticker.values().length * side, side, tint);
    }

    // ── Vestuario ─────────────────────────────────────────────────────────────

    /** Una fila: la túnica, lo que se puede esconder y, si hay clan, su gente. */
    private int rowY(int i) { return top() + 46 + i * ROW_H; }

    private static final int CLAN_ROW = 1 + RobeExtra.values().length;

    private int rows() { return owned && clan ? CLAN_ROW + 1 : CLAN_ROW; }

    private void wardrobe(GuiGraphics g, INenCapability cap, Player me, int mouseX, int mouseY) {
        int x = left() + ART_X, w = SIDE_X + SIDE_W - ART_X;
        row(g, 0, new ItemStack(ModItems.HUNTER_ROBE.get()), tr("robe"), owned ? tr(worn ? "worn" : "stored") : tr("none"), owned && worn, owned, x, w, mouseX, mouseY);
        for (RobeExtra e : RobeExtra.values()) {
            ItemStack stack = switch (e) {
                case HELMET -> me.getItemBySlot(EquipmentSlot.HEAD);
                case CHEST -> me.getItemBySlot(EquipmentSlot.CHEST);
                case LEGS -> me.getItemBySlot(EquipmentSlot.LEGS);
                case BOOTS -> me.getItemBySlot(EquipmentSlot.FEET);
                case CAPE -> new ItemStack(Items.ELYTRA);
            };
            boolean seen = !hidden.contains(e);
            row(g, 1 + e.ordinal(), stack, Component.translatable(e.key()), tr(seen ? "seen" : "hidden"), seen, true, x, w, mouseX, mouseY);
        }
        if (rows() > CLAN_ROW) row(g, CLAN_ROW, new ItemStack(ModBlocks.CLAN_BANNER.get()), tr("clan"), tr(shared ? "clan.on" : "clan.off"), shared, true, x, w, mouseX, mouseY);
        int y = rowY(rows()) + 5;
        if (!owned) lines(g, tr("craft"), x, y, w, 4, TEXT);
        else lines(g, tr(rows() > CLAN_ROW && hit(mouseX, mouseY, x, rowY(CLAN_ROW), w, ROW_H - 2) ? "hint.clan" : "hint.wardrobe"), x, y, w, 4, DIM);
    }

    private void row(GuiGraphics g, int i, ItemStack icon, Component name, Component state, boolean on, boolean live, int x, int w, int mouseX, int mouseY) {
        int y = rowY(i);
        boolean hover = live && hit(mouseX, mouseY, x, y, w, ROW_H - 2);
        cell(g, x, y, w, ROW_H - 2, false, hover, on ? GOOD : OFF);
        if (!icon.isEmpty()) item(g, icon, x + 6, y + 1, 16);
        g.drawString(this.font, name, x + 28, y + 6, hover ? GOLD : TEXT, false);
        g.drawString(this.font, state, x + w - 8 - this.font.width(state), y + 6, on ? GOOD : DIM, false);
    }

    // ── Botones ───────────────────────────────────────────────────────────────

    @Override
    protected List<Act> acts() {
        List<Act> out = new ArrayList<>();
        int l = left(), t = top();
        if (tab() == Tab.WARDROBE) return out;
        out.add(new Act(tr(draft.collar() ? "collar.on" : "collar.off"), l + 8, t + 199, STAGE_W, 15, true, () -> {
            draft.mark();
            draft.setCollar(!draft.collar());
        }));
        int half = STAGE_W / 2 - 1;
        out.add(new Act(tr("undo"), l + 8, t + 217, half, 15, draft.canUndo(), draft::undo));
        out.add(new Act(tr("redo"), l + 8 + half + 2, t + 217, half, 15, draft.canRedo(), draft::redo));
        if (tab() == Tab.STICKERS) {
            boolean on = draft.stickers().stream().anyMatch(p -> p.sticker() == chosen);
            INenCapability cap = ClientNenData.localPlayer();
            boolean mine = cap != null && cap.robe().earned().contains(chosen);
            out.add(new Act(tr(on ? "unstick" : "stick"), sideX(), t + 44 + 4 * GRID + 62, SIDE_W, 16,
                    on || mine && draft.stickers().size() < Sticker.MAX, this::toggleSticker));
        }
        return out;
    }

    private void toggleSticker() {
        boolean on = draft.stickers().stream().anyMatch(p -> p.sticker() == chosen);
        draft.mark();
        if (on) draft.unstick(chosen);
        else draft.stick(chosen, 10, 6 + draft.stickers().size() * (Sticker.SIZE + 1)); // delante y centrada, una bajo otra
        zone = RobeZone.BODY;
    }

    // ── Ratón y teclado ───────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();
        if (inBackChip(mx, my, l + 6, t + 3, closeLabel())) {
            onClose();
            return true;
        }
        if (press(mx, my)) return true;
        if (hit(mx, my, l + 8, t + 27, STAGE_W, STAGE_H)) return turning = true;
        int on = tabAt(Tab.values().length, l + ART_X, t + 27, SIDE_X + SIDE_W - ART_X + 2, mx, my);
        if (on >= 0 && owned) {
            click();
            tab = Tab.values()[on];
            if (tab == Tab.STICKERS) zone = RobeZone.BODY;
            return true;
        }
        if (tab() == Tab.WARDROBE) return clickWardrobe(mx, my);
        int cut = tabAt(RobeCut.values().length, l + 8, t + 181, STAGE_W + 2, mx, my);
        if (cut >= 0) {
            click();
            draft.mark();
            draft.setCut(RobeCut.values()[cut]);
            return true;
        }
        int z = tabAt(RobeZone.values().length, l + ART_X, t + 44, ART_W + 2, mx, my);
        if (z >= 0) {
            click();
            zone = RobeZone.values()[z];
            return true;
        }
        boolean done = switch (tab()) {
            case PAINT -> clickPaint(mx, my, button);
            case MOTIF -> clickMotif(mx, my);
            default -> clickStickers(mx, my);
        };
        return done || super.mouseClicked(mx, my, button);
    }

    private boolean clickWardrobe(double mx, double my) {
        for (int i = 0; i < rows(); i++) {
            if (!hit(mx, my, left() + ART_X, rowY(i), SIDE_X + SIDE_W - ART_X, ROW_H - 2)) continue;
            if (i == 0) {
                if (!owned) return true;
                worn = !worn;
            } else if (i == CLAN_ROW) {
                shared = !shared;
            } else {
                RobeExtra e = RobeExtra.values()[i - 1];
                if (!hidden.remove(e)) hidden.add(e);
            }
            click();
            return true;
        }
        return false;
    }

    private boolean clickPaint(double mx, double my, int button) {
        for (int i = 0; i < 8; i++) {
            if (i == 5 || !hit(mx, my, toolX(i), toolY(i), TOOL_W, 14)) continue;
            click();
            if (i < 5) tool = Tool.values()[i];
            else if (i == 6) mirror = !mirror;
            else if (zone.twin() != null) both = !both;
            return true;
        }
        int color = inkAt(mx, my);
        if (color >= 0) {
            ink = (byte) color;
            if (tool == Tool.ERASER || tool == Tool.PICKER) tool = Tool.BRUSH; // con un color en la mano, se pinta
            return true;
        }
        if (!onArt(mx, my)) return false;
        int x = cellX(mx), y = cellY(my);
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT || tool == Tool.PICKER) {
            ink = draft.get(zone, x, y);
            return true;
        }
        draft.mark();
        if (tool == Tool.BUCKET) {
            draft.fill(zone, x, y, ink, mirror, both);
            return true;
        }
        painting = true;
        lastX = x;
        lastY = y;
        draft.dab(zone, x, y, tool.size, tool == Tool.ERASER ? 0 : ink, mirror, both);
        return true;
    }

    private boolean clickMotif(double mx, double my) {
        for (RobeMotif m : RobeMotif.values()) {
            if (!hit(mx, my, toolX(m.ordinal()), toolY(m.ordinal()), TOOL_W, 14)) continue;
            click();
            draft.mark();
            draft.apply(m, ground, ink);
            return true;
        }
        for (int i = 0; i < 2; i++) {
            if (!hit(mx, my, toolX(i), top() + 97, TOOL_W, 20)) continue;
            click();
            choosingGround = i == 0;
            return true;
        }
        int color = inkAt(mx, my);
        if (color < 0) return false;
        if (choosingGround) ground = (byte) color;
        else ink = (byte) color;
        return true;
    }

    private boolean clickStickers(double mx, double my) {
        for (Sticker s : Sticker.values()) {
            if (!hit(mx, my, sideX() + s.ordinal() % GRID_COLS * GRID, top() + 44 + s.ordinal() / GRID_COLS * GRID, GRID - 2, GRID - 2)) continue;
            click();
            chosen = s;
            return true;
        }
        if (zone != RobeZone.BODY || !onArt(mx, my)) return false;
        RobeDesign.Placed p = draft.stickerAt(cellX(mx), cellY(my));
        if (p == null) return true;
        draft.mark();
        chosen = dragged = p.sticker();
        grabX = Math.floorMod(cellX(mx) - p.x(), zone.w);
        grabY = cellY(my) - p.y();
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (turning) {
            turn += (float) dx * 1.6F;
        } else if (painting) {
            int x = cellX(mx), y = cellY(my);
            draft.stroke(zone, lastX, lastY, x, y, tool.size, tool == Tool.ERASER ? 0 : ink, mirror, both);
            lastX = x;
            lastY = y;
        } else if (dragged != null) {
            draft.stick(dragged, cellX(mx) - grabX, cellY(my) - grabY);
        } else {
            return super.mouseDragged(mx, my, button, dx, dy);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        turning = painting = false;
        dragged = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (Screen.hasControlDown() && (key == GLFW.GLFW_KEY_Z || key == GLFW.GLFW_KEY_Y)) {
            if (key == GLFW.GLFW_KEY_Y || Screen.hasShiftDown()) draft.redo();
            else draft.undo();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Se cierre como se cierre, lo pintado se guarda. */
    @Override
    public void removed() {
        RobeLooks.stopTrying();
        if (this.minecraft != null && this.minecraft.getConnection() != null) PacketDistributor.sendToServer(SaveRobePacket.of(draft.design(), worn, shared, hidden));
        super.removed();
    }
}
