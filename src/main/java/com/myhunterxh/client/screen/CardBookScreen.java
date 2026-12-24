package com.myhunterxh.client.screen;

import com.mojang.math.Axis;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.card.CardCategory;
import com.myhunterxh.card.CardDef;
import com.myhunterxh.card.CardUse;
import com.myhunterxh.card.Cards;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.UseCardPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * El Libro, como un álbum: salen todas las cartas que hay, en silueta las que faltan. Se elige una y a la derecha se ve en
 * grande, con lo que hace y el botón de usarla. En las de jefe aparece el propio jefe.
 */
public class CardBookScreen extends NenScreen {

    private static final int W = 440;
    private static final int H = 248;
    private static final int COLS = 7;
    private static final int ROWS = 5;
    private static final int CELL = 39;
    private static final int ICON = 32;
    private static final int SIDE = 134;

    private static final int GOLD = 0xFFFFD23C;
    private static final int BORDER = 0xFFB8860B;
    private static final int TEXT = 0xFFE4E4EE;
    private static final int DIM = 0xFF9A9AAC;
    private static final int CELL_BG = 0xFF1A1622;
    private static final int CELL_ON = 0xFF2A2440;
    private static final int TAB_ON = 0xFF3A2E12;
    private static final int GREEN = 0xFF6BE07A;

    private static final String[] TABS = {"general", "bosses", "utilities", "beasts", "cosmetics"};
    private static final CardCategory[] TAB_CATS = {null, CardCategory.BOSS, CardCategory.UTILITY, CardCategory.BEAST, CardCategory.COSMETIC};

    private static final ResourceLocation FRAME = MyHunterXH.id("textures/item/boss_card_frame.png");

    /** Cartas que se tienen: id → cuántas. */
    private Map<String, Integer> owned = Map.of();
    private final List<CardDef> shown = new ArrayList<>();
    private int tab;
    private int row;
    private CardDef picked;
    private long pickedAt;
    private final GuiActor boss = new GuiActor();

    public CardBookScreen() {
        super(Component.translatable("book.myhunterxh.title"));
    }

    /** Abierto por una pestaña y con una carta elegida. */
    public CardBookScreen(int tab, String cardId) {
        this();
        this.tab = tab;
        this.picked = Cards.byId(cardId);
    }

    @Override
    protected void init() {
        INenCapability cap = ClientNenData.localPlayer();
        owned = cap == null ? Map.of() : Map.copyOf(cap.getOwnedCards());
        fill();
        if (picked == null) {
            for (CardDef c : shown) if (count(c) > 0) { picked = c; break; }
            if (picked == null && !shown.isEmpty()) picked = shown.getFirst();
        }
        int at = shown.indexOf(picked);
        if (at >= 0) row = Mth.clamp(at / COLS - ROWS + 1, 0, lastRow());
    }

    private void fill() {
        shown.clear();
        for (CardDef c : Cards.all()) if (TAB_CATS[tab] == null || c.category() == TAB_CATS[tab]) shown.add(c);
        row = 0;
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int lastRow() { return Math.max(0, (shown.size() + COLS - 1) / COLS - ROWS); }
    private int count(CardDef c) { return owned.getOrDefault(c.id(), 0); }
    private int have() { return (int) Cards.all().stream().filter(c -> count(c) > 0).count(); }

    private static int color(CardDef c) {
        Integer rgb = c.rarity().color().getColor();
        // La G es gris oscuro: sobre este fondo no se leería.
        return 0xFF000000 | (rgb == null ? 0xFFFFFF : rgb == 0x555555 ? 0x8A8A94 : rgb);
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("book.myhunterxh." + key, args);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ── Dibujo ────────────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        int l = left(), t = top();
        NenUI.cardPanel(g, l, t, W, H);
        g.drawCenteredString(this.font, this.title, l + W / 2, t + 6, GOLD);
        drawBackChip(g, l + 6, t + 3, mouseX, mouseY, closeLabel());
        Component total = tr("owned", have(), Cards.all().size());
        g.drawString(this.font, total, l + W - 8 - this.font.width(total), t + 6, DIM, false);

        for (int i = 0; i < TABS.length; i++) {
            int x = tabX(i), w = tabW();
            boolean on = i == tab, hover = in(mouseX, mouseY, x, t + 25, w, 14);
            g.fill(x, t + 25, x + w, t + 39, on ? TAB_ON : CELL_BG);
            g.fill(x, t + 25, x + w, t + 26, on ? GOLD : BORDER);
            Component name = tr("tab_" + TABS[i]);
            g.drawCenteredString(this.font, name, x + w / 2, t + 29, on ? GOLD : hover ? TEXT : DIM);
        }

        for (int i = 0; i < COLS * ROWS; i++) {
            int at = row * COLS + i;
            if (at >= shown.size()) break;
            slot(g, shown.get(at), slotX(i), slotY(i), mouseX, mouseY);
        }
        if (lastRow() > 0) {
            int x = l + 8 + COLS * CELL + 1, y = slotY(0), h = ROWS * CELL - 3, part = h * ROWS / (lastRow() + ROWS);
            g.fill(x, y, x + 3, y + h, CELL_BG);
            int from = y + (h - part) * row / lastRow();
            g.fill(x, from, x + 3, from + part, BORDER);
        }
        if (picked != null) detail(g, picked, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partial);
    }

    private void slot(GuiGraphics g, CardDef c, int x, int y, int mouseX, int mouseY) {
        int n = count(c), rgb = color(c);
        boolean on = c == picked, hover = in(mouseX, mouseY, x, y, CELL - 3, CELL - 3);
        g.fill(x, y, x + CELL - 3, y + CELL - 3, on ? CELL_ON : CELL_BG);
        int edge = on ? GOLD : NenUI.withAlpha(rgb, hover ? 0xFF : n > 0 ? 0xA0 : 0x38);
        g.fill(x, y, x + CELL - 3, y + 1, edge);
        g.fill(x, y + CELL - 4, x + CELL - 3, y + CELL - 3, edge);
        g.fill(x, y, x + 1, y + CELL - 3, edge);
        g.fill(x + CELL - 4, y, x + CELL - 3, y + CELL - 3, edge);
        card(g, c, x + 2, y + 2, ICON, n > 0);
        tag(g, c.rarity().name(), x + 2, y + 2, n > 0 ? rgb : DIM);
        int wait = n > 0 ? waiting(c) : 0;
        if (wait > 0) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 30);
            // El velo baja según se recarga.
            int veil = Mth.ceil((CELL - 5) * Math.min(1.0F, wait / (float) Math.max(1, CardUse.rechargeTicks(c))));
            g.fill(x + 1, y + CELL - 4 - veil, x + CELL - 4, y + CELL - 4, 0xB0100E18);
            g.pose().popPose();
            String left = CardUse.clock(wait);
            tag(g, left, x + (CELL - 3 - this.font.width(left)) / 2, y + 14, GOLD);
        }
        if (n > 1) tag(g, "x" + n, x + CELL - 5 - this.font.width("x" + n), y + CELL - 13, 0xFFFFFFFF);
    }

    /** Un letrero diminuto que se lee encima de cualquier dibujo. */
    private void tag(GuiGraphics g, String text, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 40);
        g.fill(x - 1, y - 1, x + this.font.width(text), y + 8, 0xC00C0A12);
        g.drawString(this.font, text, x, y, color, false);
        g.pose().popPose();
    }

    /** El marco y su dibujo. Las que faltan, en silueta. */
    private static void card(GuiGraphics g, CardDef c, int x, int y, int size, boolean have) {
        boolean isBoss = c.category() == CardCategory.BOSS;
        ResourceLocation art = MyHunterXH.id("textures/item/" + (isBoss ? "boss_emblem_" + c.id().substring("boss_".length())
                : "card_emblem_" + c.id()) + ".png");
        layer(g, FRAME, x, y, size, have ? 0xFFFFFFFF : 0xFF403C50);
        layer(g, art, x, y, size, have ? 0xFFFFFFFF : 0xFF0A080E);
    }

    private static void layer(GuiGraphics g, ResourceLocation texture, int x, int y, int size, int tint) {
        g.blit(RenderType::guiTextured, texture, x, y, 0, 0, size, size, 32, 32, 32, 32, tint);
    }

    private int sideX() { return left() + W - SIDE - 8; }

    private void detail(GuiGraphics g, CardDef c, int mouseX, int mouseY) {
        int x = sideX(), t = top(), n = count(c), rgb = color(c), box = 92;
        boolean beaten = beaten(c);
        g.fill(x, t + 25, x + SIDE, t + 25 + box, CELL_BG);
        g.fill(x, t + 25, x + SIDE, t + 26, rgb);
        int cx = x + SIDE / 2, cy = t + 25 + box / 2;
        if (n > 0 || beaten) NenUI.glow(g, cx, cy, 40, rgb, 26, 5);
        BossDef foe = c.category() == CardCategory.BOSS && (n > 0 || beaten) ? Bosses.byId(c.id().substring("boss_".length())) : null;
        if (foe != null && boss.render(g, BuiltInRegistries.ENTITY_TYPE.getKey(foe.type().get()).toString(), x + 2, t + 28, x + SIDE - 2, t + 24 + box, mouseX, mouseY)) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 250); // por delante del modelo
            card(g, c, x + 4, t + 81, ICON, true);
            g.pose().popPose();
        } else {
            big(g, c, cx, cy, mouseX, mouseY, n > 0);
        }

        int y = t + 25 + box + 6;
        NenUI.fitText(g, this.font, Cards.name(c).copy().withStyle(s -> s.withColor(rgb)), x, y, SIDE - 18, rgb);
        String rank = c.rarity().name();
        g.drawString(this.font, rank, x + SIDE - this.font.width(rank), y, rgb, false);
        Component state = beaten ? tr("beaten") : n > 0 ? tr("have", n) : tr("missing");
        g.drawString(this.font, state, x, y + 11, beaten ? GREEN : n > 0 ? TEXT : DIM, false);
        if (n > 0 && CardUse.rechargeTicks(c) > 0) {
            Component every = tr("recharge", CardUse.clock(CardUse.rechargeTicks(c)));
            g.drawString(this.font, every, x + SIDE - this.font.width(every), y + 11, DIM, false);
        }
        int ly = wrap(g, Component.translatable("card.desc.myhunterxh." + c.id()), x, y + 25, SIDE, 5);
        if (n == 0 && !beaten) wrap(g, tr(c.category() == CardCategory.BOSS ? "where_boss" : "where"), x, ly + 3, SIDE, 9 - (ly - y - 25) / 10);
        if (n > 0 && !beaten) {
            int by = t + H - 24;
            int wait = waiting(c);
            NenUI.button(g, this.font, wait > 0 ? tr("ready_in", CardUse.clock(wait)) : tr(c.category() == CardCategory.BOSS ? "challenge" : "use"),
                    x, by, SIDE, 17, wait == 0, wait == 0 && in(mouseX, mouseY, x, by, SIDE, 17));
        }
    }

    /** La carta en grande: se inclina hacia el ratón, y al elegirla da una vuelta. */
    private void big(GuiGraphics g, CardDef c, int cx, int cy, int mouseX, int mouseY, boolean have) {
        float age = Math.min(1.0F, (System.currentTimeMillis() - pickedAt) / 350.0F);
        float turn = (1.0F - age) * (1.0F - age) * 90.0F;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 100);
        if (have) {
            g.pose().mulPose(Axis.YP.rotationDegrees(turn + Mth.clamp((mouseX - cx) / 8.0F, -22, 22)));
            g.pose().mulPose(Axis.XP.rotationDegrees(Mth.clamp((cy - mouseY) / 8.0F, -16, 16)));
        }
        card(g, c, -40, -40, 80, have);
        g.pose().popPose();
    }

    private int wrap(GuiGraphics g, Component text, int x, int y, int w, int max) {
        List<FormattedCharSequence> lines = this.font.split(text, w);
        int n = Math.min(max, lines.size());
        for (int i = 0; i < n; i++) g.drawString(this.font, lines.get(i), x, y + i * 10, DIM, false);
        return y + Math.max(0, n) * 10;
    }

    private static int waiting(CardDef c) {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? 0 : CardUse.recharging(cap, c);
    }

    private static boolean beaten(CardDef c) {
        INenCapability cap = ClientNenData.localPlayer();
        return c.category() == CardCategory.BOSS && cap != null && cap.hasDefeatedBoss(c.id().substring("boss_".length()));
    }

    private int tabW() { return (COLS * CELL - 3) / TABS.length - 2; }
    private int tabX(int i) { return left() + 8 + i * (tabW() + 2); }
    private int slotX(int i) { return left() + 8 + i % COLS * CELL; }
    private int slotY(int i) { return top() + 46 + i / COLS * CELL; }

    // ── Entrada ───────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        for (int i = 0; i < TABS.length; i++) {
            if (!in(mx, my, tabX(i), top() + 25, tabW(), 14)) continue;
            click();
            tab = i;
            fill();
            if (!shown.contains(picked) && !shown.isEmpty()) pick(shown.getFirst());
            return true;
        }
        for (int i = 0; i < COLS * ROWS && row * COLS + i < shown.size(); i++) {
            if (!in(mx, my, slotX(i), slotY(i), CELL - 3, CELL - 3)) continue;
            click();
            pick(shown.get(row * COLS + i));
            return true;
        }
        if (picked != null && count(picked) > 0 && !beaten(picked) && waiting(picked) == 0 && in(mx, my, sideX(), top() + H - 24, SIDE, 17)) {
            click();
            PacketDistributor.sendToServer(new UseCardPacket(picked.id()));
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private void pick(CardDef c) {
        if (c == picked) return;
        picked = c;
        pickedAt = System.currentTimeMillis();
    }

    @Override
    protected void click() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.vanilla("item.book.page_turn"), 1.2F));
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        row = Mth.clamp(row - (int) Math.signum(dy), 0, lastRow());
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
