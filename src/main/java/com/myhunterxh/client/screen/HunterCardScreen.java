package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ClientScreenOpener;
import com.myhunterxh.client.NenKeyMappings;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.HatsuMastery;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.RivalSheet;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.innate.InnateAbility;
import com.myhunterxh.nen.innate.InnateBuild;
import com.myhunterxh.nen.innate.InnateOath;
import com.myhunterxh.nen.innate.InnateState;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenAchievements;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.StarTrials;
import com.myhunterxh.network.AttributeActionPacket;
import com.myhunterxh.phone.Bestiary;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Tarjeta de Cazador en cuatro pestañas: <b>Ficha</b> (retrato, identidad y hexágono), <b>Atributos</b> (repartir
 * puntos y ver bonificaciones), <b>Hazañas</b> (lo que has hecho) y <b>Comparar</b> (tu hexágono contra el de
 * cualquier rival del Bestiario). Todo es código, sin texturas ni widgets, con las medidas de
 * {@code docs/img/boceto-ficha.png}.
 */
public class HunterCardScreen extends NenScreen {

    private static final int W = 360;
    private static final int H = 226;

    private static final int PANEL_BG = 0xFF0C0A12;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int HEADER_BG = 0xFF181020;
    private static final int CELL_BG = 0xFF181423;
    private static final int CELL_SEL = 0xFF332811;
    private static final int BOX_BG = 0xFF141824;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF7A7A8E;
    private static final int GOOD = 0xFF78DC8C;
    private static final int BAD = 0xFFFF4650;
    private static final int GRID = 0xFF46425C;
    private static final int AXIS = 0xFF322F44;

    private static final int TAB_FICHA = 0;
    private static final int TAB_ATRIBUTOS = 1;
    private static final int TAB_HAZANAS = 2;
    private static final int TAB_COMPARAR = 3;
    private static final String[] TABS = {"ficha", "atributos", "hazanas", "comparar"};

    private static final int ROW_TOP = 42;
    private static final int ROW_H = 17;
    private static final int INNATE_W = 212;

    // Se recuerdan entre aperturas: repartir puntos o consultar un rival suele hacerse a ratos.
    private static int tab = TAB_FICHA;
    private static int selected = 0;
    private static int rival = 0;

    /** Rival que se ve en 3D en Comparar. Es una entidad aparte, solo de esta pantalla. */
    private final GuiActor rivalActor = new GuiActor();

    public HunterCardScreen() {
        super(Component.translatable("screen.myhunterxh.card.title"));
    }

    /** Para las fotos: por qué pestaña se abre. */
    public HunterCardScreen at(int which) {
        tab = which;
        return this;
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return Math.max(2, (this.height - H) / 2); }

    private static String tr(String key, Object... args) {
        return Component.translatable("screen.myhunterxh.card." + key, args).getString();
    }

    private static String name(HunterAttribute a) {
        return Component.translatable(a.key()).getString();
    }

    private String back() { return "« " + Component.translatable("gui.back").getString(); }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ── Entrada ───────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();
        if (inBackChip(mx, my, l + 4, t + 3, back())) {
            onClose();
            return true;
        }
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null || !cap.isNenUnlocked()) return super.mouseClicked(mx, my, button);
        for (int i = 0; i < TABS.length; i++) {
            if (in(mx, my, tabX(l, i), t + 22, 83, 15)) {
                tab = i;
                return true;
            }
        }
        switch (tab) {
            case TAB_FICHA -> {
                if (in(mx, my, l + 88, t + 80, 45, 13)) {
                    this.minecraft.setScreen(new RobeScreen());
                    return true;
                }
                if (cap.innate().mustChoose() && in(mx, my, l + 142, t + 41, INNATE_W, 15)) {
                    this.minecraft.setScreen(new InnateCreatorScreen());
                    return true;
                }
                if (cap.innate().isReborn() && in(mx, my, l + 142, t + 41, INNATE_W, 15)) {
                    this.minecraft.setScreen(new GearScreen());
                    return true;
                }
                if (HunterAttributes.pointsFree(cap) > 0 && in(mx, my, l + 6, t + 210, 128, 12)) {
                    tab = TAB_ATRIBUTOS;
                    return true;
                }
            }
            case TAB_ATRIBUTOS -> {
                for (HunterAttribute a : HunterAttribute.values()) {
                    int y = t + ROW_TOP + a.ordinal() * ROW_H;
                    if (!in(mx, my, l + 6, y, W - 12, ROW_H - 1)) continue;
                    selected = a.ordinal();
                    if (canSpend(cap, a) && in(mx, my, l + 306, y + 1, 14, 13)) {
                        PacketDistributor.sendToServer(
                                new AttributeActionPacket(AttributeActionPacket.Action.SPEND, a.ordinal()));
                    }
                    return true;
                }
            }
            case TAB_HAZANAS -> {
                if (in(mx, my, l + 6, t + 206, 112, 15)) {
                    ClientScreenOpener.openAchievements();
                    return true;
                }
                if (cap.getHunterRole() == HunterRole.NONE && in(mx, my, l + 124, t + 206, 112, 15)) {
                    ClientScreenOpener.openRoleSelect();
                    return true;
                }
                if (StarTrials.next(cap) != null && in(mx, my, l + 242, t + 206, 112, 15)) {
                    this.minecraft.setScreen(new StarTrialScreen(this));
                    return true;
                }
            }
            default -> {
                if (in(mx, my, l + 6, t + 41, 14, 13)) { stepRival(-1); return true; }
                if (in(mx, my, l + 208, t + 41, 14, 13)) { stepRival(1); return true; }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (tab == TAB_COMPARAR && dy != 0) {
            stepRival(dy > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    private static void stepRival(int by) {
        int n = ClientNenData.rivals().size();
        if (n > 0) rival = Math.floorMod(rival + by, n);
    }

    private static boolean canSpend(INenCapability cap, HunterAttribute a) {
        return HunterAttributes.pointsFree(cap) > 0
                && cap.getAttributePoints(a) < NenConfig.COMMON.attrPointsMax.get();
    }

    // ── Dibujo ────────────────────────────────────────────────────────────────

    private static int tabX(int l, int i) { return l + 6 + i * 87; }

    private void s(GuiGraphics g, String text, int x, int y, int color) {
        g.drawString(this.font, text, x, y, color, false);
    }

    private void right(GuiGraphics g, String text, int x, int y, int color) {
        s(g, text, x - this.font.width(text), y, color);
    }

    private void center(GuiGraphics g, String text, int x, int y, int color) {
        s(g, text, x - this.font.width(text) / 2, y, color);
    }

    /** Dos tonos en la misma línea: la etiqueta apagada y el dato destacado. */
    private int pair(GuiGraphics g, String label, String value, int x, int y, int color) {
        s(g, label, x, y, DIM);
        s(g, value, x + this.font.width(label + " "), y, color);
        return y + 12;
    }

    private void box(GuiGraphics g, int x, int y, int w, int h, int accent) {
        g.fill(x, y, x + w, y + h, BOX_BG);
        g.fill(x, y, x + 1, y + h, accent);
    }

    private int wrapped(GuiGraphics g, String text, int x, int y, int w, int maxLines, int color) {
        int n = 0;
        for (FormattedCharSequence line : this.font.split(Component.literal(text), w)) {
            if (n++ >= maxLines) break;
            g.drawString(this.font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private boolean chip(GuiGraphics g, String text, int x, int y, int w, int mx, int my) {
        boolean hover = in(mx, my, x, y, w, 15);
        g.fill(x, y, x + w, y + 15, hover ? CELL_SEL : CELL_BG);
        g.fill(x, y, x + w, y + 1, hover ? GOLD : PANEL_BORDER);
        center(g, text, x + w / 2, y + 4, hover ? GOLD : TEXT);
        return hover;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top();
        g.fill(l - 1, t - 1, l + W + 1, t + H + 1, PANEL_BORDER);
        g.fill(l, t, l + W, t + H, PANEL_BG);
        g.fill(l, t, l + W, t + 19, HEADER_BG);
        center(g, this.title.getString(), l + W / 2, t + 6, GOLD);
        drawBackChip(g, l + 4, t + 3, mouseX, mouseY, back());

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null || !cap.isNenUnlocked()) {
            center(g, tr("no_licence"), l + W / 2, t + H / 2, BAD);
            return;
        }
        for (int i = 0; i < TABS.length; i++) {
            boolean on = i == tab;
            boolean hover = in(mouseX, mouseY, tabX(l, i), t + 22, 83, 15);
            g.fill(tabX(l, i), t + 22, tabX(l, i) + 83, t + 37, on ? CELL_SEL : CELL_BG);
            g.fill(tabX(l, i), t + 22, tabX(l, i) + 83, t + 23, on || hover ? GOLD : PANEL_BORDER);
            center(g, tr("tab." + TABS[i]), tabX(l, i) + 41, t + 26, on || hover ? GOLD : TEXT);
        }
        switch (tab) {
            case TAB_FICHA -> renderFicha(g, cap, l, t, mouseX, mouseY);
            case TAB_ATRIBUTOS -> renderAtributos(g, cap, l, t, mouseX, mouseY);
            case TAB_HAZANAS -> renderHazanas(g, cap, l, t, mouseX, mouseY);
            default -> renderComparar(g, cap, l, t, mouseX, mouseY);
        }
    }

    private static int typeColor(INenCapability cap) {
        return 0xFF000000 | (cap.getNenType().getColor() & 0xFFFFFF);
    }

    /** Solo la sigla en cada vértice, para cuando la tabla de al lado ya da los nombres en el mismo orden. */
    private void shortLabels(GuiGraphics g, int cx, int cy, int r) {
        for (HunterAttribute a : HunterAttribute.values()) {
            int i = a.ordinal();
            int x = NenUI.radarVertexX(cx, i, r + 5);
            int y = NenUI.radarVertexY(cy, i, r + 5);
            String label = Component.translatable(a.key() + ".short").getString();
            if (i == 0 || i == 3) center(g, label, x, i == 0 ? y - 8 : y + 1, TEXT);
            else if (i < 3) s(g, label, x, y - 4, TEXT);
            else right(g, label, x, y - 4, TEXT);
        }
    }

    /** Nombre y valor en cada vértice. Siempre escritos: así no se confunde con el hexágono de tipos. */
    private void labels(GuiGraphics g, int cx, int cy, int r, int[] values) {
        for (HunterAttribute a : HunterAttribute.values()) {
            int i = a.ordinal();
            int x = NenUI.radarVertexX(cx, i, r + 5);
            int y = NenUI.radarVertexY(cy, i, r + 5);
            if (i == 0 || i == 3) {
                center(g, name(a) + " §e" + values[i], x, i == 0 ? y - 8 : y + 1, TEXT);
            } else if (i < 3) {
                s(g, name(a), x, y - 9, TEXT);
                s(g, String.valueOf(values[i]), x, y + 1, GOLD);
            } else {
                right(g, name(a), x, y - 9, TEXT);
                right(g, String.valueOf(values[i]), x, y + 1, GOLD);
            }
        }
    }

    // ── Ficha ─────────────────────────────────────────────────────────────────

    private void renderFicha(GuiGraphics g, INenCapability cap, int l, int t, int mouseX, int mouseY) {
        int color = typeColor(cap);
        NenType type = cap.getNenType();
        // Retrato: siempre pequeño (en grande, el modelo del jugador deja la pantalla en negro).
        g.fill(l + 6, t + 41, l + 134, t + 94, 0xFF0E1120);
        g.fill(l + 6, t + 94, l + 134, t + 95, color);
        if (!NenUI.playerModel(g, l + 27, t + 93, 27, (float) mouseX, (float) mouseY)) {
            NenUI.glow(g, l + 27, t + 68, 14, type.getColor(), 90, 4);
        }
        int stars = Math.max(0, cap.getHunterRank().ordinal() - 2);
        String player = Minecraft.getInstance().player.getGameProfile().getName();
        com.myhunterxh.nameless.Honor honor = com.myhunterxh.nameless.Honor.byId(cap.nameless().title());
        int y = honor == null ? t + 46 : t + 43, each = honor == null ? 12 : 10;
        s(g, this.font.plainSubstrByWidth(player, 84), l + 48, y, GOLD);
        if (honor != null) NenUI.fitText(g, this.font, honor.label(), l + 48, y += each, 84, TEXT);
        s(g, Component.translatable("nen.myhunterxh.type." + type.getSerialName()).getString(), l + 48, y += each, color);
        s(g, stars > 0 ? "★".repeat(stars) : cap.getHunterRank().getDisplayName(), l + 48, y += each, TEXT);
        s(g, tr("level", cap.getHunterLevel()), l + 48, y + each, DIM);
        NenUI.button(g, this.font, Component.translatable("screen.myhunterxh.robe.title"), l + 88, t + 80, 45, 13, true, in(mouseX, mouseY, l + 88, t + 80, 45, 13));

        int level = cap.getHunterLevel();
        int from = NenProgression.xpForLevel(level);
        int need = Math.max(1, NenProgression.xpForLevel(level + 1) - from);
        int have = Math.max(0, cap.getHunterXP() - from);
        boolean max = level >= 100;
        s(g, max ? tr("xp_max") : tr("xp", have, need), l + 6, t + 100, DIM);
        g.fill(l + 6, t + 111, l + 134, t + 116, 0xFF1A1A33);
        g.fill(l + 6, t + 111, l + 6 + (max ? 128 : Math.min(128, 128 * have / need)), t + 116, color);

        int[] total = HunterAttributes.values(cap);
        int best = 0;
        int worst = 0;
        for (int i = 1; i < total.length; i++) {
            if (total[i] > total[best]) best = i;
            if (total[i] < total[worst]) worst = i;
        }
        HunterAttribute weak = HunterAttribute.byIndex(worst);
        pair(g, tr("power"), String.valueOf(HunterAttributes.power(cap)), l + 6, t + 122, GOLD);
        pair(g, tr("best"), name(HunterAttribute.byIndex(best)), l + 6, t + 134, GOOD);
        pair(g, tr("weak"), name(weak), l + 6, t + 146, BAD);

        box(g, l + 6, t + 160, 128, 46, GOOD);
        s(g, tr("improve"), l + 11, t + 163, GOOD);
        right(g, today(cap, weak), l + 131, t + 163, DIM);
        wrapped(g, Component.translatable(weak.trainKey()).getString(), l + 11, t + 174, 120, 3, TEXT);

        int free = HunterAttributes.pointsFree(cap);
        boolean hover = free > 0 && in(mouseX, mouseY, l + 6, t + 210, 128, 12);
        s(g, tr("points_free", free) + (free > 0 ? " »" : ""), l + 6, t + 212, hover ? 0xFFFFFFFF : free > 0 ? GOLD : DIM);

        innate(g, cap, l + 142, t + 41, mouseX, mouseY);
        int cx = l + 249, cy = t + 122, r = 44;
        int[] trained = new int[total.length];
        for (HunterAttribute a : HunterAttribute.values()) trained[a.ordinal()] = HunterAttributes.trained(cap, a);
        int light = NenUI.lerp(color, 0xFFFFFFFF, 0.45F);
        NenUI.radarGrid(g, cx, cy, r, 4, GRID, AXIS);
        NenUI.radarShape(g, cx, cy, r, total, NenUI.withAlpha(light, 60), light);
        NenUI.radarShape(g, cx, cy, r, trained, NenUI.withAlpha(color, 130), color);
        labels(g, cx, cy, r, total);
        g.fill(l + 188, t + 209, l + 195, t + 216, color);
        s(g, tr("trained"), l + 199, t + 209, DIM);
        g.fill(l + 270, t + 209, l + 277, t + 216, light);
        s(g, tr("points"), l + 281, t + 209, DIM);
    }

    /** Marca de prestigio y habilidad nata. Si aún no la ha elegido, se pulsa para hacerlo. */
    private void innate(GuiGraphics g, INenCapability cap, int x, int y, int mouseX, int mouseY) {
        InnateState state = cap.innate();
        if (!state.isReborn()) return;
        InnateBuild build = state.build();
        int color = build == null ? GOLD : build.ability().color();
        boolean hover = in(mouseX, mouseY, x, y, INNATE_W, 15);
        g.fill(x, y, x + INNATE_W, y + 15, hover ? CELL_SEL : CELL_BG);
        g.fill(x, y, x + 2, y + 15, color);
        String mark = "✦".repeat(Math.min(5, state.rebirths()));
        s(g, mark, x + 7, y + 4, color);
        int tx = x + 12 + this.font.width(mark);
        s(g, build == null ? tr("innate_choose") + " »" : Component.translatable(build.ability().key()).getString(), tx, y + 4,
                build == null || hover ? GOLD : TEXT);
        if (build == null) return;
        String key = NenKeyMappings.INNATE.getTranslatedKeyMessage().getString();
        right(g, "[" + key + "]", x + INNATE_W - 5, y + 4, DIM);
        if (!hover) return;
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(build.ability().key()).withColor(color & 0xFFFFFF));
        if (build.ability() == InnateAbility.ELEMENTO) lines.add(Component.literal(build.element().getDisplayName()));
        for (int i = 0; i < InnateAbility.DIALS; i++) lines.add(InnateCreatorScreen.dialText(build, i).copy().withStyle(ChatFormatting.GRAY));
        for (InnateOath oath : build.oaths()) lines.add(Component.translatable(oath.key()).withStyle(ChatFormatting.RED));
        if (!state.dormantHatsu().isEmpty() && cap.getCustomHatsu(state.dormantHatsu()) != null) {
            lines.add(Component.translatable("innate.myhunterxh.dormant.sheet",
                    cap.getCustomHatsu(state.dormantHatsu()).name()).withStyle(ChatFormatting.DARK_GRAY));
        }
        lines.add(Component.translatable("prestige.myhunterxh.click").withStyle(ChatFormatting.GOLD));
        g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
    }

    private static String today(INenCapability cap, HunterAttribute a) {
        return cap.getAttributeEffortToday(a) + "/" + NenConfig.COMMON.attrEffortDailyCap.get();
    }

    // ── Atributos ─────────────────────────────────────────────────────────────

    private void renderAtributos(GuiGraphics g, INenCapability cap, int l, int t, int mouseX, int mouseY) {
        int color = typeColor(cap);
        int light = NenUI.lerp(color, 0xFFFFFFFF, 0.45F);
        int shown = selected;
        for (HunterAttribute a : HunterAttribute.values()) {
            int y = t + ROW_TOP + a.ordinal() * ROW_H;
            if (in(mouseX, mouseY, l + 6, y, W - 12, ROW_H - 1)) shown = a.ordinal();
        }
        for (HunterAttribute a : HunterAttribute.values()) {
            int y = t + ROW_TOP + a.ordinal() * ROW_H;
            g.fill(l + 6, y, l + W - 6, y + ROW_H - 1, a.ordinal() == shown ? CELL_SEL : CELL_BG);
            s(g, name(a), l + 10, y + 4, TEXT);
            int trained = HunterAttributes.trained(cap, a);
            int value = HunterAttributes.value(cap, a);
            int bx = l + 74, by = y + 5;
            g.fill(bx, by, bx + 200, by + 6, 0xFF1A1A33);
            g.fill(bx, by, bx + trained * 2, by + 6, color);
            g.fill(bx + trained * 2, by, bx + value * 2, by + 6, light);
            for (int tier = 1; tier <= 3; tier++) {
                int need = HunterAttributes.tierValue(tier);
                g.fill(bx + need * 2 - 1, by - 2, bx + need * 2, by + 8, value >= need ? GOLD : 0xFF5A566E);
            }
            right(g, String.valueOf(value), l + 298, y + 4, GOLD);
            if (canSpend(cap, a)) {
                boolean hover = in(mouseX, mouseY, l + 306, y + 1, 14, 13);
                g.fill(l + 306, y + 1, l + 320, y + 14, hover ? GOLD : PANEL_BORDER);
                center(g, "+", l + 313, y + 4, 0xFF0C0A12);
            }
            // Lo entrenado hoy, para saber cuándo dejarlo.
            int cap24 = NenConfig.COMMON.attrEffortDailyCap.get();
            int w = Math.min(28, 28 * cap.getAttributeEffortToday(a) / Math.max(1, cap24));
            g.fill(l + 324, y + 7, l + 352, y + 9, 0xFF1A1A33);
            g.fill(l + 324, y + 7, l + 324 + w, y + 9, w >= 28 ? BAD : GOOD);
        }

        HunterAttribute a = HunterAttribute.byIndex(shown);
        box(g, l + 6, t + 147, W - 12, 60, color);
        s(g, effect(cap, a), l + 11, t + 151, GOOD);
        s(g, this.font.plainSubstrByWidth(Component.translatable(a.trainKey()).getString(), 340), l + 11, t + 162, TEXT);
        right(g, tr("today", today(cap, a)), l + W - 10, t + 151, DIM);
        for (int tier = 1; tier <= 3; tier++) {
            boolean has = HunterAttributes.has(cap, a, tier);
            int y = t + 162 + tier * 11;
            s(g, String.valueOf(HunterAttributes.tierValue(tier)), l + 11, y, has ? GOLD : DIM);
            s(g, Component.translatable(a.bonusKey(tier)).getString(), l + 27, y, has ? TEXT : DIM);
        }
        int free = HunterAttributes.pointsFree(cap);
        s(g, tr("points_free", free), l + 6, t + 212, free > 0 ? GOLD : DIM);
        right(g, tr("points_permanent"), l + W - 6, t + 212, DIM);
    }

    /** Lo que da ahora mismo, con los números de verdad. */
    private static String effect(INenCapability cap, HunterAttribute a) {
        NenConfig cfg = NenConfig.COMMON;
        float v = HunterAttributes.value(cap, a) / 100.0F;
        Object[] args = switch (a) {
            case FUERZA -> new Object[]{pct(cfg.attrStrengthDamage.get() * v)};
            case RESISTENCIA -> new Object[]{String.format("%.1f", cfg.attrEnduranceHealth.get() * v),
                    pct(cfg.attrEnduranceFloor.get() + (1.0 - cfg.attrEnduranceFloor.get()) * v)};
            case AGILIDAD -> new Object[]{pct(cfg.attrAgilitySpeed.get() * v), pct(cfg.attrAgilityAttackSpeed.get() * v)};
            case AURA -> new Object[]{pct(cfg.attrAuraMax.get() * v)};
            case CONTROL -> new Object[]{pct(cfg.attrControlCost.get() * v), pct(cfg.attrControlRegen.get() * v)};
            case PERCEPCION -> new Object[]{pct(cfg.attrPerceptionRange.get() * v)};
        };
        return Component.translatable(a.effectKey(), args).getString();
    }

    private static int pct(double fraction) { return (int) Math.round(fraction * 100.0); }

    // ── Hazañas ───────────────────────────────────────────────────────────────

    private void renderHazanas(GuiGraphics g, INenCapability cap, int l, int t, int mouseX, int mouseY) {
        int x = l + 10, y = t + 44;
        s(g, tr("career"), x, y, GOLD); y += 14;
        HunterRole role = cap.getHunterRole();
        if (role != HunterRole.NONE) {
            y = pair(g, tr("role"), Component.translatable(role.getTranslationKey()).getString() + " "
                    + role.getPrestigeIcon() + " " + cap.getActiveRolePrestige(), x, y, 0xFF000000 | role.getColor());
        }
        y = pair(g, tr("rank"), cap.getHunterRank().getDisplayName(), x, y, TEXT);
        int toNext = NenProgression.xpToNextRank(cap);
        y = toNext < 0 ? pair(g, tr("next_rank"), tr("rank_max"), x, y, GOLD)
                : StarTrials.isWaiting(cap) ? pair(g, tr("next_rank"), Component.translatable("trial.myhunterxh.missing").getString(), x, y, GOLD)
                : pair(g, tr("next_rank"), HunterRank.values()[cap.getHunterRank().ordinal() + 1].getDisplayName()
                + " (" + toNext + ")", x, y, TEXT);
        ElementAffinity element = cap.getElementAffinity();
        if (cap.getNenType() == NenType.TRANSMUTER && element != null && element != ElementAffinity.NONE) {
            y = pair(g, tr("element"), Component.translatable(element.getTranslationKey()).getString(), x, y,
                    0xFF000000 | element.getColor());
        }
        y = pair(g, tr("max_aura"), String.valueOf((int) cap.getMaxAura()), x, y, TEXT);
        y = pair(g, tr("jenny"), formatJenny(cap.getJenny()), x, y, GOLD);
        if (cap.hasMission()) {
            s(g, tr("mission"), x, y, DIM);
            wrapped(g, Missions.describeActive(cap).getString(), x, y + 11, 160, 3, 0xFFFFAA00);
        }

        x = l + W / 2 + 6;
        y = t + 44;
        g.fill(l + W / 2, t + 44, l + W / 2 + 1, t + 200, 0x22FFFFFF);
        s(g, tr("tab.hazanas"), x, y, GOLD); y += 14;
        int mastered = 0;
        for (String id : cap.getLearnedHatsu()) {
            if (HatsuMastery.level(cap.getAbilityUsage(id)) >= 2) mastered++;
        }
        y = pair(g, tr("missions"), String.valueOf(cap.getMissionsCompleted()), x, y, TEXT);
        y = pair(g, tr("hatsus"), tr("hatsus_value", cap.getLearnedHatsu().size(), mastered), x, y, TEXT);
        y = pair(g, tr("ren"), String.format("%.1f s", cap.getRenRecordTicks() / 20.0F), x, y, TEXT);
        y = pair(g, tr("spar"), String.valueOf(cap.getSparWins()), x, y, TEXT);
        y = pair(g, tr("arena"), cap.getArenaFloor() > 0 ? tr("floor", cap.getArenaFloor()) : "—", x, y, TEXT);
        y = pair(g, tr("achievements"), cap.getCompletedAchievements().size() + "/" + NenAchievements.values().length,
                x, y, TEXT);
        y = pair(g, tr("bestiary"), ClientNenData.rivals().size() + "/" + Bestiary.all().size(), x, y, TEXT);
        if (cap.isDefeatedMeruem()) s(g, tr("meruem"), x, y, BAD);

        chip(g, tr("open_achievements"), l + 6, t + 206, 112, mouseX, mouseY);
        if (role == HunterRole.NONE) chip(g, tr("choose_role"), l + 124, t + 206, 112, mouseX, mouseY);
        if (StarTrials.next(cap) != null) chip(g, Component.translatable("trial.myhunterxh.open").getString(), l + 242, t + 206, 112, mouseX, mouseY);
    }

    // ── Comparar ──────────────────────────────────────────────────────────────

    private void renderComparar(GuiGraphics g, INenCapability cap, int l, int t, int mouseX, int mouseY) {
        List<RivalSheet> rivals = ClientNenData.rivals();
        if (rivals.isEmpty()) {
            int y = t + 100;
            for (FormattedCharSequence line : this.font.split(Component.literal(tr("no_rivals")), 260)) {
                g.drawString(this.font, line, l + (W - this.font.width(line)) / 2, y, DIM, false);
                y += 11;
            }
            return;
        }
        rival = Math.floorMod(rival, rivals.size());
        RivalSheet foe = rivals.get(rival);
        int[] mine = HunterAttributes.values(cap);
        int me = typeColor(cap);

        for (int side = 0; side < 2; side++) {
            int x = side == 0 ? l + 6 : l + 208;
            boolean hover = in(mouseX, mouseY, x, t + 41, 14, 13);
            g.fill(x, t + 41, x + 14, t + 54, hover ? CELL_SEL : CELL_BG);
            center(g, side == 0 ? "«" : "»", x + 7, t + 44, hover ? GOLD : TEXT);
        }
        center(g, foe.name().getString(), l + 114, t + 44, BAD);
        center(g, (rival + 1) + "/" + rivals.size(), l + 114, t + 209, DIM);

        renderRival(g, foe, l + 6, t + 58, 82, 147, mouseX, mouseY);

        int cx = l + 157, cy = t + 130, r = 38;
        NenUI.radarGrid(g, cx, cy, r, 4, GRID, AXIS);
        NenUI.radarShape(g, cx, cy, r, foe.values(), 0x5AFF4650, BAD);
        NenUI.radarShape(g, cx, cy, r, mine, NenUI.withAlpha(me, 90), me);
        shortLabels(g, cx, cy, r);

        int x = l + 232;
        right(g, tr("you"), l + 314, t + 44, me);
        right(g, tr("foe"), l + 343, t + 44, BAD);
        int y = t + 57;
        for (HunterAttribute a : HunterAttribute.values()) {
            int i = a.ordinal();
            int theirs = foe.values()[i];
            s(g, name(a), x, y, TEXT);
            right(g, String.valueOf(mine[i]), l + 314, y, me);
            boolean beyond = theirs >= RivalSheet.BEYOND;
            right(g, theirs < 0 ? "?" : beyond ? "∞" : String.valueOf(theirs), l + 333, y, theirs < 0 ? DIM : BAD);
            if (theirs >= 0 && !beyond) {
                int d = mine[i] - theirs;
                right(g, (d > 0 ? "+" : "") + d, l + 354, y, d >= 0 ? GOOD : BAD);
            }
            y += 13;
        }
        g.fill(x, y + 1, l + 354, y + 2, 0xFF3C3850);
        pair(g, tr("verdict"), Component.translatable(foe.verdict().key()).getString(), x, y + 6, foe.verdict().getColor());

        HunterAttribute gap = HunterAttribute.byIndex(foe.worst());
        String advice = foe.values()[0] >= RivalSheet.BEYOND ? tr("advice_beyond") : gap != null
                ? tr("advice_gap", name(gap), Component.translatable(gap.trainKey()).getString())
                : foe.verdict().ordinal() <= RivalSheet.Verdict.FAVORABLE.ordinal() ? tr("advice_ready") : tr("advice_level");
        box(g, x, y + 19, 122, 64, foe.verdict().getColor());
        wrapped(g, advice, x + 5, y + 23, 114, 6, TEXT);
    }

    /** El rival en 3D, sobre una peana del color de su tipo de Nen. */
    private void renderRival(GuiGraphics g, RivalSheet foe, int x, int y, int w, int h, int mouseX, int mouseY) {
        int color = foe.type() == null ? 0xFF7A7A8E : 0xFF000000 | (foe.type().getColor() & 0xFFFFFF);
        g.fill(x, y, x + w, y + h, 0xFF0E1120);
        g.fillGradient(x, y + h / 2, x + w, y + h, NenUI.withAlpha(color, 0), NenUI.withAlpha(color, 70));
        g.fill(x, y + h - 1, x + w, y + h, color);
        if (!rivalActor.render(g, foe.entity(), x, y + 4, x + w, y + h - 4, mouseX, mouseY)) {
            NenUI.glow(g, x + w / 2, y + h / 2, 22, color, 90, 4);
        }
    }

    private static String formatJenny(int jenny) {
        if (jenny >= 1_000_000) return String.format("%.1fM", jenny / 1_000_000.0);
        if (jenny >= 1_000) return String.format("%.1fk", jenny / 1_000.0);
        return String.valueOf(jenny);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
