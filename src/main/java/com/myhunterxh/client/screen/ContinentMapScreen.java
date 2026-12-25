package com.myhunterxh.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.render.Pixels;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.dimension.continent.ContinentChart;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.continent.Relief;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.expedition.Expedition;
import com.myhunterxh.expedition.ExpeditionState;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.ContinentMapActionPacket;
import com.myhunterxh.network.OpenContinentMapPacket;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * El mapa del Continente. A la izquierda, el mundo entero: se arrastra, se acerca con la rueda y se va coloreando con lo que se
 * recorre. A la derecha, la ficha del distrito o del lugar elegido, con su terreno en relieve.
 */
public class ContinentMapScreen extends NenScreen {

    private static final int W = 468, H = 258, PAD = 8;
    private static final int MAP_W = 300, MAP_H = H - HEAD - 8;
    private static final int STAGE_H = 86;
    private static final int ACCENT = 0xFFE0A95C;
    /** Cuánto se puede acercar, en veces respecto a verlo entero. */
    private static final float MAX_ZOOM = 14;

    private static final ResourceLocation TEXTURE = MyHunterXH.id("continent_chart");
    /** No cambia nunca: se calcula en otro hilo la primera vez y se guarda. */
    private static CompletableFuture<ContinentChart> chart;
    /** Con qué se pintó la última vez: si se descubre algo más, se vuelve a pintar. */
    private static int painted = -1;

    private final String here;
    /** Lo elegido: un distrito o un lugar suyo. */
    private Realm realm;
    private ContinentSite site;
    private CompletableFuture<Relief> relief;
    /** Centro de lo que se ve, en píxeles del mapa, y aumento. */
    private double u, v;
    private float zoom = 1;
    private boolean dragged;

    public ContinentMapScreen(OpenContinentMapPacket data) {
        super(Component.translatable("item.myhunterxh.continent_map"));
        this.here = data.here();
        if (chart == null) chart = CompletableFuture.supplyAsync(ContinentChart::new, Util.backgroundExecutor());
        ContinentSite at = ContinentSite.byId(here);
        INenCapability cap = ClientNenData.localPlayer();
        Realm now = cap == null ? null : Districts.now(cap);
        if (at != null) select(at);
        else select(now == null ? Realm.UMBRAL : now);
        u = v = ContinentChart.SIZE / 2.0;
    }

    private static ExpeditionState state() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? new ExpeditionState() : cap.expedition();
    }

    private void select(Realm next) {
        realm = next;
        site = null;
        double angle = Math.toRadians(next.angle), far = next.belt == Realm.Belt.OUTER ? 7_900 : 5_200;
        relief(IslandShape.CENTER_X + Math.cos(angle) * far, IslandShape.CENTER_Z + Math.sin(angle) * far, 2_900);
    }

    private void select(ContinentSite next) {
        // Una puerta de la Segunda Muralla se mira con el distrito al que da.
        realm = next.kind == ContinentSite.Kind.SEALED_GATE ? Districts.behind(next) : next.realm;
        site = next;
        relief(mapX(next), mapZ(next), next.kind == ContinentSite.Kind.WONDER || next.kind == ContinentSite.Kind.GATE ? 900 : 560);
    }

    private void relief(double x, double z, double span) {
        relief = CompletableFuture.supplyAsync(() -> new Relief(x, z, span), Util.backgroundExecutor());
    }

    // ── Dónde está cada cosa ──────────────────────────────────────────────────

    /** De un recuerdo sin encontrar solo se sabe la zona, y no de quién es. */
    private static boolean isLost(ContinentSite s) { return s.kind == ContinentSite.Kind.MEMORY && !state().hasSeal(s) && !state().isGuest(); }
    private static int mapX(ContinentSite s) { return isLost(s) ? s.zoneX() : s.x; }
    private static int mapZ(ContinentSite s) { return isLost(s) ? s.zoneZ() : s.z; }
    private static Component name(ContinentSite s) { return Component.translatable(isLost(s) ? "expedition.myhunterxh.memory.lost" : s.key()); }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int mapX() { return left() + PAD; }
    private int mapY() { return top() + HEAD; }
    private int panelX() { return mapX() + MAP_W + 8; }
    private int panelW() { return W - PAD * 2 - MAP_W - 8; }

    /** Píxeles de pantalla por píxel del mapa. */
    private double scale() { return zoom * (double) MAP_H / ContinentChart.SIZE; }
    private double sx(double x) { return mapX() + MAP_W / 2.0 + (ContinentChart.u(x) - u) * scale(); }
    private double sy(double z) { return mapY() + MAP_H / 2.0 + (ContinentChart.v(z) - v) * scale(); }

    private boolean onMap(double mx, double my) { return hit(mx, my, mapX(), mapY(), MAP_W, MAP_H); }

    /** Que nunca se pierda el mapa de vista. */
    private void move(double toU, double toV) {
        double w = Math.min(ContinentChart.SIZE / 2.0, MAP_W / 2.0 / scale()), h = Math.min(ContinentChart.SIZE / 2.0, MAP_H / 2.0 / scale());
        u = Math.clamp(toU, w, ContinentChart.SIZE - w);
        v = Math.clamp(toV, h, ContinentChart.SIZE - h);
    }

    // ── Dibujar ───────────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        frame(g, left(), top(), W, H, this.title, closeLabel(), mouseX, mouseY);
        breaths(g);
        renderMap(g, mouseX, mouseY);
        renderPanel(g);
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Los cinco Alientos, siempre a la vista: es a lo que se viene. Y, desde el cuarto acto, los tres de fuera. */
    private void breaths(GuiGraphics g) {
        ExpeditionState state = state();
        int x = left() + W - 10, last = Realm.values().length - 1;
        for (int i = last; i >= 0; i--) {
            Realm r = Realm.values()[i];
            if (r.calamity.isEmpty() || Districts.isOuter(r) && !isActFour()) continue;
            boolean have = state.hasBreath(r);
            NenUI.disc(g, x - 4, top() + 10, 4, have ? ACCENT : 0xFF2C2838);
            NenUI.ring(g, x - 4, top() + 10, 4, 1, have ? GOLD : OFF);
            x -= 11;
        }
        Component name = Component.translatable("expedition.myhunterxh.breaths");
        g.drawString(this.font, name, x - 2 - this.font.width(name), top() + 6, state.breaths() > 0 ? ACCENT : DIM, false);
    }

    private void renderMap(GuiGraphics g, int mouseX, int mouseY) {
        int x = mapX(), y = mapY();
        g.fill(x - 1, y - 1, x + MAP_W + 1, y + MAP_H + 1, EDGE);
        g.fill(x, y, x + MAP_W, y + MAP_H, 0xFF7B7058);
        g.enableScissor(x, y, x + MAP_W, y + MAP_H);
        boolean ready = chart.isDone() && !chart.isCompletedExceptionally();
        if (ready) {
            ExpeditionState state = state();
            paint(chart.join(), state);
            g.pose().pushPose();
            g.pose().translate(x + MAP_W / 2.0 - u * scale(), y + MAP_H / 2.0 - v * scale(), 0);
            g.pose().scale((float) scale(), (float) scale(), 1);
            NenUI.image(g, TEXTURE, 0, 0, ContinentChart.SIZE, ContinentChart.SIZE, 0, 0, ContinentChart.SIZE, ContinentChart.SIZE, ContinentChart.SIZE, ContinentChart.SIZE, 0xFFFFFFFF);
            g.pose().popPose();
            names(g, state);
            marks(g, state, mouseX, mouseY);
            player(g);
        } else {
            g.drawCenteredString(this.font, Component.translatable("expedition.myhunterxh.map.drawing"), x + MAP_W / 2, y + MAP_H / 2 - 4, 0xFF3A2C1C);
        }
        g.disableScissor();
        if (!ready) return;
        Component help = Component.translatable("expedition.myhunterxh.map.help");
        g.pose().pushPose();
        g.pose().translate(x + 4, y + MAP_H - 9, 200);
        g.pose().scale(0.75F, 0.75F, 1);
        g.fill(-2, -2, this.font.width(help) + 2, 10, 0x90100E18);
        g.drawString(this.font, help, 0, 0, 0xFFD8D0C0, false);
        g.pose().popPose();
    }

    private void paint(ContinentChart c, ExpeditionState state) {
        int stamp = state.explored();
        if (painted == stamp) return;
        painted = stamp;
        NativeImage image = new NativeImage(ContinentChart.SIZE, ContinentChart.SIZE, false);
        for (int row = 0; row < ContinentChart.SIZE; row++) {
            for (int col = 0; col < ContinentChart.SIZE; col++) Pixels.set(image, col, row, c.color(col, row, state::known));
        }
        this.minecraft.getTextureManager().register(TEXTURE, new DynamicTexture(image));
    }

    /** El nombre de cada distrito sobre su terreno, con su número y si se puede entrar. */
    private void names(GuiGraphics g, ExpeditionState state) {
        List<int[]> dots = dots(state);
        label(g, dots, Component.translatable("island.myhunterxh.map.name"), IslandShape.CENTER_X, IslandShape.CENTER_Z + 1_750, 0xFFF2EAD0);
        for (Realm r : Realm.values()) {
            if (!r.isDistrict()) continue;
            boolean known = r.belt != Realm.Belt.OUTER || isActFour();
            double a = Math.toRadians(r.angle), far = r.belt == Realm.Belt.OUTER ? 7_900 : 5_000;
            Component name = Component.literal(known ? r.order() + " · " : "").append(Component.translatable(r.key()));
            label(g, dots, name, IslandShape.CENTER_X + Math.cos(a) * far, IslandShape.CENTER_Z + Math.sin(a) * far, color(state, r));
        }
    }

    /** ¿Ya se puede llamar a las puertas de la Segunda Muralla? */
    private static boolean isActFour() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap != null && (Districts.isActFour(cap) || cap.expedition().isGuest());
    }

    private int color(ExpeditionState state, Realm r) {
        if (r.belt == Realm.Belt.OUTER && !isActFour()) return 0xFFB6A6A0;
        return Districts.isFree(state, r) ? GOOD : Districts.isReached(state, r) ? GOLD : 0xFFD8D0C0;
    }

    /** Dónde cae cada lugar que se enseña, en la pantalla. */
    private List<int[]> dots(ExpeditionState state) {
        List<int[]> dots = new ArrayList<>();
        for (ContinentSite s : ContinentSite.all()) if (isShown(state, s)) dots.add(new int[]{(int) sx(mapX(s)), (int) sy(mapZ(s))});
        return dots;
    }

    /** Un nombre sobre su terreno. Sube o baja lo justo para que no lo tape ningún lugar. */
    private void label(GuiGraphics g, List<int[]> dots, Component name, double x, double z, int color) {
        float size = zoom < 1.6F ? 0.62F : 0.85F;
        int w = this.font.width(name);
        double cx = sx(x), cy = sy(z), half = (w / 2.0 + 3) * size + 5, tall = 6 * size + 5;
        for (int step = 0; step < 13; step++) {
            double at = sy(z) + (step + 1) / 2 * 4 * (step % 2 == 0 ? 1 : -1);
            if (dots.stream().anyMatch(d -> Math.abs(d[0] - cx) < half && Math.abs(d[1] - at) < tall)) continue;
            cy = at;
            break;
        }
        g.pose().pushPose();
        g.pose().translate(cx, cy, 10);
        g.pose().scale(size, size, 1);
        g.fill(-w / 2 - 3, -6, w / 2 + 3, 5, 0xB0100E18);
        g.drawString(this.font, name, -w / 2, -4, color, false);
        g.pose().popPose();
    }

    /** ¿Se enseña este lugar? Los de un distrito abierto, y las maravillas solo cuando se ha pasado cerca. */
    private boolean isShown(ExpeditionState state, ContinentSite s) {
        return switch (s.kind) {
            case GATE -> true;
            case SEALED_GATE -> isActFour() || state.isExplored(ExpeditionState.cell(s.x, s.z));
            case WONDER -> state.isExplored(ExpeditionState.cell(s.x, s.z)) || state.isGuest();
            case SEAL, MEMORY -> zoom >= 1.8F && (state.isGuest() || Districts.isReached(state, s.realm));
            default -> state.isGuest() || Districts.isReached(state, s.realm);
        };
    }

    private void marks(GuiGraphics g, ExpeditionState state, int mouseX, int mouseY) {
        ContinentSite hovered = onMap(mouseX, mouseY) ? siteAt(mouseX, mouseY) : null;
        for (ContinentSite s : ContinentSite.all()) {
            if (!isShown(state, s)) continue;
            int cx = (int) Math.round(sx(mapX(s))), cy = (int) Math.round(sy(mapZ(s)));
            boolean strong = s == site || s == hovered;
            int color = mark(state, s), r = s.kind == ContinentSite.Kind.SEAL || s.kind == ContinentSite.Kind.MEMORY ? 2 : 3;
            g.pose().pushPose();
            g.pose().translate(0, 0, 20);
            if (isLost(s)) {
                // La zona en la que está, no el punto.
                int wide = (int) Math.round(ContinentSite.ZONE * 0.75 * scale() * ContinentChart.SIZE / ContinentChart.SPAN);
                NenUI.disc(g, cx, cy, Math.max(wide, 3), 0x40FFC36B);
                NenUI.ring(g, cx, cy, Math.max(wide, 3), 1, strong ? 0xFFFFFFFF : 0xFFFFC36B);
                g.pose().popPose();
                continue;
            }
            NenUI.disc(g, cx, cy, r + (strong ? 2 : 1), strong ? 0xFFFFFFFF : 0xFF12101C);
            NenUI.disc(g, cx, cy, r, color);
            g.pose().popPose();
        }
        if (hovered == null) return;
        Component name = name(hovered);
        int w = this.font.width(name) + 6;
        int tx = Math.clamp((int) sx(mapX(hovered)) - w / 2, mapX(), mapX() + MAP_W - w), ty = Math.max(mapY(), (int) sy(mapZ(hovered)) - 17);
        g.pose().pushPose();
        g.pose().translate(0, 0, 30);
        g.fill(tx, ty, tx + w, ty + 11, 0xF0100E18);
        g.drawString(this.font, name, tx + 3, ty + 2, GOLD, false);
        g.pose().popPose();
    }

    private int mark(ExpeditionState state, ContinentSite s) {
        return switch (s.kind) {
            case GATE -> state.isOpen() ? GOLD : 0xFF6A6478;
            case CAMP, BEACON, BONFIRE -> state.hasBeacon(s) ? 0xFFFF9A3C : 0xFF6A5A4A;
            case SEAL -> state.hasSeal(s) ? 0xFF5FE0E8 : 0xFF3E5A64;
            case LAIR -> state.hasBreath(s.realm) ? GOOD : Districts.isLairOpen(state, s.realm) ? 0xFFFF5A4A : 0xFF6A3A3A;
            case WONDER -> 0xFFD8A0FF;
            case SEALED_GATE -> state.hasDoor(Districts.behind(s)) ? GOLD : 0xFF8A8496;
            case MEMORY -> state.hasSeal(s) ? 0xFFFFC36B : 0xFF8A6A3A;
        };
    }

    private void player(GuiGraphics g) {
        var p = this.minecraft == null ? null : this.minecraft.player;
        if (p == null || p.level().dimension() != com.myhunterxh.dimension.Porpora.DIM || !ContinentShape.inWorld(p.getX(), p.getZ())) return;
        int cx = Math.clamp((int) Math.round(sx(p.getX())), mapX() + 3, mapX() + MAP_W - 4), cy = Math.clamp((int) Math.round(sy(p.getZ())), mapY() + 3, mapY() + MAP_H - 4);
        double yaw = Math.toRadians(p.getYRot());
        g.pose().pushPose();
        g.pose().translate(0, 0, 25);
        NenUI.line(g, cx, cy, cx - (int) Math.round(Math.sin(yaw) * 8), cy + (int) Math.round(Math.cos(yaw) * 8), 0xFFFFFFFF);
        NenUI.disc(g, cx, cy, 3, 0xFFFFFFFF);
        NenUI.disc(g, cx, cy, 2, 0xFFFF3A3A);
        g.pose().popPose();
    }

    // ── La ficha ──────────────────────────────────────────────────────────────

    private void renderPanel(GuiGraphics g) {
        ExpeditionState state = state();
        int x = panelX(), y = top() + HEAD, w = panelW();
        stage(g, x, y, w, STAGE_H, 0xFF000000 | realm.color);
        if (relief.isDone() && !relief.isCompletedExceptionally()) terrain(g, relief.join(), x, y, w);
        int ty = y + STAGE_H + 7;
        NenUI.fitText(g, this.font, site == null ? Component.translatable(realm.key()) : name(site), x, ty, w, GOLD);
        ty += 12;
        ty = site == null ? district(g, state, x, ty, w) : place(g, state, x, ty, w);
        // La meta, abajo del todo, mientras haga falta.
        INenCapability cap = ClientNenData.localPlayer();
        if (cap != null && Districts.needsBreaths(cap) && ty < top() + H - 52) {
            lines(g, Component.translatable("expedition.myhunterxh.map.goal", state.breaths(), Districts.BREATHS), x, top() + H - 50, w, 2, ACCENT);
        } else if (cap != null && Districts.needsName(cap) && ty < top() + H - 52) {
            lines(g, Component.translatable(state.tally() == com.myhunterxh.expedition.Tally.NONE ? "expedition.myhunterxh.map.goal.four" : "expedition.myhunterxh.map.goal.name",
                    state.outerBreaths(), Realm.outer().length), x, top() + H - 50, w, 2, ACCENT);
        }
    }

    private int row(GuiGraphics g, Component name, Component value, int x, int y, int w, int color) {
        g.drawString(this.font, name, x, y, DIM, false);
        int room = w - this.font.width(name) - 6, tw = Math.min(room, this.font.width(value));
        NenUI.fitText(g, this.font, value, x + w - tw, y, room, color);
        return y + 11;
    }

    private int district(GuiGraphics g, ExpeditionState state, int x, int y, int w) {
        Districts.Answer answer = Districts.answer(realm);
        boolean outer = realm.belt == Realm.Belt.OUTER, hidden = outer && !isActFour(), free = Districts.isFree(state, realm), open = Districts.isReached(state, realm);
        String now = hidden ? "silent" : free ? "free" : open ? "open" : "closed";
        y = row(g, Component.translatable("expedition.myhunterxh.map.state"), Component.translatable("expedition.myhunterxh.map." + now), x, y, w,
                free ? GOOD : open ? GOLD : hidden ? DIM : BAD);
        if (hidden) return lines(g, Component.translatable(realm.key() + ".desc"), x, y + 2, w, 3, TEXT);
        if (answer != null) y = row(g, Component.translatable("expedition.myhunterxh.map.hold"), answer.label(ClientNenData.localPlayer()), x, y, w, TEXT);
        if (answer != null) {
            int lit = Districts.sealsLit(state, realm);
            y = row(g, Component.translatable(outer ? "expedition.myhunterxh.map.memories" : "expedition.myhunterxh.map.seals"),
                    Component.literal(lit + "/" + Districts.seals(realm).size()), x, y, w, lit >= Districts.needed(realm) ? GOOD : TEXT);
        }
        if (!realm.calamity.isEmpty()) {
            y = row(g, Component.translatable("expedition.myhunterxh.map.calamity"), Component.translatable("calamity.myhunterxh." + realm.calamity), x, y, w, state.hasBreath(realm) ? GOOD : 0xFFFF9A7A);
        }
        return lines(g, Component.translatable(realm.key() + ".desc"), x, y + 2, w, 3, TEXT);
    }

    private int place(GuiGraphics g, ExpeditionState state, int x, int y, int w) {
        g.drawString(this.font, Component.translatable(realm.key()), x, y, DIM, false);
        String now = switch (site.kind) {
            case CAMP, BEACON, BONFIRE -> state.hasBeacon(site) ? "lit" : "unlit";
            case SEAL -> state.hasSeal(site) ? "lit" : "unlit";
            case LAIR -> state.hasBreath(realm) ? "endured" : Districts.isLairOpen(state, realm) ? "open" : "sealed";
            case GATE -> state.isOpen() ? "open" : "closed";
            case WONDER -> "";
            case SEALED_GATE -> state.hasDoor(realm) ? "open" : "closed";
            case MEMORY -> state.hasSeal(site) ? "found" : "lost";
        };
        if (!now.isEmpty()) {
            Component text = Component.translatable("expedition.myhunterxh.map." + now);
            g.drawString(this.font, text, x + w - this.font.width(text), y, now.equals("lit") || now.equals("endured") || now.equals("found") ? GOOD : now.equals("open") ? GOLD : DIM, false);
        }
        String key = switch (site.kind) {
            case WONDER -> site.key() + ".desc";
            case LAIR -> "calamity.myhunterxh." + realm.calamity + ".desc";
            case MEMORY -> state.hasSeal(site) ? "memory.myhunterxh." + site.id : "expedition.myhunterxh.kind.memory";
            default -> "expedition.myhunterxh.kind." + site.kind.name().toLowerCase(java.util.Locale.ROOT);
        };
        y = lines(g, Component.translatable(key), x, y + 14, w, 5, TEXT);
        if (reads(state)) y = lines(g, Component.translatable("log.myhunterxh." + site.id).withColor(0xE8DDC0), x, y + 3, w, 4, 0xFFE8DDC0);
        return y;
    }

    private boolean reads(ExpeditionState state) {
        return Expedition.hasLog(site) && (site.kind == ContinentSite.Kind.LAIR ? state.hasBreath(site.realm) : state.hasBeacon(site));
    }

    /** El terreno en relieve, girando despacio. Se dibuja de atrás hacia delante, así que no necesita luces ni profundidad. */
    private void terrain(GuiGraphics g, Relief r, int x, int y, int w) {
        g.enableScissor(x, y, x + w, y + STAGE_H);
        double turn = Util.getMillis() % 60_000 / 60_000.0 * Math.PI * 2, cos = Math.cos(turn), sin = Math.sin(turn), size = w * 0.66;
        double ox = x + w / 2.0, oy = y + STAGE_H * 0.62;
        int n = Relief.CELLS;
        float[][] px = new float[n + 1][n + 1], py = new float[n + 1][n + 1];
        for (int row = 0; row <= n; row++) {
            for (int col = 0; col <= n; col++) {
                double a = col / (double) n - 0.5, b = row / (double) n - 0.5;
                px[row][col] = (float) (ox + (a * cos - b * sin) * size);
                py[row][col] = (float) (oy + (a * sin + b * cos) * size * 0.5 - r.height(col, row) * size * 0.86);
            }
        }
        g.flush();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f m = g.pose().last().pose();
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                int col = sin > 0 ? i : n - 1 - i, row = cos > 0 ? j : n - 1 - j, c = r.color(col, row);
                vertex(vc, m, px[row][col], py[row][col], c);
                vertex(vc, m, px[row + 1][col], py[row + 1][col], c);
                vertex(vc, m, px[row + 1][col + 1], py[row + 1][col + 1], c);
                vertex(vc, m, px[row][col + 1], py[row][col + 1], c);
            }
        }
        g.flush();
        if (site != null) {
            // Una chincheta en el lugar elegido, que está justo en medio.
            int tip = (int) (oy - r.heightAt(mapX(site), mapZ(site)) * size * 0.86), top = tip - 16 - (int) Math.round(Math.sin(Util.getMillis() / 350.0) * 2);
            g.fill((int) ox, top, (int) ox + 1, tip, 0xFFFFFFFF);
            NenUI.disc(g, (int) ox, top, 3, 0xFFFFFFFF);
            NenUI.disc(g, (int) ox, top, 2, mark(state(), site));
        }
        g.disableScissor();
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, int color) { vc.addVertex(m, x, y, 0).setColor(color); }

    // ── Botones y ratón ───────────────────────────────────────────────────────

    private Act act(String label, String action, int x, int w, boolean active, boolean close) {
        return new Act(Component.translatable("expedition.myhunterxh.map." + label), x, top() + H - 26, w, 18, active, () -> {
            PacketDistributor.sendToServer(new ContinentMapActionPacket(action));
            if (close) onClose();
        });
    }

    @Override
    protected List<Act> acts() {
        ExpeditionState state = state();
        int x = panelX(), w = panelW(), half = (w - 4) / 2;
        List<Act> acts = new ArrayList<>();
        // De un distrito de fuera al que aún no se ha entrado, lo que hay que encontrar es su puerta.
        ContinentSite to = site != null ? site : Districts.isOuter(realm) && !Districts.isReached(state, realm) ? Districts.door(realm) : Districts.beacon(realm);
        boolean open = to != null && (to.kind == ContinentSite.Kind.GATE || to.kind == ContinentSite.Kind.SEALED_GATE && isActFour() || state.isGuest() || Districts.isReached(state, to.realm)
                || to.kind == ContinentSite.Kind.WONDER && state.isExplored(ExpeditionState.cell(to.x, to.z)));
        if (to != null) acts.add(act("guide", "guide:" + to.id, x, half, open, true));
        boolean stop = to != null && (to.kind == ContinentSite.Kind.BEACON || to.kind == ContinentSite.Kind.CAMP || to.kind == ContinentSite.Kind.BONFIRE);
        if (stop && !to.id.equals(here)) acts.add(act("travel", "travel:" + to.id, x + half + 4, half, !here.isEmpty() && state.hasBeacon(to), true));
        // Ya está en ese faro (o no es un sitio al que se viaje): lo útil es volver a la isla.
        else acts.add(act("home", "travel:" + Expedition.HARBOUR, x + half + 4, half, !here.isEmpty() && !here.equals(Expedition.HARBOUR), true));
        return acts;
    }

    private ContinentSite siteAt(double mx, double my) {
        ExpeditionState state = state();
        ContinentSite best = null;
        double near = 7;
        for (ContinentSite s : ContinentSite.all()) {
            if (!isShown(state, s)) continue;
            double d = Math.hypot(mx - sx(mapX(s)), my - sy(mapZ(s)));
            if (d < near) {
                best = s;
                near = d;
            }
        }
        return best;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        if (press(mx, my)) return true;
        dragged = false;
        return onMap(mx, my) || super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!onMap(mx, my)) return super.mouseDragged(mx, my, button, dx, dy);
        dragged |= Math.hypot(dx, dy) > 0.4;
        move(u - dx / scale(), v - dy / scale());
        return true;
    }

    /** Se elige al soltar, para que arrastrar no cuente como pulsar. */
    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragged || !onMap(mx, my)) return super.mouseReleased(mx, my, button);
        ContinentSite s = siteAt(mx, my);
        if (s != null) {
            click();
            select(s);
            return true;
        }
        double x = (u + (mx - mapX() - MAP_W / 2.0) / scale() - ContinentChart.SIZE / 2.0) * ContinentChart.SPAN / ContinentChart.SIZE + IslandShape.CENTER_X;
        double z = (v + (my - mapY() - MAP_H / 2.0) / scale() - ContinentChart.SIZE / 2.0) * ContinentChart.SPAN / ContinentChart.SIZE + IslandShape.CENTER_Z;
        Realm r = ContinentShape.realmAt(x, z);
        if (!r.isDistrict()) return super.mouseReleased(mx, my, button);
        click();
        select(r);
        return true;
    }

    /** Acerca y aleja sin que se mueva lo que hay bajo el ratón. */
    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (!onMap(mx, my)) return super.mouseScrolled(mx, my, dx, dy);
        double atU = u + (mx - mapX() - MAP_W / 2.0) / scale(), atV = v + (my - mapY() - MAP_H / 2.0) / scale();
        zoom = (float) Math.clamp(zoom * Math.pow(1.25, dy), 1, MAX_ZOOM);
        move(atU - (mx - mapX() - MAP_W / 2.0) / scale(), atV - (my - mapY() - MAP_H / 2.0) / scale());
        return true;
    }

    /** Para la foto de la CI: acerca a un distrito. */
    public void look(Realm at, float closer) {
        select(at);
        zoom = closer;
        double a = Math.toRadians(at.angle), far = at.belt == Realm.Belt.OUTER ? 7_900 : 5_200;
        move(ContinentChart.u(IslandShape.CENTER_X + Math.cos(a) * far), ContinentChart.v(IslandShape.CENTER_Z + Math.sin(a) * far));
    }

    /** ¿Está ya dibujado? */
    public boolean isReady() { return chart.isDone() && relief.isDone(); }
}
