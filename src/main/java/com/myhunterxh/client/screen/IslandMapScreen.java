package com.myhunterxh.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.dimension.island.IslandChart;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.island.training.IslandTraining;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.IslandMapActionPacket;
import com.myhunterxh.network.OpenIslandMapPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * El mapa de la isla: el plano a la izquierda, con los lugares pulsables, y a la derecha la ficha del lugar elegido con
 * quien lo atiende en 3D (o el jefe que abre esa zona, si está cerrada).
 */
public class IslandMapScreen extends NenScreen {

    private static final int W = 340;
    private static final int H = 224;
    private static final int MAP = 184;
    private static final int PAD = 8;
    private static final int TOP = 24;

    private static final int GOLD = 0xFFFFD23C;
    private static final int BORDER = 0xFFB8860B;
    private static final int TEXT = 0xFFE4E4EE;
    private static final int DIM = 0xFF9A9AAC;
    private static final int LOCKED = 0xFFE06A5A;
    /** Sin premio, bronce, plata y oro. */
    private static final int[] MEDALS = {0xFF4A4658, 0xFFCD7F32, 0xFFC8D0DC, 0xFFFFD23C};

    private static final ResourceLocation TEXTURE = MyHunterXH.id("island_chart");
    /** El plano no cambia: se calcula en otro hilo la primera vez y se guarda. */
    private static CompletableFuture<IslandChart> chart;
    private static int painted = -1;

    private record Btn(Component label, String action, int x, int y, int w, boolean enabled) {}

    private final OpenIslandMapPacket data;
    private final GuiActor actor = new GuiActor();
    private IslandSite selected;

    public IslandMapScreen(OpenIslandMapPacket data) {
        super(Component.translatable("island.myhunterxh.map"));
        this.data = data;
        IslandSite here = IslandSite.byId(data.here());
        this.selected = here == null ? IslandSite.SANTUARIO : here;
        if (chart == null) chart = CompletableFuture.supplyAsync(IslandChart::new);
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int panelX() { return left() + PAD + MAP + 8; }
    private int panelW() { return W - MAP - PAD * 2 - 8; }

    private boolean open(IslandZone zone) { return (data.open() >> zone.ordinal() & 1) != 0; }
    private int grade(IslandZone zone) { return data.grades() >> (2 * zone.ordinal()) & 3; }

    private int px(double x) { return left() + PAD + (int) Math.round(IslandChart.u(x) * MAP); }
    private int py(double z) { return top() + TOP + (int) Math.round(IslandChart.v(z) * MAP); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top();
        NenUI.cardPanel(g, l, t, W, H);
        g.drawCenteredString(this.font, this.title, l + W / 2, t + 7, GOLD);
        drawBackChip(g, l + 6, t + 4, mouseX, mouseY, "Cerrar");
        renderMap(g, mouseX, mouseY);
        renderPanel(g, mouseX, mouseY);
    }

    // ── El plano ──────────────────────────────────────────────────────────────

    private void renderMap(GuiGraphics g, int mouseX, int mouseY) {
        int x = left() + PAD, y = top() + TOP;
        g.fill(x - 1, y - 1, x + MAP + 1, y + MAP + 1, BORDER);
        g.fill(x, y, x + MAP, y + MAP, 0xFF1A2748);
        if (chart.isDone() && !chart.isCompletedExceptionally()) {
            paint(chart.join());
            g.blit(RenderType::guiTextured, TEXTURE, x, y, 0, 0, MAP, MAP, IslandChart.SIZE, IslandChart.SIZE,
                    IslandChart.SIZE, IslandChart.SIZE);
        }
        IslandSite hovered = siteAt(mouseX, mouseY);
        for (IslandSite site : IslandSite.values()) {
            int cx = px(site.x), cy = py(site.z);
            boolean strong = site == selected || site == hovered;
            boolean training = site.kind == IslandSite.Kind.TRAINING;
            NenUI.disc(g, cx, cy, strong ? 5 : 4, strong ? GOLD : 0xFF12101C);
            NenUI.disc(g, cx, cy, strong ? 4 : 3, !open(site.zone) ? 0xFF6A6478
                    : training ? MEDALS[grade(site.zone)] : 0xFF5FC8FF);
        }
        if (this.minecraft != null && this.minecraft.player != null) {
            int cx = Math.clamp(px(this.minecraft.player.getX()), x + 2, x + MAP - 3);
            int cy = Math.clamp(py(this.minecraft.player.getZ()), y + 2, y + MAP - 3);
            double yaw = Math.toRadians(this.minecraft.player.getYRot());
            NenUI.line(g, cx, cy, cx - (int) Math.round(Math.sin(yaw) * 7), cy + (int) Math.round(Math.cos(yaw) * 7), 0xFFFFFFFF);
            NenUI.disc(g, cx, cy, 2, 0xFFFF4A4A);
        }
        if (hovered != null) {
            Component name = Component.translatable(hovered.key());
            int w = this.font.width(name) + 6;
            int tx = Math.clamp(px(hovered.x) - w / 2, x, x + MAP - w), ty = py(hovered.z) - 17;
            g.fill(tx, ty, tx + w, ty + 11, 0xF0100E18);
            g.drawString(this.font, name, tx + 3, ty + 2, GOLD, false);
        }
    }

    /** Sube el plano a la gráfica solo si cambian las zonas abiertas. */
    private void paint(IslandChart c) {
        if (painted == data.open()) return;
        painted = data.open();
        NativeImage image = new NativeImage(IslandChart.SIZE, IslandChart.SIZE, false);
        for (int row = 0; row < IslandChart.SIZE; row++) {
            for (int col = 0; col < IslandChart.SIZE; col++) image.setPixel(col, row, c.color(col, row, painted));
        }
        this.minecraft.getTextureManager().register(TEXTURE, new DynamicTexture(image));
    }

    private IslandSite siteAt(double mx, double my) {
        IslandSite best = null;
        double bestDistance = 7;
        for (IslandSite site : IslandSite.values()) {
            double d = Math.hypot(mx - px(site.x), my - py(site.z));
            if (d < bestDistance) {
                best = site;
                bestDistance = d;
            }
        }
        return best;
    }

    // ── La ficha ──────────────────────────────────────────────────────────────

    /** Quien atiende el lugar o, si la zona está cerrada, el jefe que la abre. */
    private String actorId() {
        if (!open(selected.zone)) return selected.zone.boss;
        return switch (selected) {
            case SANTUARIO -> "porpora_vidente";
            case MERCADO -> "mercader_tematico";
            case PUERTO -> "aldeano_cazador";
            case CONTRATOS -> "cazador_elite";
            case PALACIO -> "porpora_centinela";
            default -> IslandTraining.of(selected.zone).teacher;
        };
    }

    private void renderPanel(GuiGraphics g, int mouseX, int mouseY) {
        int x = panelX(), y = top() + TOP, w = panelW();
        g.drawString(this.font, Component.translatable(selected.key()), x, y, GOLD, false);
        g.drawString(this.font, Component.translatable(selected.zone.key()), x, y + 10, DIM, false);

        int boxTop = y + 22, boxBottom = boxTop + 62;
        g.fill(x, boxTop, x + w, boxBottom, 0xFF0E1120);
        g.fillGradient(x, boxTop + 30, x + w, boxBottom, 0x00B8860B, 0x50B8860B);
        g.fill(x, boxBottom - 1, x + w, boxBottom, BORDER);
        actor.render(g, actorId(), x + 6, boxTop + 2, x + w - 6, boxBottom - 2, mouseX, mouseY);

        int ty = boxBottom + 5;
        if (!open(selected.zone)) {
            ty = wrap(g, Component.translatable("island.myhunterxh.zone_locked", Component.translatable(selected.zone.key()),
                    Component.translatable("entity.myhunterxh." + selected.zone.boss)), x, ty, w, 4, LOCKED);
        } else if (selected.kind == IslandSite.Kind.TRAINING) {
            IslandTraining training = IslandTraining.of(selected.zone);
            g.drawString(this.font, Component.translatable(training.attribute.key()), x, ty,
                    0xFF000000 | training.attribute.getColor(), false);
            int grade = grade(selected.zone);
            Component medal = Component.translatable("training.myhunterxh.grade" + grade);
            g.drawString(this.font, medal, x + w - this.font.width(medal), ty, MEDALS[grade] | 0xFF000000, false);
            ty = wrap(g, Component.translatable("training.myhunterxh." + selected.zone.id + ".short"), x, ty + 11, w, 2, TEXT);
            boolean done = (data.doneToday() >> selected.zone.ordinal() & 1) != 0;
            ty = wrap(g, Component.translatable(done ? "island.myhunterxh.done_today" : "island.myhunterxh.pays_today"),
                    x, ty, w, 1, done ? DIM : 0xFF8FE08F);
        } else {
            ty = wrap(g, Component.translatable(selected.key() + ".desc"), x, ty, w, 4, TEXT);
        }
        for (Btn b : buttons()) renderButton(g, b, mouseX, mouseY);
    }

    private int wrap(GuiGraphics g, Component text, int x, int y, int w, int max, int color) {
        List<FormattedCharSequence> lines = this.font.split(text, w);
        for (int i = 0; i < Math.min(max, lines.size()); i++) {
            g.drawString(this.font, lines.get(i), x, y, color, false);
            y += 10;
        }
        return y;
    }

    private List<Btn> buttons() {
        List<Btn> out = new ArrayList<>();
        int x = panelX(), w = panelW(), y = top() + TOP + MAP - 14;
        INenCapability cap = ClientNenData.localPlayer();
        boolean isHere = selected.id.equals(data.here());
        boolean canTravel = !isHere && !data.here().isEmpty() && open(selected.zone)
                && cap != null && cap.getJenny() >= data.travelCost();
        if (isHere && selected.kind == IslandSite.Kind.TRAINING) {
            out.add(new Btn(Component.translatable("island.myhunterxh.train"), "train:" + selected.zone.id, x, y, w, true));
        } else if (isHere && (selected == IslandSite.SANTUARIO || selected == IslandSite.PUERTO)) {
            out.add(new Btn(Component.translatable("island.myhunterxh.home"), "home", x, y, w, true));
        } else {
            out.add(new Btn(Component.translatable("island.myhunterxh.travel", data.travelCost()),
                    "travel:" + selected.id, x, y, w, canTravel));
        }
        out.add(new Btn(Component.translatable("island.myhunterxh.guide"), "guide:" + selected.id, x, y - 17, w, !isHere));
        return out;
    }

    private void renderButton(GuiGraphics g, Btn b, int mouseX, int mouseY) {
        boolean hover = b.enabled() && over(b, mouseX, mouseY);
        g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + 14, hover ? 0xFF332811 : 0xFF1A1622);
        g.fill(b.x(), b.y() + 13, b.x() + b.w(), b.y() + 14, b.enabled() ? BORDER : 0xFF3A3648);
        g.drawCenteredString(this.font, b.label(), b.x() + b.w() / 2, b.y() + 3,
                !b.enabled() ? 0xFF6E6E80 : hover ? GOLD : TEXT);
    }

    private static boolean over(Btn b, double mx, double my) {
        return mx >= b.x() && mx < b.x() + b.w() && my >= b.y() && my < b.y() + 14;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 4, "Cerrar")) {
            onClose();
            return true;
        }
        for (Btn b : buttons()) {
            if (b.enabled() && over(b, mx, my)) {
                PacketDistributor.sendToServer(new IslandMapActionPacket(b.action()));
                onClose();
                return true;
            }
        }
        IslandSite site = siteAt(mx, my);
        if (site != null) {
            selected = site;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
