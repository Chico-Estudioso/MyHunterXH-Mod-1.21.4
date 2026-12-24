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
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * El mapa de la isla: el plano a la izquierda, con los lugares pulsables, y a la derecha la ficha del lugar elegido con
 * quien lo atiende en 3D (o el jefe que abre esa zona, si está cerrada).
 */
public class IslandMapScreen extends NenScreen {

    private static final int W = 440;
    private static final int H = 245;
    private static final int MAP = H - HEAD - 8;
    private static final int PAD = 8;
    /** Sin premio, bronce, plata y oro. */
    private static final int[] MEDALS = {0xFF4A4658, 0xFFCD7F32, 0xFFC8D0DC, 0xFFFFD23C};

    private static final ResourceLocation TEXTURE = MyHunterXH.id("island_chart");
    /** El plano no cambia: se calcula en otro hilo la primera vez y se guarda. */
    private static CompletableFuture<IslandChart> chart;
    private static int painted = -1;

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
    private int panelX() { return left() + PAD + MAP + 12; }
    private int panelW() { return W - MAP - PAD * 2 - 12; }

    private boolean open(IslandZone zone) { return (data.open() >> zone.ordinal() & 1) != 0; }
    private int grade(IslandZone zone) { return data.grades() >> (2 * zone.ordinal()) & 3; }

    private int px(double x) { return left() + PAD + (int) Math.round(IslandChart.u(x) * MAP); }
    private int py(double z) { return top() + HEAD + (int) Math.round(IslandChart.v(z) * MAP); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        frame(g, left(), top(), W, H, this.title, closeLabel(), mouseX, mouseY);
        renderMap(g, mouseX, mouseY);
        renderPanel(g, mouseX, mouseY);
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    // ── El plano ──────────────────────────────────────────────────────────────

    private void renderMap(GuiGraphics g, int mouseX, int mouseY) {
        int x = left() + PAD, y = top() + HEAD;
        g.fill(x - 1, y - 1, x + MAP + 1, y + MAP + 1, EDGE);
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
        int x = panelX(), y = top() + HEAD, w = panelW();
        boolean open = open(selected.zone), training = selected.kind == IslandSite.Kind.TRAINING;
        int color = !open ? BAD : training ? 0xFF000000 | IslandTraining.of(selected.zone).attribute.getColor() : GOLD;
        stage(g, x, y, w, STAGE_H, color);
        actor.render(g, actorId(), x + 6, y + 4, x + w - 6, y + STAGE_H - 3, mouseX, mouseY);
        if (selected.id.equals(data.here())) {
            Component here = Component.translatable("island.myhunterxh.here");
            g.drawString(this.font, here, x + w - 5 - this.font.width(here), y + 5, GOOD, true);
        }

        int ty = y + STAGE_H + 8;
        g.drawString(this.font, Component.translatable(selected.key()), x, ty, GOLD, false);
        Component zone = Component.translatable(selected.zone.key());
        g.drawString(this.font, zone, x + w - this.font.width(zone), ty, DIM, false);
        ty += 14;
        if (!open) {
            lines(g, Component.translatable("island.myhunterxh.zone_locked", Component.translatable(selected.zone.key()),
                    Component.translatable("entity.myhunterxh." + selected.zone.boss)), x, ty, w, 4, BAD);
            return;
        }
        if (!training) {
            ty = lines(g, Component.translatable(selected.key() + ".desc"), x, ty, w, 5, TEXT);
        } else {
            IslandTraining lesson = IslandTraining.of(selected.zone);
            ty = lines(g, Component.translatable("training.myhunterxh." + selected.zone.id + ".short"), x, ty, w, 2, TEXT) + 4;
            g.drawString(this.font, Component.translatable(lesson.attribute.key()), x, ty, color, false);
            int grade = grade(selected.zone);
            Component medal = Component.translatable("training.myhunterxh.grade" + grade);
            g.drawString(this.font, medal, x + w - this.font.width(medal), ty, grade == 0 ? DIM : MEDALS[grade], false);
            if (grade > 0) NenUI.disc(g, x + w - this.font.width(medal) - 9, ty + 3, 4, MEDALS[grade]);
            boolean done = (data.doneToday() >> selected.zone.ordinal() & 1) != 0;
            g.drawString(this.font, Component.translatable(done ? "island.myhunterxh.done_today" : "island.myhunterxh.pays_today"),
                    x, ty + 12, done ? DIM : GOOD, false);
        }
        // Por qué no se puede viajar, justo encima del botón apagado.
        if (!selected.id.equals(data.here()) && !canTravel()) {
            lines(g, Component.translatable(data.here().isEmpty() ? "island.myhunterxh.travel_where" : "island.myhunterxh.travel_poor",
                    data.travelCost()), x, top() + H - 50, w, 2, BAD);
        }
    }

    private static final int STAGE_H = 92;

    private boolean canTravel() {
        INenCapability cap = ClientNenData.localPlayer();
        return !selected.id.equals(data.here()) && !data.here().isEmpty() && open(selected.zone)
                && cap != null && cap.getJenny() >= data.travelCost();
    }

    private Act act(Component label, String action, int x, int w, boolean active) {
        return new Act(label, x, top() + H - 26, w, 18, active, () -> {
            PacketDistributor.sendToServer(new IslandMapActionPacket(action));
            onClose();
        });
    }

    @Override
    protected List<Act> acts() {
        int x = panelX(), w = panelW(), half = (w - 4) / 2;
        boolean isHere = selected.id.equals(data.here());
        if (isHere && selected.kind == IslandSite.Kind.TRAINING) {
            return List.of(act(Component.translatable("island.myhunterxh.train"), "train:" + selected.zone.id, x, w, true));
        }
        if (isHere && (selected == IslandSite.SANTUARIO || selected == IslandSite.PUERTO)) {
            return List.of(act(Component.translatable("island.myhunterxh.home"), "home", x, w, true));
        }
        if (isHere) return List.of();
        return List.of(act(Component.translatable("island.myhunterxh.guide"), "guide:" + selected.id, x, half, true),
                act(Component.translatable("island.myhunterxh.travel", data.travelCost()), "travel:" + selected.id, x + half + 4, half, canTravel()));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        if (press(mx, my)) return true;
        IslandSite site = siteAt(mx, my);
        if (site != null) {
            click();
            selected = site;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }
}
